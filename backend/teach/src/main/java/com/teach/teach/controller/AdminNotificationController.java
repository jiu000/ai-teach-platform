package com.teach.teach.controller;


import com.teach.teach.common.R;
import com.teach.teach.common.RC;
import com.teach.teach.dto.NotificationDTO;
import com.teach.teach.dto.NotificationEventDTO;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.security.SecurityUser;
import com.teach.teach.service.NotificationDispatchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/admin/notification")
@RequiredArgsConstructor
@Tag(name = "管理员站内信管理", description = "管理员发布系统公告等操作")
public class AdminNotificationController {
    private static final String LOG_PREFIX = "[AdminNotificationController]: ";

    private final NotificationDispatchService notificationDispatchService;

    @PostMapping("/system-notice")
    @PreAuthorize("hasAnyRole('ADMIN','SUOER_ADMIN')")
    @Operation(summary = "发布系统公告",description = "管理员发布系统公告，支持按角色或全体用户发送")
    public R<Void> creatSystemNotice(@Valid @RequestBody NotificationDTO.SystemNoticeCreateDTO dto){
        Long senderId = getCurrentUserId();
        log.info("{} 管理员 {} 发布系统公告: title={}", LOG_PREFIX, senderId, dto.title());

        NotificationEventDTO event = NotificationEventDTO.builder()
                .bizType("SYSTEM_NOTICE")
                .title(dto.title())
                .content(dto.content())
                .level(dto.level())
                .senderId(senderId)
                .targetType(dto.targetType())
                .targetRoleCode(dto.targetRoleCode())
                .actionUrl(dto.actionUrl())
                .build();

        notificationDispatchService.send(event);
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
