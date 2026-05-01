package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 选课状态枚举
 */
@Getter
public enum EnrollmentStatus {
    APPLIED("APPLIED", "已申请"),
    ENROLLED("ENROLLED", "已选课"),
    WITHDRAWN("WITHDRAWN", "已退选"),
    COMPLETED("COMPLETED", "已完成");

    @EnumValue
    private final String code;
    
    @JsonValue
    private final String description;

    EnrollmentStatus(String code, String description) {
        this.code = code;
        this.description = description;
    }
}
