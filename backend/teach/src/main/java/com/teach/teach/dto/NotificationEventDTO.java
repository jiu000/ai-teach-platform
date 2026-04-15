package com.teach.teach.dto;

import lombok.Builder;

import java.io.Serializable;
import java.util.List;

/**
 * 站内信事件消息传输对象
 */
@Builder
public record NotificationEventDTO(
        /** 业务类型 */
        String bizType,
        /** 标题 */
        String title,
        /** 内容 */
        String content,
        /** 通知等级 */
        String level,
        /** 发送者ID */
        Long senderId,
        /** 目标类型：USER/ROLE/ALL */
        String targetType,
        /** 目标用户ID（单个） */
        Long targetUserId,
        /** 目标用户ID列表（批量） */
        List<Long> targetUserIds,
        /** 目标角色编码 */
        String targetRoleCode,
        /** 关联业务ID */
        Long bizId,
        /** 业务状态 */
        String bizStatus,
        /** 跳转地址 */
        String actionUrl,
        /** 扩展字段（JSON） */
        String extraJson
) implements Serializable {
    private static final long serialVersionUID = 1L;
}