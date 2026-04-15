package com.teach.teach.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ArticleReviewMqConfig {

    // 文章审核交换机（复用站内信的 topic exchange 或单独创建）
    public static final String ARTICLE_REVIEW_EXCHANGE = "article.review.exchange";

    // 文章审核队列
    public static final String QUEUE_ARTICLE_REVIEW = "article.review.queue";

    // 路由键
    public static final String ROUTING_KEY_ARTICLE_REVIEW = "article.review";

    /**
     * 声明文章审核交换机
     */
    @Bean
    public TopicExchange articleReviewExchange() {
        return new TopicExchange(ARTICLE_REVIEW_EXCHANGE, true, false);
    }

    /**
     * 声明文章审核队列
     */
    @Bean
    public Queue articleReviewQueue() {
        return QueueBuilder.durable(QUEUE_ARTICLE_REVIEW).build();
    }

    /**
     * 绑定审核队列到交换机
     */
    @Bean
    public Binding bindingArticleReview() {
        return BindingBuilder.bind(articleReviewQueue())
                .to(articleReviewExchange())
                .with(ROUTING_KEY_ARTICLE_REVIEW);
    }

}
