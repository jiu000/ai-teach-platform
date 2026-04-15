package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 站内信目标类型枚举
 */
@Getter
public enum NotificationTargetType {
    USER("USER", "指定用户"),
    ROLE("ROLE", "指定角色"),
    ALL("ALL", "全部用户");

    @EnumValue
    private final String code;

    private final String description;

    NotificationTargetType(String code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * JSON反序列化：接收code值
     */
    @JsonCreator
    public static NotificationTargetType fromCode(String code) {
        for (NotificationTargetType type : NotificationTargetType.values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("无效的站内信目标类型: " + code);
    }

    /**
     * JSON序列化：返回code值
     */
    @JsonValue
    public String getCode() {
        return this.code;
    }
}