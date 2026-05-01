package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 文章状态枚举
 */
@Getter
public enum ArticleStatus {
    DRAFT("DRAFT", "草稿"),
    REVIEWING("REVIEWING", "审核中"),
    PUBLISHED("PUBLISHED", "已发布"),
    OFFLINE("OFFLINE", "已下架");

    @EnumValue
    private final String code;
    
    private final String description;

    ArticleStatus(String code, String description) {
        this.code = code;
        this.description = description;
    }

    @JsonCreator
    public static ArticleStatus fromCode(String code) {
        for (ArticleStatus status : ArticleStatus.values()) {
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
