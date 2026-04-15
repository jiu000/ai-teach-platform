package com.teach.teach.dto;

import com.teach.teach.enums.CourseEnrollmentStatus;
import jakarta.validation.constraints.*;

public class CourseEnrollmentDTO {
    public record EnrollmentApplyDTO(
            @NotNull(message = "课程id不能为空")
            Long courseId,
            @Size(max = 500,message = "申请理由不能超过500字")
            String applyReason
    ){}

    public record EnrollmentReviewDTO(
            @NotNull(message = "审批结果不能为空")
            Boolean approved,

            @Size(max = 500,message = "拒绝理由不能超过500字")
            String rejectReason
    ){}

    public record EnrollmentQueryDTO(
            Long courseId,
            Long studentId,
            CourseEnrollmentStatus status,
            @Min(1) Integer pageNum,
            @Min(1) @Max(100) Integer pageSize
    ){}
}
