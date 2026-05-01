package com.teach.teach.mq;

import com.teach.teach.config.ExerciseReviewMqConfig;
import com.teach.teach.dto.AiReviewResult;
import com.teach.teach.dto.ExerciseReviewMessageDTO;
import com.teach.teach.dto.NotificationEventDTO;
import com.teach.teach.entity.ExerciseQuestion;
import com.teach.teach.enums.ExerciseQuestionStatus;
import com.teach.teach.enums.NotificationBizType;
import com.teach.teach.enums.NotificationLevel;
import com.teach.teach.enums.NotificationTargetType;
import com.teach.teach.mapper.ExerciseQuestionMapper;
import com.teach.teach.service.AiContentReviewService;
import com.teach.teach.service.ExerciseQuestionService;
import com.teach.teach.service.NotificationDispatchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class ExerciseReviewConsumer {
    private final AiContentReviewService aiContentReviewService;
    private final ExerciseQuestionMapper exerciseQuestionMapper;
    private final NotificationDispatchService notificationDispatchService;

    private static final String LOG_PREFIX = "[题目审核消费者] ";

    @RabbitListener(queues = ExerciseReviewMqConfig.QUEUE_EXERCISE_REVIEW)
    public void handleExerciseReview(ExerciseReviewMessageDTO message) {
        Long questionId = message.getQuestionId();
        log.info("{}收到题目审核消息，题目ID: {}, 标题: {}", LOG_PREFIX, questionId, message.getTitle());

        try {
            // 1. 调用 AI 审核服务
            AiReviewResult result = aiContentReviewService.reviewQuestion(
                    message.getTitle(), message.getContent(), message.getAnswer()
            );

            // 2. 查询题目当前状态
            ExerciseQuestion question = exerciseQuestionMapper.selectById(questionId);
            if (question == null) {
                log.warn("{}题目已不存在，跳过审核结果处理，题目ID: {}", LOG_PREFIX, questionId);
                return;
            }

            if (question.getStatus() != ExerciseQuestionStatus.REVIEWING) {
                log.warn("{}题目状态已变更为 {}，跳过审核结果处理，题目ID: {}",
                        LOG_PREFIX, question.getStatus(), questionId);
                return;
            }

            if (result.passed()) {
                // 审核通过 → PUBLISHED
                question.setStatus(ExerciseQuestionStatus.PUBLISHED);
                question.setReviewReason(null);
                exerciseQuestionMapper.updateById(question);

                log.info("{}题目审核通过，已发布，题目ID: {}", LOG_PREFIX, questionId);

                sendNotification(
                        message.getCreatorId(),
                        questionId,
                        message.getTitle(),
                        "APPROVED",
                        "您的题目《" + message.getTitle() + "》已通过AI审核，已自动发布。",
                        NotificationLevel.NORMAL
                );
            } else {
                // 审核不通过 → DRAFT
                question.setStatus(ExerciseQuestionStatus.DRAFT);
                question.setReviewReason(result.reason());
                exerciseQuestionMapper.updateById(question);

                log.info("{}题目审核不通过，已退回为草稿，题目ID: {}, 原因: {}",
                        LOG_PREFIX, questionId, result.reason());

                sendNotification(
                        message.getCreatorId(),
                        questionId,
                        message.getTitle(),
                        "REJECTED",
                        "您的题目《" + message.getTitle() + "》未通过AI审核，已退回为草稿。\n不通过原因：" + result.reason() + "\n请修改后重新提交。",
                        NotificationLevel.IMPORTANT
                );
            }

        } catch (Exception e) {
            log.error("{}题目审核处理异常，题目ID: {}, 错误: {}", LOG_PREFIX, questionId, e.getMessage(), e);

            try {
                ExerciseQuestion question = exerciseQuestionMapper.selectById(questionId);
                if (question != null && question.getStatus() == ExerciseQuestionStatus.REVIEWING) {
                    question.setStatus(ExerciseQuestionStatus.DRAFT);
                    question.setReviewReason("AI审核服务异常，请稍后重新提交");
                    exerciseQuestionMapper.updateById(question);

                    sendNotification(
                            message.getCreatorId(),
                            questionId,
                            message.getTitle(),
                            "FAILED",
                            "您的题目《" + message.getTitle() + "》AI审核时出现异常，已退回为草稿。请稍后重新提交审核。",
                            NotificationLevel.IMPORTANT
                    );
                }
            } catch (Exception ex) {
                log.error("{}审核异常后的回退处理也失败，题目ID: {}", LOG_PREFIX, questionId, ex);
            }
        }
    }

    private void sendNotification(Long targetUserId, Long questionId, String questionTitle,
                                  String bizStatus, String content, NotificationLevel level) {
        try {
            NotificationEventDTO event = NotificationEventDTO.builder()
                    .bizType(NotificationBizType.EXERCISE_AUDIT.getCode())
                    .title("题目审核结果通知")
                    .content(content)
                    .level(level.getCode())
                    .senderId(0L)
                    .targetType(NotificationTargetType.USER.getCode())
                    .targetUserId(targetUserId)
                    .bizId(questionId)
                    .bizStatus(bizStatus)
                    .actionUrl("/teacher/question-bank")
                    .build();

            notificationDispatchService.send(event);
            log.info("{}站内信已发送，目标用户: {}, 题目ID: {}, 状态: {}",
                    LOG_PREFIX, targetUserId, questionId, bizStatus);

        } catch (Exception e) {
            log.error("{}站内信发送失败，目标用户: {}, 题目ID: {}",
                    LOG_PREFIX, targetUserId, questionId, e);
        }
    }
}
