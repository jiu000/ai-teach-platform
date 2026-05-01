package com.teach.teach.dto.UserDTO;

import com.teach.teach.enums.UserType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record SetUserTypeDTO(
        @Schema(description = "用户id")
        @NotBlank(message = "用户id不能为空")
        Long userId,
        @Schema(description = "用户类型")
        @NotBlank(message = "用户类型不能为空")
        UserType userType

){

}
