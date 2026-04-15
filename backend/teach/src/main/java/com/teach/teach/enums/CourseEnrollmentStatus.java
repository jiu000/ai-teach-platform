package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

@Getter
public enum CourseEnrollmentStatus {
    PENDING("PENDING","待审批"),
    APPROVED("APPROVED","已通过"),
    REJECTED("REJECT","已拒绝");

    @EnumValue
    private final String code;

    @JsonValue
    private final String description;

    CourseEnrollmentStatus(String code,String description){
        this.code = code;
        this.description = description;
    }
}
