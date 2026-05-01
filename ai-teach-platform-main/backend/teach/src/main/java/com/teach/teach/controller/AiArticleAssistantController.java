package com.teach.teach.controller;

import com.teach.teach.dto.ArticleAiChatRequest;
import com.teach.teach.service.AiArticleAssistantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/ai")
@Slf4j
@RequiredArgsConstructor
@Tag(name = "AI Article Assistant", description = "AI 文章助手接口")
public class AiArticleAssistantController {
    private final AiArticleAssistantService aiArticleAssistantService;

    @PostMapping(value = "/article-chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "AI 文章助手对话", description = "基于文章内容进行 AI 流式对话")
    public SseEmitter chat(@Valid @RequestBody ArticleAiChatRequest request) {
        log.info("[AiArticleAssistant] 收到文章助手请求，articleId: {}, question: {}",
                request.articleId(), request.question());
        return aiArticleAssistantService.chat(request.articleId(), request.question());
    }

}
