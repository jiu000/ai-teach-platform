package com.teach.teach.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


/**
 * RabbitMQ 配置类
 */
@Configuration
public class RabbitMqConfig {

    // 认证相关交换机
    public static final String AUTH_EXCHANGE = "auth.direct.exchange";
    
    // 邮件发送队列
    public static final String EMAIL_QUEUE = "auth.email.queue";
    
    // 邮件发送路由键
    public static final String EMAIL_ROUTING_KEY = "auth.email.send";

    /**
     * 声明直接交换机
     */
    @Bean
    public DirectExchange authExchange() {
        return new DirectExchange(AUTH_EXCHANGE, true, false);
    }

    /**
     * 声明邮件队列
     */
    @Bean
    public Queue emailQueue() {
        return new Queue(EMAIL_QUEUE, true);
    }

    /**
     * 绑定邮件队列到交换机
     */
    @Bean
    public Binding bindingEmail() {
        return BindingBuilder.bind(emailQueue()).to(authExchange()).with(EMAIL_ROUTING_KEY);
    }

    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
