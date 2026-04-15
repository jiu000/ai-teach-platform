package com.teach.teach.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.teach.teach.dto.CourseEnrollmentDTO;
import com.teach.teach.dto.VO.CourseEnrollmentVO;
import com.teach.teach.entity.CourseEnrollment;

public interface CourseEnrollmentService extends IService<CourseEnrollment>{

    /**
     * 学生提交选课申请
     * @param dto 申请信息
     * @param studentId 学生ID
     * @return 申请VO
     */
    CourseEnrollmentVO apply(CourseEnrollmentDTO.EnrollmentApplyDTO dto,Long studentId);


    /**
     * 教师审批选课申请
     * @param enrollmentId 申请ID
     * @param dto 审批信息
     * @param reviewerId 审批人ID
     */
    void review(Long enrollmentId, CourseEnrollmentDTO.EnrollmentReviewDTO dto, Long reviewerId);

    /**
     * 学生取消自己的选课申请（仅PENDING状态可取消）
     * @param enrollmentId 申请ID
     * @param studentId 学生ID
     */
    void cancel(Long enrollmentId, Long studentId);

    /**
     * 分页查询选课申请列表
     * @param query 查询条件
     * @param operatorId 操作人ID（教师只能看自己课程的申请）
     * @return 分页结果
     */
    IPage<CourseEnrollmentVO> pageEnrollments(CourseEnrollmentDTO.EnrollmentQueryDTO query, Long operatorId);

    /**
     * 检查学生是否有某课程的访问权限
     * @param courseId 课程ID
     * @param studentId 学生ID
     * @return true=已通过审批，可访问
     */
    boolean hasAccess(Long courseId, Long studentId);


    /**
     * 查询学生对某课程的申请状态（供前端展示按钮状态）
     * @param courseId 课程ID
     * @param studentId 学生ID
     * @return 申请VO，无申请记录则返回null
     */
    CourseEnrollmentVO getMyEnrollment(Long courseId, Long studentId);

}
