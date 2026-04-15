package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 作业类型枚举
 */
@Getter
public enum AssignmentType {
    HOMEWORK("HOMEWORK", "平时作业"),
    QUIZ("QUIZ", "随堂测试"),
    EXAM("EXAM", "期末考试"),
    PROJECT("PROJECT", "课程设计");

    @EnumValue
    private final String code;
    
    @JsonValue
    private final String description;

    AssignmentType(String code, String description) {
        this.code = code;
        this.description = description;
    }
}
