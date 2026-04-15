package com.teach.teach.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ChangePasswordDTO(
        @Schema(description = "旧密码", example = "OldPassword123!")
        @NotBlank(message = "旧密码不能为空")
        String oldPassword,

        @Schema(description = "新密码", example = "NewPassword@123")
        @NotBlank(message = "新密码不能为空")
        @Size(min = 8, max = 20, message = "新密码长度需在8-20个字符之间")

        String newPassword,

        @Schema(description = "确认新密码", example = "NewPassword@123")
        @NotBlank(message = "确认密码不能为空")
        String confirmPassword
) {
    /**
     * 自定义验证：确保新密码和确认密码一致
     */
    public void validate() {
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("两次输入的新密码不一致");
        }
        if (oldPassword.equals(newPassword)) {
            throw new IllegalArgumentException("新密码不能与旧密码相同");
        }
    }
}
