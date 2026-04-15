package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 站内信等级枚举
 */
@Getter
public enum NotificationLevel {
    LOW("LOW", "低"),
    NORMAL("NORMAL", "普通"),
    IMPORTANT("IMPORTANT", "重要"),
    URGENT("URGENT", "紧急");

    @EnumValue
    private final String code;

    private final String description;

    NotificationLevel(String code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * JSON反序列化：接收code值
     */
    @JsonCreator
    public static NotificationLevel fromCode(String code) {
        for (NotificationLevel level : NotificationLevel.values()) {
            if (level.code.equals(code)) {
                return level;
            }
        }
        throw new IllegalArgumentException("无效的站内信等级: " + code);
    }

    /**
     * JSON序列化：返回code值
     */
    @JsonValue
    public String getCode() {
        return this.code;
    }
}