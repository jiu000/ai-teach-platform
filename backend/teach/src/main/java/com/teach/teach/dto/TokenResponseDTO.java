package com.teach.teach.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 认证成功后的令牌响应对象
 */
@Schema(description = "认证令牌响应对象")
public record TokenResponseDTO(
        @Schema(description = "访问令牌")
        String accessToken,

        @Schema(description = "刷新令牌")
        String refreshToken,

        @Schema(description = "令牌类型")
        String tokenType,

        @Schema(description = "过期时间（秒）")
        long expiresIn
) {
    public static TokenResponseDTO of(String accessToken, String refreshToken, long expiresIn) {
        return new TokenResponseDTO(accessToken, refreshToken, "Bearer", expiresIn);
    }
}