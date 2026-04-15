package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 班级状态枚举
 */
@Getter
public enum ClassStatus {
    PLANNING("PLANNING", "规划中"),
    ENROLLING("ENROLLING", "报名中"),
    ONGOING("ONGOING", "进行中"),
    ENDED("ENDED", "已结束");

    @EnumValue
    private final String code;
    
    @JsonValue
    private final String description;

    ClassStatus(String code, String description) {
        this.code = code;
        this.description = description;
    }
}
