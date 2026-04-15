package com.teach.teach.service.impl;

import com.teach.teach.config.NotificationMqConfig;
import com.teach.teach.dto.NotificationEventDTO;
import com.teach.teach.service.NotificationDispatchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationDispatchServiceImpl implements NotificationDispatchService {

    private static final String LOG_PREFIX = "[站内信投递] ";

    private final RabbitTemplate rabbitTemplate;

    /**
     * 发送站内信事件到 MQ
     *
     * @param event 站内信事件
     */
    @Override
    public void send(NotificationEventDTO event) {
        log.info("{}发送站内信事件: bizType={}, title={}, targetType={}",
                LOG_PREFIX, event.bizType(), event.title(), event.targetType());

        rabbitTemplate.convertAndSend(
                NotificationMqConfig.NOTIFICATION_EXCHANGE,
                NotificationMqConfig.ROUTING_KEY_NOTIFICATION_SEND,
                event
        );
    }
}
