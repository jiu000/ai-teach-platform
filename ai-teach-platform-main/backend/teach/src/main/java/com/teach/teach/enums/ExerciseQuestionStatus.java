package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 练习题状态枚举
 */
@Getter
public enum ExerciseQuestionStatus {
    DRAFT("DRAFT", "草稿"),
    REVIEWING("REVIEWING", "审核中"),
    PUBLISHED("PUBLISHED", "已发布"),
    OFFLINE("OFFLINE", "已下架");

    @EnumValue
    private final String code;

    private final String description;

    ExerciseQuestionStatus(String code, String description) {
        this.code = code;
        this.description = description;
    }

    @JsonCreator
    public static ExerciseQuestionStatus fromCode(String code) {
        for (ExerciseQuestionStatus s : ExerciseQuestionStatus.values()) {
            if (s.code.equalsIgnoreCase(code)) {
                return s;
            }
        }
        return null;
    }

    @JsonValue
    public String getCode() {
        return this.code;
    }
}
