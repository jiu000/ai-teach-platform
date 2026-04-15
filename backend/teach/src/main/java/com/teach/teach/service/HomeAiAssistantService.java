package com.teach.teach.service;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface HomeAiAssistantService {
    /**
     * 根据用户问题检索平台资源并流式返回 AI 推荐
     *
     * @param userId 用户ID
     * @param question 用户问题
     * @param conversationId 会话ID（可选，为空则自动创建新会话）
     * @return SseEmitter 流式响应
     */
    SseEmitter chat(Long userId, String question, Long conversationId);
}
