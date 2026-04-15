package com.teach.teach.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.teach.teach.dto.NotificationDTO.NotificationQueryDTO;
import com.teach.teach.dto.NotificationEventDTO;
import com.teach.teach.dto.VO.NotificationVO;
import com.teach.teach.entity.NotificationUser;

/**
 * 站内信服务接口
 */
public interface NotificationService extends IService<NotificationUser> {

    /**
     * 根据 MQ 事件创建站内信并分发给目标用户
     * @param event 站内信事件
     */
    void createNotificationFromEvent(NotificationEventDTO event);

    /**
     * 分页查询用户站内信列表
     * @param userId 用户ID
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    IPage<NotificationVO> getMyNotificationPage(Long userId, NotificationQueryDTO queryDTO);

    /**
     * 统计用户未读站内信数量
     * @param userId 用户ID
     * @return 未读数量
     */
    Long countMyUnread(Long userId);

    /**
     * 标记单条站内信为已读
     * @param userId 用户ID
     * @param notificationUserId 收件箱记录ID
     */
    void markAsRead(Long userId, Long notificationUserId);

    /**
     * 标记用户所有站内信为已读
     * @param userId 用户ID
     */
    void markAllAsRead(Long userId);

    /**
     * 删除用户单条站内信
     * @param userId 用户ID
     * @param notificationUserId 收件箱记录ID
     */
    void deleteMyNotification(Long userId, Long notificationUserId);
}