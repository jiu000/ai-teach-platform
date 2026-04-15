package com.teach.teach.dto.UserDTO;

import com.teach.teach.enums.UserStatus;
import com.teach.teach.enums.UserType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户信息查询 DTO
 * 用于返回给前端的用户信息，隐藏敏感字段如密码哈希
 */

@Builder
public record UserInfoDTO(
        @Schema(description = "用户ID", example = "1")
        Long id,

        @Schema(description = "用户名", example = "chenao")
        String username,

        @Schema(description = "邮箱地址", example = "chenao@example.com")
        String email,

        @Schema(description = "手机号", example = "13800138000")
        String phone,

        @Schema(description = "真实姓名", example = "陈熬")
        String realName,

        @Schema(description = "头像URL", example = "https://example.com/avatar.jpg")
        String avatarUrl,

        @Schema(description = "用户类型", example = "STUDENT")
        UserType userType,

        @Schema(description = "账户状态", example = "ACTIVE")
        UserStatus status,

        @Schema(description = "最后登录时间")
        LocalDateTime lastLoginAt,

        @Schema(description = "最后登录IP地址", example = "192.168.1.1")
        String lastLoginIp,

        @Schema(description = "账户创建时间")
        LocalDateTime createdAt,

        @Schema(description = "账户最后更新时间")
        LocalDateTime updatedAt
) {
}
