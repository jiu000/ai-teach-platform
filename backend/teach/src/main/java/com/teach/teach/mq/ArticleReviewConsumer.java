package com.teach.teach.mq;

import com.teach.teach.config.ArticleReviewMqConfig;
import com.teach.teach.dto.AiReviewResult;
import com.teach.teach.dto.ArticleReviewMessageDTO;
import com.teach.teach.dto.NotificationEventDTO;
import com.teach.teach.entity.Article;
import com.teach.teach.enums.ArticleStatus;
import com.teach.teach.enums.NotificationBizType;
import com.teach.teach.enums.NotificationLevel;
import com.teach.teach.enums.NotificationTargetType;
import com.teach.teach.mapper.ArticleMapper;
import com.teach.teach.service.AiContentReviewService;
import com.teach.teach.service.ArticleService;
import com.teach.teach.service.NotificationDispatchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class ArticleReviewConsumer {
    private final AiContentReviewService aiContentReviewService;
    private final ArticleMapper articleMapper;
    private final NotificationDispatchService notificationDispatchService;
    private final ArticleService articleService;

    private static final String LOG_PREFIX = "[文章审核消费者] ";

    @RabbitListener(queues = ArticleReviewMqConfig.QUEUE_ARTICLE_REVIEW)
    public void handleArticleReview(ArticleReviewMessageDTO message) {
        Long articleId = message.getArticleId();
        log.info("{}收到文章审核消息，文章ID: {}, 标题: {}", LOG_PREFIX, articleId, message.getTitle());

        try {
            // 1. 调用 AI 审核服务
            AiReviewResult result = aiContentReviewService.reviewArticle(
                    message.getTitle(), message.getContent()
            );

            // 2. 查询文章当前状态（防止已被用户删除或修改）
            Article article = articleMapper.selectById(articleId);
            if (article == null) {
                log.warn("{}文章已不存在，跳过审核结果处理，文章ID: {}", LOG_PREFIX, articleId);
                return;
            }

            // 只处理"审核中"状态的文章
            if (article.getStatus() != ArticleStatus.REVIEWING) {
                log.warn("{}文章状态已变更为 {}，跳过审核结果处理，文章ID: {}",
                        LOG_PREFIX, article.getStatus(), articleId);
                return;
            }

            if (result.passed()) {
                // 3a. 审核通过 → 更新状态为 PUBLISHED
                article.setStatus(ArticleStatus.PUBLISHED);
                article.setReviewReason(null);
                articleMapper.updateById(article);

                log.info("{}文章审核通过，已发布，文章ID: {}", LOG_PREFIX, articleId);

                // 发送站内信通知作者：审核通过
                sendNotification(
                        message.getAuthorId(),
                        articleId,
                        message.getTitle(),
                        "APPROVED",
                        "您的文章《" + message.getTitle() + "》已通过AI审核，已自动发布。",
                        NotificationLevel.NORMAL
                );

            } else {
                // 3b. 审核不通过 → 更新状态为 DRAFT，记录原因
                article.setStatus(ArticleStatus.DRAFT);
                article.setReviewReason(result.reason());
                articleMapper.updateById(article);

                log.info("{}文章审核不通过，已退回为草稿，文章ID: {}, 原因: {}",
                        LOG_PREFIX, articleId, result.reason());

                // 发送站内信通知作者：审核不通过
                sendNotification(
                        message.getAuthorId(),
                        articleId,
                        message.getTitle(),
                        "REJECTED",
                        "您的文章《" + message.getTitle() + "》未通过AI审核，已退回为草稿。\n不通过原因：" + result.reason() + "\n请修改后重新提交。",
                        NotificationLevel.IMPORTANT
                );
            }

            // 统一清除文章相关缓存（详情、分页、推荐、热门排行、热门标签）
            articleService.clearArticleCache(articleId);

        } catch (Exception e) {
            log.error("{}文章审核处理异常，文章ID: {}, 错误: {}", LOG_PREFIX, articleId, e.getMessage(), e);

            // 异常时将文章退回为草稿，避免卡在"审核中"
            try {
                Article article = articleMapper.selectById(articleId);
                if (article != null && article.getStatus() == ArticleStatus.REVIEWING) {
                    article.setStatus(ArticleStatus.DRAFT);
                    article.setReviewReason("AI审核服务异常，请稍后重新提交");
                    articleMapper.updateById(article);

                    // 清除缓存
                    articleService.clearArticleCache(articleId);

                    sendNotification(
                            message.getAuthorId(),
                            articleId,
                            message.getTitle(),
                            "FAILED",
                            "您的文章《" + message.getTitle() + "》AI审核时出现异常，已退回为草稿。请稍后重新提交审核。",
                            NotificationLevel.IMPORTANT
                    );
                }
            } catch (Exception ex) {
                log.error("{}审核异常后的回退处理也失败，文章ID: {}", LOG_PREFIX, articleId, ex);
            }
        }
    }

    /**
     * 发送站内信通知
     */
    private void sendNotification(Long targetUserId, Long articleId, String articleTitle,
                                  String bizStatus, String content, NotificationLevel level) {
        try {
            NotificationEventDTO event = NotificationEventDTO.builder()
                    .bizType(NotificationBizType.ARTICLE_AUDIT.getCode())
                    .title("文章审核结果通知")
                    .content(content)
                    .level(level.getCode())
                    .senderId(0L) // 系统发送，senderId 为 0
                    .targetType(NotificationTargetType.USER.getCode())
                    .targetUserId(targetUserId)
                    .bizId(articleId)
                    .bizStatus(bizStatus)
                    .actionUrl("/teacher/article/edit/" + articleId)
                    .build();

            notificationDispatchService.send(event);
            log.info("{}站内信已发送，目标用户: {}, 文章ID: {}, 状态: {}",
                    LOG_PREFIX, targetUserId, articleId, bizStatus);

        } catch (Exception e) {
            log.error("{}站内信发送失败，目标用户: {}, 文章ID: {}",
                    LOG_PREFIX, targetUserId, articleId, e);
        }
    }

}
