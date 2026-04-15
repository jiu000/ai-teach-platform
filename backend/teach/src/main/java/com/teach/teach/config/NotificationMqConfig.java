package com.teach.teach.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NotificationMqConfig {

    // 站内信交换机
    public static final String NOTIFICATION_EXCHANGE = "notification.topic.exchange";

    // 队列名称
    public static final String QUEUE_NOTIFICATION_SEND = "notification.send.queue";

    // 路由键
    public static final String ROUTING_KEY_NOTIFICATION_SEND = "notification.send";

    /**
     * 声明站内信主题交换机
     */
    @Bean
    public TopicExchange notificationExchange() {
        return new TopicExchange(NOTIFICATION_EXCHANGE, true, false);
    }

    /**
     * 声明站内信发送队列
     */
    @Bean
    public Queue notificationSendQueue() {
        return QueueBuilder.durable(QUEUE_NOTIFICATION_SEND).build();
    }

    /**
     * 绑定发送队列到交换机
     */
    @Bean
    public Binding bindingNotificationSend() {
        return BindingBuilder.bind(notificationSendQueue())
                .to(notificationExchange())
                .with(ROUTING_KEY_NOTIFICATION_SEND);
    }

}
