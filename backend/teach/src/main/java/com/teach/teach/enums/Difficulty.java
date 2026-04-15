package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 题目难度枚举
 */
@Getter
public enum Difficulty {
    EASY("EASY", "简单"),
    MEDIUM("MEDIUM", "中等"),
    HARD("HARD", "困难"),
    VERY_HARD("VERY_HARD", "极难");

    @EnumValue
    private final String code;
    
    @JsonValue
    private final String description;

    Difficulty(String code, String description) {
        this.code = code;
        this.description = description;
    }
}
