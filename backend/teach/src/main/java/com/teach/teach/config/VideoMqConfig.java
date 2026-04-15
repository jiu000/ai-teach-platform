package com.teach.teach.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 视频服务RabbitMQ配置
 * 声明视频相关的交换机、队列和绑定关系
 */
@Configuration
public class VideoMqConfig {

    // 视频服务交换机
    public static final String VIDEO_EXCHANGE = "video.topic.exchange";
    
    // 队列名称
    public static final String QUEUE_VIDEO_TRANSCODE = "video.transcode.queue";
    public static final String QUEUE_VIDEO_PUBLISH = "video.publish.queue";
    public static final String QUEUE_VIDEO_INTERACTION = "video.interaction.queue";
    
    // 路由键
    public static final String ROUTING_KEY_TRANSCODE = "video.transcode";
    public static final String ROUTING_KEY_PUBLISH = "video.publish";
    public static final String ROUTING_KEY_INTERACTION = "video.interaction";

    /**
     * 声明视频主题交换机
     */
    @Bean
    public TopicExchange videoExchange() {
        return new TopicExchange(VIDEO_EXCHANGE, true, false);
    }

    /**
     * 声明视频转码队列
     */
    @Bean
    public Queue videoTranscodeQueue() {
        return QueueBuilder.durable(QUEUE_VIDEO_TRANSCODE).build();
    }

    /**
     * 声明视频发布队列
     */
    @Bean
    public Queue videoPublishQueue() {
        return QueueBuilder.durable(QUEUE_VIDEO_PUBLISH).build();
    }

    /**
     * 声明视频交互队列
     */
    @Bean
    public Queue videoInteractionQueue() {
        return QueueBuilder.durable(QUEUE_VIDEO_INTERACTION).build();
    }

    /**
     * 绑定转码队列到交换机
     */
    @Bean
    public Binding bindingTranscode() {
        return BindingBuilder.bind(videoTranscodeQueue())
                .to(videoExchange())
                .with(ROUTING_KEY_TRANSCODE);
    }

    /**
     * 绑定发布队列到交换机
     */
    @Bean
    public Binding bindingPublish() {
        return BindingBuilder.bind(videoPublishQueue())
                .to(videoExchange())
                .with(ROUTING_KEY_PUBLISH);
    }

    /**
     * 绑定交互队列到交换机
     */
    @Bean
    public Binding bindingInteraction() {
        return BindingBuilder.bind(videoInteractionQueue())
                .to(videoExchange())
                .with(ROUTING_KEY_INTERACTION);
    }
}