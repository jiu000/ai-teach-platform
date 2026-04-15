package com.teach.teach.service;

import com.teach.teach.dto.NotificationEventDTO;

/**
 * 站内信投递服务接口（通过 MQ 发送站内信事件）
 */
public interface NotificationDispatchService {

    /**
     * 发送站内信事件到 MQ
     * @param event 站内信事件
     */
    void send(NotificationEventDTO event);
}