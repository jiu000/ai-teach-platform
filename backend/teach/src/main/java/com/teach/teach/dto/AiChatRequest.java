package com.teach.teach.dto;

import jakarta.validation.constraints.NotBlank;

public record AiChatRequest(
        Long conversationId,  // 可选，为空则自动创建新会话
        @NotBlank String question
) {}