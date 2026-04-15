package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 提交状态枚举
 */
@Getter
public enum SubmissionStatus {
    PENDING("PENDING", "待判题"),
    COMPILING("COMPILING", "编译中"),
    RUNNING("RUNNING", "运行中"),
    JUDGING("JUDGING", "判题中"),
    COMPLETED("COMPLETED", "已完成"),
    FAILED("FAILED", "判题失败");

    @EnumValue
    private final String code;
    
    @JsonValue
    private final String description;

    SubmissionStatus(String code, String description) {
        this.code = code;
        this.description = description;
    }
}
