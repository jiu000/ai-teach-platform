package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 站内信业务类型枚举
 */
@Getter
public enum NotificationBizType {
    VIDEO_AUDIT("VIDEO_AUDIT", "视频审核"),
    ARTICLE_AUDIT("ARTICLE_AUDIT", "文章审核"),
    COURSE_ENROLLMENT("COURSE_ENROLLMENT", "选课申请"),
    COURSE_PUBLISH("COURSE_PUBLISH", "课程发布"),
    ACCOUNT_STATUS("ACCOUNT_STATUS", "账户状态"),
    SYSTEM_NOTICE("SYSTEM_NOTICE", "系统公告");

    @EnumValue
    private final String code;

    private final String description;

    NotificationBizType(String code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * JSON反序列化：接收code值
     */
    @JsonCreator
    public static NotificationBizType fromCode(String code) {
        for (NotificationBizType type : NotificationBizType.values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("无效的站内信业务类型: " + code);
    }

    /**
     * JSON序列化：返回code值
     */
    @JsonValue
    public String getCode() {
        return this.code;
    }
}