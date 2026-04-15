package com.teach.teach.mq;

import com.teach.teach.config.NotificationMqConfig;
import com.teach.teach.dto.NotificationEventDTO;
import com.teach.teach.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 站内信消费者 - 监听站内信发送队列，异步处理站内信创建和分发
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class NotificationConsumer {

    private static final String LOG_PREFIX = "【NotificationConsumer】";

    private final NotificationService notificationService;

    @RabbitListener(queues = NotificationMqConfig.QUEUE_NOTIFICATION_SEND)
    public void handleNotification(NotificationEventDTO event) {
        log.info("{} 监听到站内信任务: bizType={}, title={}, targetType={}",
                LOG_PREFIX, event.bizType(), event.title(), event.targetType());
        try {
            notificationService.createNotificationFromEvent(event);
            log.info("{} 站内信处理成功: bizType={}, title={}",
                    LOG_PREFIX, event.bizType(), event.title());
        } catch (Exception e) {
            log.error("{} 站内信处理失败: {}", LOG_PREFIX, e.getMessage(), e);
        }
    }
}