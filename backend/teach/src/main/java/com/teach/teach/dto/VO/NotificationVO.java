package com.teach.teach.dto.VO;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站内信展示对象
 */
@Data
public class NotificationVO {

    /** 收件箱记录ID */
    private Long id;

    /** 通知ID */
    private Long notificationId;

    /** 标题 */
    private String title;

    /** 内容 */
    private String content;

    /** 通知等级 */
    private String level;

    /** 业务类型 */
    private String bizType;

    /** 关联业务ID */
    private Long bizId;

    /** 业务状态 */
    private String bizStatus;

    /** 跳转地址 */
    private String actionUrl;

    /** 是否已读 */
    private Boolean isRead;

    /** 已读时间 */
    private LocalDateTime readAt;

    /** 创建时间 */
    private LocalDateTime createdAt;
}