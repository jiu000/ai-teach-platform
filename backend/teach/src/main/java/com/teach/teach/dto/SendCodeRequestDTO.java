package com.teach.teach.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record SendCodeRequestDTO (
        @Schema(description = "邮箱地址", example = "user@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "邮箱不能为空")
        @Email(message = "邮箱格式不正确")
        String email,

        @Schema(description = "业务类型", example = "REGISTRATION", allowableValues = {"REGISTRATION", "FORGOT_PASSWORD"})
        @NotBlank(message = "业务类型不能为空")
        @Pattern(regexp = "^(REGISTRATION|FORGOT_PASSWORD)$", message = "无效的业务类型")
        String type
){
}
