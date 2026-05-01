# 文章AI异步审核 — 后端修改指南（最终版）

## 一、需求概述

将文章发布时的 AI 内容审核从 **同步阻塞** 改为 **异步非阻塞**：

| 项目 | 修改前（同步） | 修改后（异步） |
|------|-------------|-------------|
| 用户点击发布 | 等待 AI 审核完成才返回 | 立即返回"文章上传成功，等待审核中" |
| 审核失败处理 | 直接抛异常，文章不会被保存 | 文章先保存为"审核中"状态，审核失败后改为"草稿" |
| 用户感知 | 请求耗时长（AI 调用可能数秒） | 请求秒级返回，审核结果通过站内信通知 |
| 审核结果通知 | 无通知机制 | 通过站内信告知用户审核结果 |

---

## 二、整体架构

```
【修改前 - 同步流程】
用户发布 → Controller → Service.createArticle()
                           ├── aiReviewService.reviewArticle() ← 同步阻塞等待AI
                           ├── 审核通过 → 保存文章(PUBLISHED)
                           └── 审核失败 → 抛BusinessException，文章不保存

【修改后 - 异步流程】
用户发布 → Controller → Service（createArticle / updateArticle / updateStatus）
                           ├── 保存文章(REVIEWING状态) ← 立即返回
                           └── 发送MQ消息到 article.review.queue

                        ArticleReviewConsumer ← 监听MQ队列
                           ├── aiReviewService.reviewArticle() ← 异步执行AI审核
                           ├── 审核通过 → 更新状态(PUBLISHED) + 清缓存 + 发站内信
                           ├── 审核不通过 → 更新状态(DRAFT) + 记录原因 + 清缓存 + 发站内信
                           └── AI异常 → 退回为DRAFT + 清缓存 + 发站内信通知重试
```

---

## 三、修改文件总览

| 序号 | 文件 | 操作 | 说明 |
|------|------|------|------|
| 1 | `enums/ArticleStatus.java` | **修改** | 新增 `REVIEWING` 枚举值 |
| 2 | `entity/Article.java` | **修改** | 新增 `reviewReason` 字段 |
| 3 | 数据库 `article` 表 | **SQL** | 新增 `review_reason` 列 |
| 4 | `config/ArticleReviewMqConfig.java` | **新建** | 文章审核 MQ 交换机、队列、路由键 |
| 5 | `dto/ArticleReviewMessageDTO.java` | **新建** | 文章审核 MQ 消息体 |
| 6 | `mq/ArticleReviewConsumer.java` | **新建** | MQ 消费者：异步审核 + 更新状态 + 清缓存 + 发站内信 |
| 7 | `service/impl/ArticleServiceImpl.java` | **修改** | `createArticle`、`updateArticle`、`updateStatus` 三个方法改为异步；`getArticleDetail` 允许作者查看非公开文章；新增 `getCurrentUserIdOrNull` 辅助方法；`convertToVO` 新增 reviewReason |
| 8 | `controller/ArticleController.java` | **修改** | `createArticle`、`publishArticle`、`updateArticleStatus` 返回消息改为"等待审核中" |
| 9 | `dto/VO/ArticleVO.java` | **修改** | 新增 `reviewReason` 字段 |

---

## 四、详细修改步骤

### 步骤 1：修改 ArticleStatus 枚举 — 新增 REVIEWING 状态

**文件**：`backend/teach/src/main/java/com/teach/teach/enums/ArticleStatus.java`

在 `DRAFT` 和 `PUBLISHED` 之间新增 `REVIEWING`：

```java
@Getter
public enum ArticleStatus {
    DRAFT("DRAFT", "草稿"),
    REVIEWING("REVIEWING", "审核中"),    // ← 新增
    PUBLISHED("PUBLISHED", "已发布"),
    OFFLINE("OFFLINE", "已下架");

    // ... 其余代码不变
}
```

---

### 步骤 2：Article 实体新增审核原因字段

**文件**：`backend/teach/src/main/java/com/teach/teach/entity/Article.java`

