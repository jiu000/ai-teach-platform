package com.teach.teach.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.teach.teach.common.R;
import com.teach.teach.common.RC;
import com.teach.teach.dto.CourseEnrollmentDTO;
import com.teach.teach.dto.VO.CourseEnrollmentVO;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.security.SecurityUser;
import com.teach.teach.service.CourseEnrollmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.annotations.Param;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/course-enrollments")
@RequiredArgsConstructor
@Tag(name = "选课申请管理", description = "学生选课申请、教师审批等操作")
public class CourseEnrollmentController {
    private static final String LOG_PREFIX = "[CourseEnrollmentController]: ";
    private final CourseEnrollmentService courseEnrollmentService;

    //私有方法
    private Long getCurrentUserId(){
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if(authentication!=null&& authentication.getPrincipal() instanceof  SecurityUser){
            SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();
            return securityUser.getUser().getId();
        }
        throw new BusinessException(RC.USER_NOT_LOGIN);
    }

    /**
     * 学生提交选课申请
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('STUDENT','TEACHER')")
    @Operation(summary = "提交选课申请", description = "学生向课程负责教师提交选课申请")
    public R<CourseEnrollmentVO>apply(@Valid @RequestBody CourseEnrollmentDTO.EnrollmentApplyDTO dto){
        Long userId = getCurrentUserId();
        log.info("{} 学生 {} 提交选课申请，课程: {}", LOG_PREFIX, userId, dto.courseId());
        CourseEnrollmentVO apply = courseEnrollmentService.apply(dto, userId);
        return R.success("选课申请已提交",apply);
    }

    /**
     *教师/管理员进行审核
     */
    @PutMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "审批选课申请", description = "教师审批学生的选课申请（通过/拒绝）")
    public R<Void> review(
            @Parameter(description = "申请id",required = true)
            @PathVariable Long id,
            @Valid @RequestBody CourseEnrollmentDTO.EnrollmentReviewDTO dto
            ){
        Long userId = getCurrentUserId();
        log.info("{} 用户 {} 审批选课申请 {}", LOG_PREFIX, userId, id);
        courseEnrollmentService.review(id,dto,userId);
        return R.success("审批完成", null);
    }

    /**
     * 学生取消选课申请
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('STUDENT','TEACHER')")
    @Operation(summary = "取消选课申请", description = "学生取消自己的待审批选课申请")
    public R<Void> cancel(
        @Parameter(description = "申请id",required = true)
        @PathVariable Long id
    ){
        Long userId = getCurrentUserId();
        log.info("{} 学生 {} 取消选课申请 {}", LOG_PREFIX, userId, id);
        courseEnrollmentService.cancel(id,userId);
        return R.success("申请已取消", null);
    }
    /**
     * 分页查询选课申请列表（教师查看自己课程的申请 / 管理员查看所有）
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "查询选课申请列表", description = "教师查看自己课程的选课申请，管理员可查看所有")
    public R<IPage<CourseEnrollmentVO>>pageEnrollments(CourseEnrollmentDTO.EnrollmentQueryDTO query){
        Long userId = getCurrentUserId();
        log.info("{} 用户 {} 查询选课申请列表", LOG_PREFIX, userId);
        IPage<CourseEnrollmentVO> page = courseEnrollmentService.pageEnrollments(query, userId);
        return R.success(page);
    }
    @GetMapping("/my")
    @PreAuthorize("hasAnyRole('STUDENT','TEACHER')")
    @Operation(summary = "我的选课申请", description = "学生查看自己提交的所有选课申请")
    public R<IPage<CourseEnrollmentVO>> myEnrollments(CourseEnrollmentDTO.EnrollmentQueryDTO dto){
        Long userId = getCurrentUserId();
        log.info("{} 学生 {} 查询自己的选课申请", LOG_PREFIX, userId);
        CourseEnrollmentDTO.EnrollmentQueryDTO myQuery = new CourseEnrollmentDTO.EnrollmentQueryDTO(dto.courseId(), userId, dto.status(), dto.pageNum(), dto.pageSize());
        IPage<CourseEnrollmentVO> page = courseEnrollmentService.pageEnrollments(myQuery, userId);
        return R.success(page);
    }

    /**
     * 查询学生对某课程的申请状态（前端用于展示按钮状态）
     */
    @GetMapping("/status")
    @Operation(summary = "查询选课状态", description = "查询当前学生对指定课程的申请状态")
    public R<CourseEnrollmentVO> getMyEnrollmentStatus(
            @Parameter(description = "课程ID", required = true)
            @RequestParam Long courseId) {
        Long userId = getCurrentUserId();
        CourseEnrollmentVO vo = courseEnrollmentService.getMyEnrollment(courseId, userId);
        return R.success(vo);
    }
}
