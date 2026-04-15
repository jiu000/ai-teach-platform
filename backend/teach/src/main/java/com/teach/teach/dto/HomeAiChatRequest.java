package com.teach.teach.dto;

import jakarta.validation.constraints.NotBlank;

public record HomeAiChatRequest(
        @NotBlank(message = "问题不能为空")
        String question,
        Long conversationId  // 可选，为空则自动创建新会话
) {
}