在 `status` 字段之后新增：

```java
/**
 * 发布状态
 */
private ArticleStatus status;

/**
 * AI审核不通过原因
 */
private String reviewReason;    // ← 新增
```

---

### 步骤 3：数据库新增字段

在 MySQL 中执行：

```sql
ALTER TABLE `article`
ADD COLUMN `review_reason` VARCHAR(500) DEFAULT NULL COMMENT 'AI审核不通过原因' AFTER `status`;
```

---

### 步骤 4：新增文章审核 MQ 配置

**新建文件**：`backend/teach/src/main/java/com/teach/teach/config/ArticleReviewMqConfig.java`

```java
package com.teach.teach.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ArticleReviewMqConfig {

    public static final String ARTICLE_REVIEW_EXCHANGE = "article.review.exchange";
    public static final String QUEUE_ARTICLE_REVIEW = "article.review.queue";
    public static final String ROUTING_KEY_ARTICLE_REVIEW = "article.review";

    @Bean
    public TopicExchange articleReviewExchange() {
        return new TopicExchange(ARTICLE_REVIEW_EXCHANGE, true, false);
    }

    @Bean
    public Queue articleReviewQueue() {
        return QueueBuilder.durable(QUEUE_ARTICLE_REVIEW).build();
    }

    @Bean
    public Binding bindingArticleReview() {
        return BindingBuilder.bind(articleReviewQueue())
                .to(articleReviewExchange())
                .with(ROUTING_KEY_ARTICLE_REVIEW);
    }
}
```

---

### 步骤 5：新建文章审核 MQ 消息 DTO

**新建文件**：`backend/teach/src/main/java/com/teach/teach/dto/ArticleReviewMessageDTO.java`

```java
package com.teach.teach.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ArticleReviewMessageDTO implements Serializable {
    /** 文章ID */
    private Long articleId;
    /** 文章标题 */
    private String title;
    /** 文章内容 */
    private String content;
    /** 作者ID（用于发送站内信通知） */
    private Long authorId;
}
```

---

### 步骤 6：新建文章审核 MQ 消费者（核心）

**新建文件**：`backend/teach/src/main/java/com/teach/teach/mq/ArticleReviewConsumer.java`

这是异步审核的核心处理类，负责：调用 AI 审核 → 更新文章状态 → 清除缓存 → 发送站内信

```java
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

            // 只处理"审核中"状态的文章（幂等性保障）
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

                sendNotification(
                        message.getAuthorId(), articleId, message.getTitle(),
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

                sendNotification(
                        message.getAuthorId(), articleId, message.getTitle(),
                        "REJECTED",
                        "您的文章《" + message.getTitle() + "》未通过AI审核，已退回为草稿。\n不通过原因："
                                + result.reason() + "\n请修改后重新提交。",
                        NotificationLevel.IMPORTANT
                );
            }

            // 4. 统一清除文章相关缓存（详情、分页、推荐、热门排行、热门标签）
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

                    articleService.clearArticleCache(articleId);

                    sendNotification(
                            message.getAuthorId(), articleId, message.getTitle(),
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

    private void sendNotification(Long targetUserId, Long articleId, String articleTitle,
                                  String bizStatus, String content, NotificationLevel level) {
        try {
            NotificationEventDTO event = NotificationEventDTO.builder()
                    .bizType(NotificationBizType.ARTICLE_AUDIT.getCode())
                    .title("文章审核结果通知")
                    .content(content)
                    .level(level.getCode())
                    .senderId(0L)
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
```

> **关键设计说明**：
> - **缓存清理**：调用 `articleService.clearArticleCache(articleId)` 统一清除全部 5 种缓存，避免手动遗漏
> - **幂等性**：处理前检查文章状态必须为 `REVIEWING`，防止重复消费
> - **异常兜底**：AI 审核异常时自动退回为草稿，不会让文章永久卡在"审核中"

---

### 步骤 7：修改 ArticleServiceImpl — 核心改动

