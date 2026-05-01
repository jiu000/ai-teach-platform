package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 学期枚举
 */
@Getter
public enum Semester {
    FIRST("FIRST", "第一学期"),
    SECOND("SECOND", "第二学期"),
    SUMMER("SUMMER", "暑假学期"),
    WINTER("WINTER", "寒假学期");

    @EnumValue
    private final String code;
    
    @JsonValue
    private final String description;

    Semester(String code, String description) {
        this.code = code;
        this.description = description;
    }
}
