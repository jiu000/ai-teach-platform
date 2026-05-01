package com.teach.teach.controller;

import com.teach.teach.common.R;
import com.teach.teach.common.RC;
import com.teach.teach.dto.CreateConversationRequest;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.security.SecurityUser;
import com.teach.teach.service.AiConversationService;
import com.teach.teach.dto.VO.AiConversationVO;
import com.teach.teach.dto.VO.AiMessageVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ai/conversations")
@RequiredArgsConstructor
@Slf4j
public class AiConversationController {

    private final AiConversationService conversationService;
    private static final String LOG_PREFIX = "[AiConversationController]";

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

    /** 获取当前用户的会话列表 */
    @GetMapping
    public R<List<AiConversationVO>> listConversations() {
        Long userId = getCurrentUserId();
        log.info("{} 用户 {} 获取会话列表", LOG_PREFIX, userId);
        return R.success(conversationService.listConversations(userId));
    }

    /** 创建新会话 */
    @PostMapping
    public R<Long> createConversation(@RequestBody(required = false) CreateConversationRequest request) {
        Long userId = getCurrentUserId();
        String title = request != null ? request.title() : null;
        log.info("{} 用户 {} 创建新会话，标题: {}", LOG_PREFIX, userId, title);
        return R.success(conversationService.createConversation(userId, title));
    }

    /** 获取会话的消息列表 */
    @GetMapping("/{conversationId}/messages")
    public R<List<AiMessageVO>> getMessages(@PathVariable Long conversationId) {
        Long userId = getCurrentUserId();
        log.info("{} 用户 {} 获取会话 {} 的消息列表", LOG_PREFIX, userId, conversationId);
        return R.success(conversationService.getMessages(userId, conversationId));
    }

    /** 删除会话 */
    @DeleteMapping("/{conversationId}")
    public R<String> deleteConversation(@PathVariable Long conversationId) {
        Long userId = getCurrentUserId();
        log.info("{} 用户 {} 删除会话 {}", LOG_PREFIX, userId, conversationId);
        conversationService.deleteConversation(userId, conversationId);
        return R.success("会话删除成功");
    }

    /** 重命名会话 */
    @PutMapping("/{conversationId}/title")
    public R<String> updateTitle(
            @PathVariable Long conversationId,
            @RequestBody CreateConversationRequest request
    ) {
        Long userId = getCurrentUserId();
        log.info("{} 用户 {} 修改会话 {} 标题为: {}", LOG_PREFIX, userId, conversationId, request.title());
        conversationService.updateTitle(userId, conversationId, request.title());
        return R.success("会话标题修改成功");
    }
}