**文件**：`backend/teach/src/main/java/com/teach/teach/service/impl/ArticleServiceImpl.java`

#### 7.1 新增导入

```java
import com.teach.teach.config.ArticleReviewMqConfig;
import com.teach.teach.dto.ArticleReviewMessageDTO;
```

确保已有依赖注入（`@RequiredArgsConstructor` 自动注入）：

```java
private final RabbitTemplate rabbitTemplate;
```

#### 7.2 修改 `createArticle()` 方法

将同步审核逻辑替换为异步发 MQ：

```java
@Override
@Transactional(rollbackFor = Exception.class)
public Long createArticle(ArticleCreateDTO dto, Long authorId) {
    if (dto == null || authorId == null || authorId <= 0) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "创建文章时参数为空");
    }

    ArticleStatus targetStatus = dto.status() != null ? dto.status() : ArticleStatus.DRAFT;

    // 【改动】如果用户选择发布，则先保存为"审核中"状态
    ArticleStatus saveStatus = targetStatus;
    if (targetStatus == ArticleStatus.PUBLISHED) {
        saveStatus = ArticleStatus.REVIEWING;
    }

    Article article = Article.builder()
            .title(dto.title())
            .content(dto.content())
            .summary(dto.summary())
            .coverUrl(dto.coverUrl())
            .authorId(authorId)
            .subjectId(dto.subjectId())
            .viewCount(0L)
            .status(saveStatus)
            .build();
    this.save(article);

    // 【改动】如果目标是发布，发送 MQ 消息触发异步 AI 审核
    if (targetStatus == ArticleStatus.PUBLISHED) {
        ArticleReviewMessageDTO reviewMessage = ArticleReviewMessageDTO.builder()
                .articleId(article.getId())
                .title(dto.title())
                .content(dto.content())
                .authorId(authorId)
                .build();

        rabbitTemplate.convertAndSend(
                ArticleReviewMqConfig.ARTICLE_REVIEW_EXCHANGE,
                ArticleReviewMqConfig.ROUTING_KEY_ARTICLE_REVIEW,
                reviewMessage
        );

        log.info("[ArticleService] 文章已保存为审核中状态，已发送审核消息，文章ID: {}", article.getId());
    }

    if (dto.tags() != null && !dto.tags().isEmpty()) {
        articleTagService.bindTags(article.getId(), dto.tags());
    }
    clearAllArticleCache();
    return article.getId();
}
```

#### 7.3 修改 `updateArticle()` 方法

原始代码直接 `article.setStatus(dto.status())`，**会绕过审核**，必须加入审核逻辑：

```java
@Override
@Transactional(rollbackFor = Exception.class)
public void updateArticle(Long id, ArticleUpdateDTO dto, Long userId) {
    Article article = getAndCheckAuthor(id, userId);

    article.setTitle(dto.title());
    article.setContent(dto.content());
    article.setSummary(dto.summary());
    article.setCoverUrl(dto.coverUrl());
    article.setSubjectId(dto.subjectId());

    // 【改动】判断目标状态：如果要发布，走异步审核流程
    ArticleStatus targetStatus = dto.status() != null ? dto.status() : article.getStatus();
    if (targetStatus == ArticleStatus.PUBLISHED) {
        article.setStatus(ArticleStatus.REVIEWING);
        article.setReviewReason(null);
    } else {
        article.setStatus(targetStatus);
    }

    this.updateById(article);

    articleTagService.removeByArticleId(id);
    if (dto.tags() != null) {
        articleTagService.bindTags(id, dto.tags());
    }

    // 【改动】如果目标是发布，发送 MQ 消息触发异步 AI 审核
    if (targetStatus == ArticleStatus.PUBLISHED) {
        ArticleReviewMessageDTO reviewMessage = ArticleReviewMessageDTO.builder()
                .articleId(article.getId())
                .title(dto.title())
                .content(dto.content())
                .authorId(userId)
                .build();

        rabbitTemplate.convertAndSend(
                ArticleReviewMqConfig.ARTICLE_REVIEW_EXCHANGE,
                ArticleReviewMqConfig.ROUTING_KEY_ARTICLE_REVIEW,
                reviewMessage
        );

        log.info("[ArticleService] 编辑文章后提交审核，文章ID: {}", article.getId());
    }

    clearArticleCache(id);
}
```

