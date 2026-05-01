package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.teach.teach.enums.CourseEnrollmentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@TableName("course_enrollment")
public class CourseEnrollment {
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 课程ID
     */
    private Long courseId;

    /**
     * 学生用户ID
     */
    private Long studentId;

    /**
     * 申请状态
     */
    private CourseEnrollmentStatus status;

    /**
     * 申请理由
     */
    private String applyReason;

    /**
     * 拒绝理由
     */
    private String rejectReason;

    /**
     * 审批人ID
     */
    private Long reviewedBy;

    /**
     * 审批时间
     */
    private LocalDateTime reviewedAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @TableLogic(value = "null", delval = "NOW()")
    private LocalDateTime deletedAt;

    private Long deletedBy;

}
