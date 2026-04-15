package com.teach.teach.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ArticleAiChatRequest (
        @NotNull(message = "文章id不能为空")
        Long articleId,
        @NotBlank(message = "问题不能为空")
        String question
){
}
