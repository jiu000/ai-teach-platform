package com.teach.teach.mq;

import com.teach.teach.config.RabbitMqConfig;
import com.teach.teach.dto.EmailMsgDTO;
import com.teach.teach.service.EmailService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmailConsumer {
    private final EmailService emailService;

    @RabbitListener(queues = RabbitMqConfig.EMAIL_QUEUE)
    public void handleEmailMessage(EmailMsgDTO message){
        log.info("MQ 监听到邮件发送任务: 目标={}, 类型={}", message.to(), message.type());

        try {
            emailService.sendSimpleMail(message);
            log.info("邮件发送成功: {}", message.to());
        } catch (Exception e) {
            log.error("邮件发送失败: {}", e.getMessage(), e);
            // 此处可引入死信队列或重试机制
        }
    }

}
