package com.teach.teach.controller;

import com.teach.teach.common.RC;
import com.teach.teach.dto.HomeAiChatRequest;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.security.SecurityUser;
import com.teach.teach.service.HomeAiAssistantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/ai")
@Slf4j
@RequiredArgsConstructor
@Tag(name = "Home AI Assistant", description = "首页 AI 学习助手接口")
public class HomeAiAssistantController {
    private final HomeAiAssistantService homeAiAssistantService;

    /**
     * 获取当前登录用户ID
     */
    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof SecurityUser) {
            SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();
            return securityUser.getUser().getId();
        }
        throw new BusinessException(RC.USER_NOT_LOGIN);
    }

    @PostMapping(value = "/home-chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "首页 AI 助手对话", description = "根据用户问题推荐平台相关文章/视频/课程")
    public SseEmitter chat(@Valid @RequestBody HomeAiChatRequest request) {
        Long userId = getCurrentUserId();
        log.info("[HomeAiAssistant] 用户 {} 发起对话，question: {}, conversationId: {}",
                userId, request.question(), request.conversationId());
        return homeAiAssistantService.chat(userId, request.question(), request.conversationId());
    }
}
