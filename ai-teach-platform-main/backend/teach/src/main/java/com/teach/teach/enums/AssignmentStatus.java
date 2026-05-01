package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 作业状态枚举
 */
@Getter
public enum AssignmentStatus {
    DRAFT("DRAFT", "草稿"),
    PUBLISHED("PUBLISHED", "已发布"),
    IN_PROGRESS("IN_PROGRESS", "进行中"),
    SUBMISSION_CLOSED("SUBMISSION_CLOSED", "提交已关闭"),
    GRADING("GRADING", "批改中"),
    COMPLETED("COMPLETED", "已完成");

    @EnumValue
    private final String code;
    
    @JsonValue
    private final String description;

    AssignmentStatus(String code, String description) {
        this.code = code;
        this.description = description;
    }
}
