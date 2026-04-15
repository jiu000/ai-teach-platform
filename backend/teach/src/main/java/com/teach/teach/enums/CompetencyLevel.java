package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 能力水平枚举
 */
@Getter
public enum CompetencyLevel {
    BEGINNER("BEGINNER", "初学者"),
    INTERMEDIATE("INTERMEDIATE", "进阶者"),
    ADVANCED("ADVANCED", "资深者"),
    EXPERT("EXPERT", "专家");

    @EnumValue
    private final String code;
    
    @JsonValue
    private final String description;

    CompetencyLevel(String code, String description) {
        this.code = code;
        this.description = description;
    }
}
