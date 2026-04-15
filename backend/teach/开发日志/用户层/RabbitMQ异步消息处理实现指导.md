# RabbitMQ 异步消息处理实现指导

本项目利用 RabbitMQ 实现**认证业务与外部服务（如邮件系统）的解耦**，提高接口响应速度。

## 1. 消息模型设计

### 1.1 交换机与队列配置
- **Exchange**: `auth.direct.exchange` (Direct 类型)
- **Queue**: `auth.email.queue`
- **RoutingKey**: `auth.email.send`

## 2. 核心业务流转：异步发送验证码

### 2.1 生产者 (UserService)
在 `sendVerificationCode` 方法中，不直接调用邮件发送 API。
1. 构建 `EmailMsgDTO` 对象，包含：`to` (收件人), `content` (正文), `subject` (主题), `type` (业务类型)。
2. 调用 `rabbitTemplate.convertAndSend(...)` 将消息发送至交换机。
3. 接口直接向前端返回“验证码已发送”。

### 2.2 消费者 (EmailService/Listener)
创建一个独立的 Listener：
```java
@RabbitListener(queues = "auth.email.queue")
public void handleEmailMessage(EmailMsgDTO msg) {
    try {
        // 调用 JavaMailSender 发送真实邮件
        emailService.sendRealEmail(msg.getTo(), msg.getSubject(), msg.getContent());
    } catch (Exception e) {
        // 1. 记录日志
        // 2. 考虑是否需要死信队列或手动签收重试
    }
}
```

## 3. 高度复用性指导

### 3.1 消息补偿机制
为了防止 MQ 宕机导致消息丢失，建议：
- 开启 `publisher-confirm`（发送确认）。
- 在数据库中建立一个简单的 `operation_log` 或 `message_log`。在发送前记录，发送成功后标记。

### 3.2 邮件模板化
在消费者端，根据 `EmailMsgDTO.type` 动态选择邮件模板：
- `REGISTRATION` -> 使用“欢迎注册”模板。
- `FORGOT_PASSWORD` -> 使用“找回密码”模板。

这样 `UserService` 只需要传递核心数据，不需要关心邮件长什么样。
