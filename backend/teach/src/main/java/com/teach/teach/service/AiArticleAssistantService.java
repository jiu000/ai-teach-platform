package com.teach.teach.service;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface AiArticleAssistantService {
    /**
     * 流式回答关于文章的问题
     * @param articleId 文章ID
     * @param question  用户问题
     * @return SseEmitter 流式响应
     */
    SseEmitter chat(Long articleId, String question);
}
