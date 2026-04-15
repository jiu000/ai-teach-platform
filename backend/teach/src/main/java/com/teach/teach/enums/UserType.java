package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 用户类型枚举
 */
@Getter
public enum UserType {
    STUDENT("STUDENT", "学生"),
    TEACHER("TEACHER", "教师"),
    ADMIN("ADMIN", "管理员"),
    SUPER_ADMIN("SUPER_ADMIN", "超级管理员");

    @EnumValue
    private final String code;
    
    private final String description;

    UserType(String code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * JSON反序列化：接收code值
     */
    @JsonCreator
    public static UserType fromCode(String code) {
        for (UserType type : UserType.values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("无效的用户类型: " + code);
    }

    /**
     * JSON序列化：返回code值
     */
    @JsonValue
    public String getCode() {
        return this.code;
    }

}
