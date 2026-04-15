package com.teach.teach.dto.VO;

import com.teach.teach.enums.CourseEnrollmentStatus;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 选课申请展示对象
 */
@Data
public class CourseEnrollmentVO {

    private Long id;

    /** 课程ID */
    private Long courseId;

    /** 课程名称 */
    private String courseName;

    /** 课程封面 */
    private String courseCoverImage;

    /** 学生ID */
    private Long studentId;

    /** 学生用户名 */
    private String studentName;

    /** 申请状态 */
    private CourseEnrollmentStatus status;

    /** 申请理由 */
    private String applyReason;

    /** 拒绝理由 */
    private String rejectReason;

    /** 审批人ID */
    private Long reviewedBy;

    /** 审批人姓名 */
    private String reviewerName;

    /** 审批时间 */
    private LocalDateTime reviewedAt;

    /** 申请时间 */
    private LocalDateTime createdAt;
}