package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * AI 批改状态枚举
 */
@Getter
public enum AiReviewStatus {
    PENDING("PENDING", "待处理"),
    PROCESSING("PROCESSING", "处理中"),
    COMPLETED("COMPLETED", "已完成"),
    FAILED("FAILED", "批改失败");

    @EnumValue
    private final String code;
    
    @JsonValue
    private final String description;

    AiReviewStatus(String code, String description) {
        this.code = code;
        this.description = description;
    }
}
