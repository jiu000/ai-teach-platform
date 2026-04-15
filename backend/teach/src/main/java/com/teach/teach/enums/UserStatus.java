package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 账户状态枚举
 */
@Getter
public enum UserStatus {
    ACTIVE("ACTIVE", "激活"),
    INACTIVE("INACTIVE", "未激活"),
    LOCKED("LOCKED","已锁定"),
    SUSPENDED("SUSPENDED", "已禁用");


    @EnumValue
    @JsonValue
    private final String code;
    
    private final String description;

    UserStatus(String code, String description) {
        this.code = code;
        this.description = description;
    }
}
