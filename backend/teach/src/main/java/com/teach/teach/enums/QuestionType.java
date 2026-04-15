package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 练习题类型枚举
 */
@Getter
public enum QuestionType {
    SINGLE("SINGLE", "单选题"),
    MULTIPLE("MULTIPLE", "多选题"),
    FILL("FILL", "填空题"),
    ESSAY("ESSAY", "问答题");

    @EnumValue
    private final String code;
    
    private final String description;

    QuestionType(String code, String description) {
        this.code = code;
        this.description = description;
    }

    @JsonCreator
    public static QuestionType fromCode(String code) {
        for (QuestionType type : QuestionType.values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        return null;
    }

    @JsonValue
    public String getCode() {
        return this.code;
    }
}
