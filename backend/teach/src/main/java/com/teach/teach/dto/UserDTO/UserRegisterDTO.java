package com.teach.teach.dto.UserDTO;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserRegisterDTO(
    @Schema(
            description = "用户名",
            example = "zhangsan",
            requiredMode = Schema.RequiredMode.REQUIRED,
            minLength = 3,
            maxLength = 50
    )
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 50, message = "用户名长度必须在3-50个字符之间")
    @Pattern(
            regexp = "^[a-zA-Z0-9_-]+$",
            message = "用户名只能包含字母、数字、下划线和连字符"
    )
    @JsonProperty("username")
    String username,

    @Schema(
            description = "邮箱地址",
            example = "zhangsan@example.com",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    @Size(max = 100, message = "邮箱长度不能超过100个字符")
    @JsonProperty("email")
    String email,

    @Schema(
            description = "密码",
            example = "Admin@123",
            requiredMode = Schema.RequiredMode.REQUIRED,
            minLength = 8,
            maxLength = 100
    )
    @NotBlank(message = "密码不能为空")
    @Size(min = 8, max = 100, message = "密码长度必须在8-100个字符之间")
    @JsonProperty(value = "password", access = JsonProperty.Access.WRITE_ONLY)
    String password,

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

){}
