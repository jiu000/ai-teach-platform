
package com.teach.teach.dto;

import lombok.Builder;

import java.io.Serializable;
import java.util.Map;

/**
 * 邮件消息传输对象 (使用 Record 格式)
 */
@Builder
public record EmailMsgDTO(
        /** 收件人邮箱 */
        String to,
        /** 邮件主题 */
        String subject,
        /** 邮件内容（或验证码） */
        String content,
        /** 业务类型：REGISTRATION, FORGOT_PASSWORD */
        String type,
        /** 模板参数 */
        Map<String, Object> params
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
