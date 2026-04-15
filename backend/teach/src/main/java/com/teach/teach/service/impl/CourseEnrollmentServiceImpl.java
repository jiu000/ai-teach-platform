package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.common.RC;
import com.teach.teach.dto.CourseEnrollmentDTO;
import com.teach.teach.dto.VO.CourseEnrollmentVO;
import com.teach.teach.entity.Course;
import com.teach.teach.entity.CourseEnrollment;
import com.teach.teach.entity.User;
import com.teach.teach.enums.CourseEnrollmentStatus;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.mapper.CourseEnrollmentMapper;
import com.teach.teach.mapper.CourseMapper;
import com.teach.teach.service.CourseEnrollmentService;
import com.teach.teach.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class CourseEnrollmentServiceImpl
        extends ServiceImpl<CourseEnrollmentMapper, CourseEnrollment>
        implements CourseEnrollmentService {

    private static final String LOG_PREFIX = "[CourseEnrollmentServiceImpl] : ";
    private static final String KEY_ENROLLMENT_ACCESS = "enrollment:access:";
    private final CourseMapper courseMapper;
    private final UserService userService;
    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 检查审批权限
     */
    private void checkReviewPermission(Course course,Long reviewerId){
        User reviewer = userService.getUserByUserId(reviewerId);
        String userType = reviewer.getUserType().getCode();
        if("ADMIN".equals(userType)||"SUPER_ADMIN".equals(userType)){
            return;
        }
        if(!course.getTeacherId().equals(reviewerId)){
            throw new BusinessException(RC.COURSE_NOT_OWNER);
        }
    }

    /**
     * 实体转VO
     */
    private CourseEnrollmentVO convertToVO(CourseEnrollment enrollment) {
        CourseEnrollmentVO vo = new CourseEnrollmentVO();
        vo.setId(enrollment.getId());
        vo.setCourseId(enrollment.getCourseId());
        vo.setStudentId(enrollment.getStudentId());
        vo.setStatus(enrollment.getStatus());
        vo.setApplyReason(enrollment.getApplyReason());
        vo.setRejectReason(enrollment.getRejectReason());
        vo.setReviewedBy(enrollment.getReviewedBy());
        vo.setReviewedAt(enrollment.getReviewedAt());
        vo.setCreatedAt(enrollment.getCreatedAt());

        // 填充课程信息
        try {
            Course course = courseMapper.selectById(enrollment.getCourseId());
            if (course != null) {
                vo.setCourseName(course.getCourseName());
                vo.setCourseCoverImage(course.getCoverImage());
            }
        } catch (Exception e) {
            log.warn("{} 获取课程信息失败: {}", LOG_PREFIX, e.getMessage());
        }

        // 填充学生姓名
        try {
            User student = userService.getUserByUserId(enrollment.getStudentId());
            if (student != null) {
                vo.setStudentName(student.getRealName() != null
                        ? student.getRealName() : student.getUsername());
            }
        } catch (Exception e) {
            log.warn("{} 获取学生信息失败: {}", LOG_PREFIX, e.getMessage());
        }

        // 填充审批人姓名
        if (enrollment.getReviewedBy() != null) {
            try {
                User reviewer = userService.getUserByUserId(enrollment.getReviewedBy());
                if (reviewer != null) {
                    vo.setReviewerName(reviewer.getRealName() != null
                            ? reviewer.getRealName() : reviewer.getUsername());
                }
            } catch (Exception e) {
                log.warn("{} 获取审批人信息失败: {}", LOG_PREFIX, e.getMessage());
            }
        }

        return vo;
    }


    //----------------------

    /**
     * 学生提交选课申请
     *
     * @param dto       申请信息
     * @param studentId 学生ID
     * @return 申请VO
     */
    @Override
    @Transactional
    public CourseEnrollmentVO apply(CourseEnrollmentDTO.EnrollmentApplyDTO dto, Long studentId) {
        Course course = courseMapper.selectById(dto.courseId());
        if(course == null){
            throw new BusinessException(RC.COURSE_NOT_FOUND);
        }
        boolean exists = lambdaQuery().eq(CourseEnrollment::getCourseId, dto.courseId())
                .eq(CourseEnrollment::getStudentId, studentId)
                .exists();
        if(exists){
            throw new BusinessException(RC.COURSE_ENROLLMENT_DUPLICATE);
        }
        //创建申请
        CourseEnrollment courseEnrollment = new CourseEnrollment();
        courseEnrollment.setCourseId(dto.courseId());
        courseEnrollment.setStudentId(studentId);
        courseEnrollment.setStatus(CourseEnrollmentStatus.PENDING);
        courseEnrollment.setApplyReason(dto.applyReason());
        save(courseEnrollment);
        log.info("{} 学生 {} 申请选课 {}", LOG_PREFIX, studentId, dto.courseId());
        return convertToVO(courseEnrollment);
    }

    /**
     * 教师审批选课申请
     *
     * @param enrollmentId 申请ID
     * @param dto          审批信息
     * @param reviewerId   审批人ID
     */
    @Override
    @Transactional
    public void review(Long enrollmentId, CourseEnrollmentDTO.EnrollmentReviewDTO dto, Long reviewerId) {
        CourseEnrollment enrollment = this.getById(enrollmentId);
        if(enrollment==null){
            throw new BusinessException(RC.COURSE_ENROLLMENT_NOT_FOUND);
        }
        if (enrollment.getStatus() != CourseEnrollmentStatus.PENDING) {
            throw new BusinessException(RC.COURSE_ENROLLMENT_NOT_PENDING);
        }
        if(enrollment.getStudentId().equals(reviewerId)){
            throw new BusinessException(RC.COURSE_ENROLLMENT_SELF_REVIEW);
        }
        Course course = courseMapper.selectById(enrollment.getCourseId());
        if(course==null){
            throw new BusinessException(RC.COURSE_NOT_FOUND);
        }
        checkReviewPermission(course,reviewerId);
        if(Boolean.TRUE.equals(dto.approved())){
            enrollment.setStatus(CourseEnrollmentStatus.APPROVED);
        }else{
            enrollment.setStatus(CourseEnrollmentStatus.REJECTED);
            enrollment.setRejectReason(dto.rejectReason());
        }
        enrollment.setReviewedBy(reviewerId);
        enrollment.setReviewedAt(LocalDateTime.now());
        updateById(enrollment);

        // 审批后清除该学生对该课程的权限缓存
        String accessCacheKey = KEY_ENROLLMENT_ACCESS + enrollment.getCourseId() + ":" + enrollment.getStudentId();
        try {
            redisTemplate.delete(accessCacheKey);
        } catch (Exception e) {
            log.warn("{} 清除选课权限缓存失败: {}", LOG_PREFIX, e.getMessage());
        }

        log.info("{} 用户 {} 审批选课申请 {}，结果: {}",
                LOG_PREFIX, reviewerId, enrollmentId, enrollment.getStatus());
    }

    /**
     * 学生取消自己的选课申请（仅PENDING状态可取消）
     *
     * @param enrollmentId 申请ID
     * @param studentId    学生ID
     */
    @Override
    @Transactional
    public void cancel(Long enrollmentId, Long studentId) {
        CourseEnrollment enrollment = getById(enrollmentId);
        if(enrollment==null){
            throw new BusinessException(RC.COURSE_ENROLLMENT_NOT_FOUND);
        }
        if(!enrollment.getStudentId().equals(studentId)){
            throw new BusinessException(RC.PERMISSION_DENIED);
        }
        if (enrollment.getStatus() != CourseEnrollmentStatus.PENDING) {
            throw new BusinessException(RC.COURSE_ENROLLMENT_NOT_PENDING);
        }
        removeById(enrollmentId);
        log.info("{} 学生 {} 取消选课申请 {}", LOG_PREFIX, studentId, enrollmentId);
    }

    /**
     * 分页查询选课申请列表
     *
     * @param query      查询条件
     * @param operatorId 操作人ID（教师只能看自己课程的申请）
     * @return 分页结果
     */
    @Override
    public IPage<CourseEnrollmentVO> pageEnrollments(CourseEnrollmentDTO.EnrollmentQueryDTO query, Long operatorId) {
        int pageNum = query.pageNum() != null ? query.pageNum() : 1;
        int pageSize = query.pageSize() != null ? query.pageSize() : 10;

        // 判断操作人角色
        User operator = userService.getUserByUserId(operatorId);
        String userType = operator.getUserType().getCode();
        boolean isAdminOrSuper = "ADMIN".equals(userType) || "SUPER_ADMIN".equals(userType);

        LambdaQueryWrapper<CourseEnrollment> wrapper = new LambdaQueryWrapper<>();
        // 教师：只能查看自己课程的申请
        if (!isAdminOrSuper) {
            // 先查出该教师的所有课程ID
            List<Long> myCourseIds = courseMapper.selectList(
                    new LambdaQueryWrapper<Course>()
                            .eq(Course::getTeacherId, operatorId)
                            .select(Course::getId)
            ).stream().map(Course::getId).toList();

            if (myCourseIds.isEmpty()) {
                // 教师没有任何课程，直接返回空分页
                return new Page<>(pageNum, pageSize);
            }

            // 如果前端指定了 courseId，校验该课程是否属于该教师
            if (query.courseId() != null) {
                if (!myCourseIds.contains(query.courseId())) {
                    // 教师查询的课程不属于自己，返回空
                    return new Page<>(pageNum, pageSize);
                }
                wrapper.eq(CourseEnrollment::getCourseId, query.courseId());
            } else {
                // 未指定课程时，限制在教师自己的所有课程范围内
                wrapper.in(CourseEnrollment::getCourseId, myCourseIds);
            }
        } else {
            // 管理员：如果指定了 courseId 就按课程筛选，否则查全部
            wrapper.eq(query.courseId() != null,
                    CourseEnrollment::getCourseId, query.courseId());
        }

        // 公共筛选条件
        wrapper.eq(query.studentId() != null,
                CourseEnrollment::getStudentId, query.studentId());
        wrapper.eq(query.status() != null,
                CourseEnrollment::getStatus, query.status());

        wrapper.orderByDesc(CourseEnrollment::getCreatedAt);

        IPage<CourseEnrollment> page = page(new Page<>(pageNum, pageSize), wrapper);
        return page.convert(this::convertToVO);
    }

    /**
     * 检查学生是否有某课程的访问权限（带Redis缓存）
     *
     * @param courseId  课程ID
     * @param studentId 学生ID
     * @return true=已通过审批，可访问
     */
    @Override
    public boolean hasAccess(Long courseId, Long studentId) {
        String cacheKey = KEY_ENROLLMENT_ACCESS + courseId + ":" + studentId;
        try {
            Object cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                log.debug("{} 从缓存获取选课权限: courseId={}, studentId={}", LOG_PREFIX, courseId, studentId);
                return Boolean.TRUE.equals(cached);
            }
        } catch (Exception e) {
            log.warn("{} 读取选课权限缓存失败: {}", LOG_PREFIX, e.getMessage());
        }

        boolean result = lambdaQuery()
                .eq(CourseEnrollment::getCourseId, courseId)
                .eq(CourseEnrollment::getStudentId, studentId)
                .eq(CourseEnrollment::getStatus, CourseEnrollmentStatus.APPROVED)
                .exists();

        try {
            // 缓存30分钟，减少频繁的数据库查询
            redisTemplate.opsForValue().set(cacheKey, result, 30, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("{} 写入选课权限缓存失败: {}", LOG_PREFIX, e.getMessage());
        }
        return result;
    }

    /**
     * 查询学生对某课程的申请状态（供前端展示按钮状态）
     *
     * @param courseId  课程ID
     * @param studentId 学生ID
     * @return 申请VO，无申请记录则返回null
     */
    @Override
    public CourseEnrollmentVO getMyEnrollment(Long courseId, Long studentId) {
        CourseEnrollment enrollment = lambdaQuery()
                .eq(CourseEnrollment::getCourseId, courseId)
                .eq(CourseEnrollment::getStudentId, studentId)
                .one();
        if (enrollment == null) {
            return null;
        }
        return convertToVO(enrollment);
    }
}