#### 7.4 修改 `updateStatus()` 方法

```java
@Override
@Transactional(rollbackFor = Exception.class)
public void updateStatus(Long id, ArticleStatus status, Long userId) {
    Article article = getAndCheckAuthor(id, userId);

    // 【改动】发布时改为异步审核
    if (status == ArticleStatus.PUBLISHED) {
        article.setStatus(ArticleStatus.REVIEWING);
        article.setReviewReason(null);
        this.updateById(article);

        ArticleReviewMessageDTO reviewMessage = ArticleReviewMessageDTO.builder()
                .articleId(article.getId())
                .title(article.getTitle())
                .content(article.getContent())
                .authorId(userId)
                .build();

        rabbitTemplate.convertAndSend(
                ArticleReviewMqConfig.ARTICLE_REVIEW_EXCHANGE,
                ArticleReviewMqConfig.ROUTING_KEY_ARTICLE_REVIEW,
                reviewMessage
        );

        log.info("[ArticleService] 文章已改为审核中状态，已发送审核消息，文章ID: {}", article.getId());
    } else {
        article.setStatus(status);
        this.updateById(article);
    }
    clearArticleCache(id);
}
```

#### 7.5 修改 `getArticleDetail()` — 允许作者查看非公开文章

原始代码中非 `PUBLISHED` 状态一律抛 `ARTICLE_NOT_FOUND`，导致作者无法查看被退回为草稿的文章。

**核心改动**：作者本人可查看自己任何状态的文章，非公开文章不缓存：

```java
@Override
public ArticleVO getArticleDetail(Long id) {
    // 【新增】获取当前登录用户ID（未登录则为null）
    Long currentUserId = getCurrentUserIdOrNull();

    String cacheKey = ARTICLE_CACHE_PREFIX + id;
    String json = redisTemplate.opsForValue().get(cacheKey);
    if (json != null) {
        log.info("{}从缓冲中获取文章详情成功！", LOG_PREFIX);
        ArticleVO cached = JsonUtil.parseObject(json, ArticleVO.class);
        if (cached.status() != ArticleStatus.PUBLISHED) {
            // 【改动】作者本人可以查看自己任何状态的文章
            if (currentUserId == null || !currentUserId.equals(cached.authorId())) {
                redisTemplate.delete(cacheKey);
                throw new BusinessException(RC.ARTICLE_NOT_FOUND);
            }
            // 作者本人查看非公开文章不走缓存，直接查数据库获取最新状态
            redisTemplate.delete(cacheKey);
        } else {
            incrementViewCount(id);
            return cached;
        }
    }
    RLock lock = redissonClient.getLock("lock:article:" + id);
    try {
        if (lock.tryLock(5, 2, TimeUnit.SECONDS)) {
            json = redisTemplate.opsForValue().get(cacheKey);
            if (json != null) {
                ArticleVO cached = JsonUtil.parseObject(json, ArticleVO.class);
                if (cached.status() != ArticleStatus.PUBLISHED) {
                    if (currentUserId == null || !currentUserId.equals(cached.authorId())) {
                        redisTemplate.delete(cacheKey);
                        throw new BusinessException(RC.ARTICLE_NOT_FOUND);
                    }
                    redisTemplate.delete(cacheKey);
                } else {
                    incrementViewCount(id);
                    return cached;
                }
            }

            log.info("{}缓冲获取失败，从数据库中获取文章信息", LOG_PREFIX);
            Article article = this.getById(id);
            if (article == null) throw new BusinessException(RC.ARTICLE_NOT_FOUND);

            // 【改动】非已发布状态，只有作者本人可以访问
            if (article.getStatus() != ArticleStatus.PUBLISHED) {
                if (currentUserId == null || !currentUserId.equals(article.getAuthorId())) {
                    throw new BusinessException(RC.ARTICLE_NOT_FOUND);
                }
                // 作者本人查看自己的非公开文章，直接返回不缓存
                return convertToVO(article);
            }

            ArticleVO vo = convertToVO(article);
            redisTemplate.opsForValue().set(cacheKey, JsonUtil.toJSONString(vo), 1, TimeUnit.DAYS);
            incrementViewCount(id);
            return vo;
        }
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    } finally {
        if (lock.isHeldByCurrentThread()) lock.unlock();
    }
    throw new BusinessException(RC.SYSTEM_ERROR);
}
```

