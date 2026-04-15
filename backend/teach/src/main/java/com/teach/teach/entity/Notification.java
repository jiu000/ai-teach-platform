package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.teach.teach.enums.NotificationBizType;
import com.teach.teach.enums.NotificationLevel;
import com.teach.teach.enums.NotificationTargetType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 站内信主表实体类
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_notification")
public class Notification {

    /**
     * 通知ID，主键
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 业务类型
     */
    private NotificationBizType bizType;

    /**
     * 标题
     */
    private String title;

    /**
     * 内容
     */
    private String content;

    /**
     * 通知等级
     */
    private NotificationLevel level;

    /**
     * 发送者ID
     */
    private Long senderId;

    /**
     * 目标类型：USER/ROLE/ALL
     */
    private NotificationTargetType targetType;

    /**
     * 关联业务ID
     */
    private Long bizId;

    /**
     * 业务状态
     */
    private String bizStatus;

    /**
     * 跳转地址
     */
    private String actionUrl;

    /**
     * 扩展字段（JSON）
     */
    private String extraJson;

    /**
     * 记录创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 记录最后更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}