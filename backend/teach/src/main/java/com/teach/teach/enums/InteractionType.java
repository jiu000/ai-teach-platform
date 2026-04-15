package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

@Getter
public enum InteractionType {
    LIKE("LIKE", "点赞"),
    COLLECT("COLLECT", "收藏"),
    SHARE("SHARE", "分享"),
    UNLIKE("UNLIKE", "取消点赞"),
    CANCEL_COLLECT("CANCEL_COLLECT", "取消收藏");

    @EnumValue
    @JsonValue
    private final String code;

    private final String description;

    InteractionType(String code, String description) {
        this.code = code;
        this.description = description;
    }
}