#### 7.6 新增辅助方法 `getCurrentUserIdOrNull()`

在内部辅助方法区域新增：

```java
/**
 * 安全获取当前登录用户ID，未登录返回null（不抛异常）
 */
private Long getCurrentUserIdOrNull() {
    try {
        org.springframework.security.core.Authentication authentication =
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null
                && authentication.getPrincipal() instanceof com.teach.teach.security.SecurityUser) {
            com.teach.teach.security.SecurityUser securityUser =
                    (com.teach.teach.security.SecurityUser) authentication.getPrincipal();
            return securityUser.getUser().getId();
        }
    } catch (Exception e) {
        log.debug("{}获取当前用户ID失败: {}", LOG_PREFIX, e.getMessage());
    }
    return null;
}
```

#### 7.7 修改 `convertToVO()` 方法

构造 `ArticleVO` 时添加 `reviewReason`：

```java
private ArticleVO convertToVO(Article article) {
    List<String> tags = articleTagService.listTagsByArticleId(article.getId());
    String authorName = getAuthorName(article.getAuthorId());
    String subjectName = getSubjectName(article.getSubjectId());

    return new ArticleVO(
            article.getId(),
            article.getTitle(),
            article.getContent(),
            article.getSummary(),
            article.getCoverUrl(),
            authorName,
            article.getAuthorId(),
            article.getSubjectId(),
            subjectName,
            article.getViewCount(),
            0L,
            tags,
            article.getStatus(),
            article.getReviewReason(),   // ← 新增
            article.getCreatedAt()
    );
}
```

---

### 步骤 8：修改 ArticleController — 适配返回消息

**文件**：`backend/teach/src/main/java/com/teach/teach/controller/ArticleController.java`

#### 8.1 `createArticle()`

```java
public R<Long> createArticle(@Valid @RequestBody ArticleCreateDTO dto) {
    Long userId = getCurrentUserId();
    log.info("{}用户 {} 创建文章，标题: {}", LOG_PREFIX, userId, dto.title());

    Long articleId = articleService.createArticle(dto, userId);

    // 【改动】根据状态返回不同提示消息
    ArticleStatus targetStatus = dto.status() != null ? dto.status() : ArticleStatus.DRAFT;
    String message = targetStatus == ArticleStatus.PUBLISHED
            ? "文章上传成功，等待审核中"
            : "文章创建成功";

    return R.success(message, articleId);
}
```

#### 8.2 `publishArticle()`

```java
public R<Void> publishArticle(@PathVariable Long id) {
    Long userId = getCurrentUserId();
    log.info("{}用户 {} 发布文章 {}", LOG_PREFIX, userId, id);
    articleService.updateStatus(id, ArticleStatus.PUBLISHED, userId);
    return R.success("文章上传成功，等待审核中", null);  // ← 改动
}
```

#### 8.3 `updateArticleStatus()`

```java
public R<Void> updateArticleStatus(@PathVariable Long id, @RequestParam ArticleStatus status) {
    Long userId = getCurrentUserId();
    log.info("{}用户 {} 更新文章 {} 状态为 {}", LOG_PREFIX, userId, id, status);
    articleService.updateStatus(id, status, userId);

    // 【改动】
    String message = status == ArticleStatus.PUBLISHED
            ? "文章上传成功，等待审核中"
            : "状态更新成功";
    return R.success(message, null);
}
```

