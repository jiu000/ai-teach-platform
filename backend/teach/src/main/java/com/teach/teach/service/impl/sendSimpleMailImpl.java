package com.teach.teach.service.impl;

import com.teach.teach.dto.EmailMsgDTO;
import com.teach.teach.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;

import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class sendSimpleMailImpl implements EmailService {

    private final JavaMailSender mailSender;
    private static final String FROM_EMAIL = "3884374564@qq.com";
    /**
     * 发送简单文本邮件
     *
     * @param msg
     */
    @Override
    public void sendSimpleMail(EmailMsgDTO msg) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(FROM_EMAIL);
            message.setTo(msg.to());

            // 根据业务类型设置主题和内容
            String[] subjectAndContent = buildEmailContent(msg);
            message.setSubject(subjectAndContent[0]);
            message.setText(subjectAndContent[1]);

            mailSender.send(message);
            log.info("邮件已成功发送至: {} (业务类型: {})", msg.to(), msg.type());
        } catch (Exception e) {
            log.error("邮件发送失败，异常原因: {}", e.getMessage(), e);
            throw new RuntimeException("邮件发送失败", e);
        }
    }
    /**
     * 根据邮件类型构建主题和内容
     * @param msg 邮件消息 DTO
     * @return [主题, 内容]
     */
    private String[] buildEmailContent(EmailMsgDTO msg) {
        String type = msg.type();
        String code = msg.content();

        if ("REGISTRATION".equals(type)) {
            return new String[]{
                    "【AI教学平台】注册验证码",
                    String.format("您正在进行注册，验证码为：%s，5分钟内有效。\n\n如非本人操作，请忽略此邮件。", code)
            };
        } else if ("FORGOT_PASSWORD".equals(type)) {
            return new String[]{
                    "【AI教学平台】密码重置验证码",
                    String.format("您正在找回密码，验证码为：%s，请在5分钟内完成操作。\n\n如非本人操作，请忽略此邮件。", code)
            };
        } else {
            // 默认处理
            return new String[]{
                    "【AI教学平台】验证码",
                    String.format("您的验证码为：%s，有效期5分钟。\n\n如非本人操作，请忽略此邮件。", code)
            };
        }
    }
}
