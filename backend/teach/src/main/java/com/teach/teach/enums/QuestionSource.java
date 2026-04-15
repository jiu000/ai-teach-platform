package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 题目来源枚举
 */
@Getter
public enum QuestionSource {
    AI_GENERATED("AI_GENERATED", "AI生成"),
    TEACHER_CREATED("TEACHER_CREATED", "教师创建"),
    SYSTEM("SYSTEM", "系统内置"),
    IMPORTED("IMPORTED", "外部导入");

    @EnumValue
    private final String code;
    
    @JsonValue
    private final String description;

    QuestionSource(String code, String description) {
        this.code = code;
        this.description = description;
    }
}
