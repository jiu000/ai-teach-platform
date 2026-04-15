package com.teach.teach.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.teach.teach.common.R;
import com.teach.teach.common.RC;
import com.teach.teach.dto.NotificationDTO.NotificationQueryDTO;
import com.teach.teach.dto.VO.NotificationVO;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.security.SecurityUser;
import com.teach.teach.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/notification")
@RequiredArgsConstructor
@Tag(name = "站内信管理", description = "用户站内信查看、标记已读、删除等操作")
public class NotificationController {

    private static final String LOG_PREFIX = "[NotificationController]: ";

    private final NotificationService notificationService;

    @PostMapping("/page")
    @Operation(summary = "分页查询站内信", description = "查询当前用户的站内信列表，支持按已读状态和业务类型筛选")
    public R<IPage<NotificationVO>> getMyNotificationPage(@RequestBody NotificationQueryDTO queryDTO) {
        Long userId = getCurrentUserId();
        log.info("{} 用户 {} 查询站内信列表", LOG_PREFIX, userId);
        return R.success(notificationService.getMyNotificationPage(userId, queryDTO));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "获取未读数量", description = "获取当前用户未读站内信数量")
    public R<Long> getUnreadCount() {
        Long userId = getCurrentUserId();
        return R.success(notificationService.countMyUnread(userId));
    }

    @PostMapping("/read/{notificationUserId}")
    @Operation(summary = "标记已读", description = "将指定站内信标记为已读")
    public R<Void> markAsRead(@PathVariable Long notificationUserId) {
        Long userId = getCurrentUserId();
        log.info("{} 用户 {} 标记站内信 {} 为已读", LOG_PREFIX, userId, notificationUserId);
        notificationService.markAsRead(userId, notificationUserId);
        return R.success();
    }

    @PostMapping("/read-all")
    @Operation(summary = "全部标记已读", description = "将当前用户所有未读站内信标记为已读")
    public R<Void> markAllAsRead() {
        Long userId = getCurrentUserId();
        log.info("{} 用户 {} 全部标记已读", LOG_PREFIX, userId);
        notificationService.markAllAsRead(userId);
        return R.success();
    }

    @DeleteMapping("/{notificationUserId}")
    @Operation(summary = "删除站内信", description = "删除指定的站内信记录")
    public R<Void> deleteMyNotification(@PathVariable Long notificationUserId) {
        Long userId = getCurrentUserId();
        log.info("{} 用户 {} 删除站内信 {}", LOG_PREFIX, userId, notificationUserId);
        notificationService.deleteMyNotification(userId, notificationUserId);
        return R.success();
    }

    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof SecurityUser) {
            SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();
            return securityUser.getUser().getId();
        }
        throw new BusinessException(RC.USER_NOT_LOGIN);
    }

}
