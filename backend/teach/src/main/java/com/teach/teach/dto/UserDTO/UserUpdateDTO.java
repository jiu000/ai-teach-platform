package com.teach.teach.dto.UserDTO;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import lombok.Data;


/**
 * 用户信息更新请求 DTO
 * 只支持修改非敏感信息，敏感信息（如密码）通过专门接口修改
 */
public record UserUpdateDTO(
        @Schema(description = "用户ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        Long id,

        @Schema(description = "头像URL", example = "https://example.com/avatar.jpg")
        String avatarUrl,

        @Schema(description = "手机号", example = "13800138000")
        @Pattern(
                regexp = "^1[3-9]\\d{9}$",
                message = "手机号码格式不正确"
        )
        String phone,

        @Schema(description = "真实姓名", example = "zhangsan")
        String realName
) {}