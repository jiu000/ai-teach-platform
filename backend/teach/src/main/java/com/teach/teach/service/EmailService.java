package com.teach.teach.service;

import com.teach.teach.dto.EmailMsgDTO;

public interface EmailService {
    /**
     * 发送简单文本邮件
     */
    void sendSimpleMail(EmailMsgDTO emailMsgDTO);
}
