package com.teach.teach.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "找回密码/重置密码响应")
public record ResetPasswordDTO(
        @Schema(
                description = "邮箱地址",
                example = "zhangsan@example.com",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotBlank(message = "邮箱不能为空")
        @Email(message = "邮箱格式不正确")
        @JsonProperty("email")
        String email,


        @Schema(
                description = "新密码",
                example = "Admin@123",
                requiredMode = Schema.RequiredMode.REQUIRED,
                minLength = 8,
                maxLength = 100
        )
        @NotBlank(message = "新密码不能为空")
        @Size(min = 8, max = 100, message = "密码长度必须在8-100个字符之间")
        @JsonProperty(value = "newPassword", access = JsonProperty.Access.WRITE_ONLY)
        String newPassword,


        @Schema(
                description = "确认密码",
                example = "Admin@123",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotBlank(message = "确认密码不能为空")
        @JsonProperty(value = "confirmPassword", access = JsonProperty.Access.WRITE_ONLY)
        String confirmPassword,

        @Schema(
                description = "验证码",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotBlank(message = "验证码不能为空")
        @JsonProperty("verificationCode")
        String verificationCode


){
}