---

### 步骤 9：修改 ArticleVO — 新增审核原因字段

**文件**：`backend/teach/src/main/java/com/teach/teach/dto/VO/ArticleVO.java`

在 `status` 和 `createdAt` 之间新增 `reviewReason`：

```java
public record ArticleVO(
        Long id,
        String title,
        String content,
        String summary,
        String coverUrl,
        String authorName,
        Long authorId,
        Long subjectId,
        String subjectName,
        Long viewCount,
        Long likeCount,
        List<String> tags,
        ArticleStatus status,
        String reviewReason,    // ← 新增
        LocalDateTime createdAt
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
```

---

## 五、缓存清理覆盖确认

消费者通过 `articleService.clearArticleCache(articleId)` 统一清理，覆盖全部 5 种缓存：

| 缓存键模式 | 用途 | 是否覆盖 |
|-----------|------|:--------:|
| `article:detail:{id}` | 文章详情缓存 | ✅ |
| `article:page:*` | 文章列表分页缓存 | ✅ |
| `article:hot:list` | 热门文章排行榜 | ✅ |
| `article:recommend:{id}:*` | 相关推荐缓存 | ✅ |
| `article:hot:tags:*` | 热门标签缓存 | ✅ |

---

## 六、安全性保障

所有可能触发"发布"的入口均已加入异步审核，无法绕过：

| 发布入口 | 方法 | 是否拦截 |
|---------|------|:--------:|
| 新建文章时选择"发布" | `createArticle()` | ✅ |
| 编辑文章时选择"发布" | `updateArticle()` | ✅ |
| 文章列表点击"发布"按钮 | `updateStatus()` / `publishArticle()` | ✅ |

---

## 七、测试验证

### 7.1 功能测试

1. **创建文章并发布**：
   - 点击发布后应立即返回，提示"文章上传成功，等待审核中"
   - 文章列表中显示为"审核中"状态
   - 等待几秒后刷新，变为"已发布"或"草稿"
   - 站内信中收到审核结果通知

2. **编辑草稿并发布**：
   - 编辑被退回的草稿文章，修改内容后点击发布
   - 文章状态变为"审核中"，立即返回
   - 审核完成后状态变更 + 站内信通知

3. **审核不通过**：
   - 发布包含违规内容的文章
   - 文章被退回为草稿，`reviewReason` 记录原因
   - 站内信中包含不通过原因
   - 作者可在文章列表 hover 看到不通过原因（红色标签 + tooltip）
   - 作者可以正常打开文章详情页进行编辑

4. **AI 服务异常**：
   - 模拟 AI 服务不可用
   - 文章被退回为草稿
   - 站内信通知用户稍后重试

### 7.2 MQ 验证

RabbitMQ 管理页面应能看到：
- 交换机：`article.review.exchange`（topic 类型）
- 队列：`article.review.queue`
- 消息正常消费，无堆积

---

## 八、注意事项

1. **MQ 消息序列化**：项目已配置 `Jackson2JsonMessageConverter`（见 `RabbitMqConfig.java`），`ArticleReviewMessageDTO` 使用 `@Data` + `@NoArgsConstructor`，可正常序列化/反序列化。同时实现了 `Serializable` 接口做兼容。

2. **幂等性**：消费者在处理前检查文章状态必须为 `REVIEWING`，避免重复消费导致的状态错误。

3. **事务与 MQ 发送**：`createArticle()` 等方法中，数据库保存和 MQ 发送不在同一事务中。若 MQ 发送失败，文章会停留在 `REVIEWING` 状态。可选方案：
   - 用 try-catch 包裹 MQ 发送，失败时回退文章状态为 DRAFT
   - 使用 `@TransactionalEventListener` 确保数据库提交后再发 MQ

4. **公开查询安全**：文章分页查询 `listArticlePage()` 的公开缓存仅对 `status == PUBLISHED` 的查询生效，`REVIEWING` 状态的文章不会出现在公开列表中。
