package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 视频状态枚举
 */
@Getter
public enum VideoStatus {
    DRAFT("DRAFT", "草稿"),
    PUBLISHED("PUBLISHED", "已发布"),
    OFFLINE("OFFLINE", "已下架"),
    REJECTED("REJECTED","审核拒绝"),
    PROCESSING("PROCESSING","待审核");

    @EnumValue
    private final String code;
    
    private final String description;

    VideoStatus(String code, String description) {
        this.code = code;
        this.description = description;
    }

    @JsonCreator
    public static VideoStatus fromCode(String code) {
        for (VideoStatus status : VideoStatus.values()) {
            if (status.code.equalsIgnoreCase(code)) {
                return status;
            }
        }
        return null;
    }

    @JsonValue
    public String getCode() {
        return this.code;
    }
}
