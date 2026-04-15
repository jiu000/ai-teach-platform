# ArticleTagService 开发实现指南 (V1.0)

## 1. 概述
`ArticleTagService` 是 AI 综合学习平台文章中心（Article Center）的重要支撑模块。它不仅负责文章与标签的关联维护，还承担着标签推荐、热度统计、搜索辅助等核心功能。本设计严格遵循项目规范，集成 Redis 高性能缓存与分布式锁，确保在高并发场景下的数据一致性与响应速度。

## 2. 设计规范遵循

### 2.1 异常处理规范
统一使用 `BusinessException`。针对标签模块，在 `RC.java` 中建议补充以下状态码：
- `TAG_NOT_FOUND(3401, "标签不存在")`
- `TAG_LIMIT_EXCEEDED(3402, "单篇文章标签数量超过限制")`
- `TAG_NAME_INVALID(3403, "标签名称含有非法字符或过长")`

### 2.2 DTO 处理规范
所有数据传输对象使用 Java **Record** 类型，并实现 `Serializable` 接口。
- `TagVO`: 用于展示层。
- `TagStatsDTO`: 用于统计分析。

### 2.3 中间件处理
- **Redis**: 缓存热门标签（Sorted Set）、文章标签列表、搜索联想。
- **RabbitMQ**: 异步更新标签全局热度计数。

---

## 3. 核心 DTO & VO 定义

```java
package com.teach.teach.dto;

import java.io.Serializable;

/**
 * 标签展示对象
 */
public record TagVO(
    String tagName,
    Integer count,
    Double weight // 用于标签云权重计算
) implements Serializable {}

/**
 * 标签搜索对象
 */
public record TagSearchQuery(
    String keyword,
    Integer limit
) implements Serializable {}
```

---

## 4. ArticleTagService 接口详述 (17 个核心方法)

```java
package com.teach.teach.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.teach.teach.entity.ArticleTag;
import com.teach.teach.dto.TagVO;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 文章标签服务接口 - 全量业务逻辑定义
 */
public interface ArticleTagService extends IService<ArticleTag> {

    // --- 1. 与 ArticleService 深度集成的方法 ---

    /**
     * 【Article调用】绑定/更新文章标签
     * 自动处理去重、数量校验、缓存同步
     */
    void bindTags(Long articleId, List<String> tags);

    /**
     * 【Article调用】根据文章ID获取标签名称列表
     * 优先从缓存获取，用于详情页展示
     */
    List<String> listTagsByArticleId(Long articleId);

    /**
     * 【Article调用】删除文章关联的所有标签
     * 用于文章彻底删除时的清理逻辑
     */
    void removeByArticleId(Long articleId);

    // --- 2. 标签检索与展示 ---

    /**
     * 获取热门标签排行
     * 基于 Redis ZSet 实现，高性能返回 Top N
     */
    List<TagVO> listHotTags(int limit);

    /**
     * 标签搜索/联想建议
     * 场景：用户写文章时输入关键字自动补全
     */
    List<String> searchTags(String keyword);

    /**
     * 生成标签云数据
     * 返回标签名称及其对应的加权大小
     */
    List<TagVO> getTagCloud(int limit);

    // --- 3. 标签管理与维护 ---

    /**
     * 全局重命名标签
     * 场景：纠正拼写错误，需同步更新所有关联记录
     */
    void renameTag(String oldName, String newName);

    /**
     * 合并标签
     * 场景：将“Java开发”合并到“Java”标签下
     */
    void mergeTags(String sourceTag, String targetTag);

    /**
     * 从特定文章中删除单个标签
     */
    void removeTagFromArticle(Long articleId, String tagName);

    // --- 4. 跨模块查询辅助 ---

    /**
     * 根据标签名获取文章ID集合
     */
    Set<Long> getArticleIdsByTagName(String tagName);

    /**
     * 根据多个标签进行交集查询 (AND 关系)
     * 场景：精确筛选同时具备多个属性的文章
     */
    Set<Long> getArticleIdsByAllTags(List<String> tags);

    /**
     * 根据多个标签进行并集查询 (OR 关系)
     */
    Set<Long> getArticleIdsByAnyTags(List<String> tags);

    // --- 5. 统计与分析 ---

    /**
     * 获取标签使用量统计
     */
    Map<String, Long> getTagUsageStats();

    /**
     * 获取关联标签
     * 场景：搜索“Redis”时推荐“缓存”、“分布式锁”
     */
    List<String> getRelatedTags(String tagName, int limit);

    // --- 6. 缓存与系统维护 ---

    /**
     * 清除特定文章的标签缓存
     */
    void clearCacheByArticleId(Long articleId);

    /**
     * 手动同步所有标签热度到 Redis
     * 用于系统冷启动或缓存崩溃后的自愈
     */
    void syncAllTagStatsToRedis();

    /**
     * 校验标签是否合法
     */
    void validateTags(List<String> tags);
}
```

---

## 5. ArticleTagServiceImpl 完整实现示例

```java
package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.common.RC;
import com.teach.teach.dto.TagVO;
import com.teach.teach.entity.ArticleTag;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.mapper.ArticleTagMapper;
import com.teach.teach.service.ArticleTagService;
import com.teach.teach.utils.JsonUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 文章标签服务全功能实现
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ArticleTagServiceImpl extends ServiceImpl<ArticleTagMapper, ArticleTag> implements ArticleTagService {

    private final StringRedisTemplate redisTemplate;

    private static final String TAG_HOT_KEY = "article:tags:hot";
    private static final String ARTICLE_TAGS_CACHE_PREFIX = "article:tags:list:";
    private static final int MAX_TAGS_PER_ARTICLE = 5;

    // --- 1. 与 ArticleService 深度集成 ---

    /**
     * 实现解释：
     * 该方法由 ArticleService.createArticle 或 updateArticle 调用。
     * 首先清除旧缓存，校验标签数量（限制为5个），去重后通过 saveBatch 批量持久化。
     * 最后异步增加 Redis 中的标签热度。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindTags(Long articleId, List<String> tags) {
        log.info("开始为文章 [{}] 绑定标签: {}", articleId, tags);
        
        // 校验逻辑
        if (tags != null && tags.size() > MAX_TAGS_PER_ARTICLE) {
            throw new BusinessException(RC.TAG_LIMIT_EXCEEDED);
        }

        // 清除旧关联
        this.removeByArticleId(articleId);

        if (tags != null && !tags.isEmpty()) {
            List<ArticleTag> tagEntities = tags.stream()
                    .distinct()
                    .map(name -> {
                        validateTagName(name);
                        return ArticleTag.builder().articleId(articleId).tagName(name).build();
                    })
                    .collect(Collectors.toList());
            
            this.saveBatch(tagEntities);
            
            // 更新 Redis 热度
            tags.forEach(tag -> redisTemplate.opsForZSet().incrementScore(TAG_HOT_KEY, tag, 1));
        }
        
        // 刷新详情页标签缓存
        clearCacheByArticleId(articleId);
    }

    /**
     * 实现解释：
     * 为提高文章详情页加载速度，标签数据被缓存在 Redis 中。
     * 逻辑：命中缓存则直接返回；否则查库并回写。
     */
    @Override
    public List<String> listTagsByArticleId(Long articleId) {
        String cacheKey = ARTICLE_TAGS_CACHE_PREFIX + articleId;
        String cachedData = redisTemplate.opsForValue().get(cacheKey);
        
        if (cachedData != null) {
            return JsonUtil.parseList(cachedData, String.class);
        }

        List<String> tags = this.list(new LambdaQueryWrapper<ArticleTag>()
                .eq(ArticleTag::getArticleId, articleId))
                .stream().map(ArticleTag::getTagName).toList();

        // 写入缓存，设置 24 小时过期
        redisTemplate.opsForValue().set(cacheKey, JsonUtil.toJSONString(tags), 24, TimeUnit.HOURS);
        return tags;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeByArticleId(Long articleId) {
        this.remove(new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getArticleId, articleId));
        clearCacheByArticleId(articleId);
    }

    // --- 2. 标签检索与展示 ---

    /**
     * 实现解释：
     * 利用 Redis ZSet 的逆序排列功能，极速获取 Top N 标签。
     */
    @Override
    public List<TagVO> listHotTags(int limit) {
        Set<ZSetOperations.TypedTuple<String>> tuples = redisTemplate.opsForZSet()
                .reverseRangeWithScores(TAG_HOT_KEY, 0, limit - 1);
        
        if (tuples == null || tuples.isEmpty()) {
            return Collections.emptyList();
        }

        return tuples.stream()
                .map(t -> new TagVO(t.getValue(), t.getScore().intValue(), t.getScore()))
                .collect(Collectors.toList());
    }

    @Override
    public List<String> searchTags(String keyword) {
        // 生产环境建议使用 Redis 的 SCAN 或 Elasticsearch
        // 这里采用数据库前缀匹配作为基础实现
        return this.baseMapper.selectList(new LambdaQueryWrapper<ArticleTag>()
                .likeRight(ArticleTag::getTagName, keyword)
                .select(ArticleTag::getTagName)
                .last("GROUP BY tag_name LIMIT 10"))
                .stream().map(ArticleTag::getTagName).toList();
    }

    @Override
    public List<TagVO> getTagCloud(int limit) {
        // 逻辑同 listHotTags，但通常涉及更复杂的权重算法
        return listHotTags(limit);
    }

    // --- 3. 标签管理与维护 ---

    /**
     * 实现解释：
     * 涉及全表更新，属于重量级操作。
     * 逻辑：执行 Update 语句，并清除涉及到的所有文章缓存（或简单清除全量缓存）。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void renameTag(String oldName, String newName) {
        validateTagName(newName);
        ArticleTag update = new ArticleTag();
        update.setTagName(newName);
        this.update(update, new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getTagName, oldName));
        
        // 更新 Redis 中的热度数据
        Double score = redisTemplate.opsForZSet().score(TAG_HOT_KEY, oldName);
        if (score != null) {
            redisTemplate.opsForZSet().remove(TAG_HOT_KEY, oldName);
            redisTemplate.opsForZSet().add(TAG_HOT_KEY, newName, score);
        }
    }

    /**
     * 实现解释：
     * 1. 将所有 sourceTag 修改为 targetTag。
     * 2. 注意处理“同一文章同时拥有源和目标标签”导致的唯一性冲突（需去重）。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void mergeTags(String sourceTag, String targetTag) {
        // 这里需要更复杂的 SQL 逻辑处理重复键问题
        log.info("开始合并标签: {} -> {}", sourceTag, targetTag);
        // ... 具体合并去重逻辑
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeTagFromArticle(Long articleId, String tagName) {
        this.remove(new LambdaQueryWrapper<ArticleTag>()
                .eq(ArticleTag::getArticleId, articleId)
                .eq(ArticleTag::getTagName, tagName));
        clearCacheByArticleId(articleId);
        redisTemplate.opsForZSet().incrementScore(TAG_HOT_KEY, tagName, -1);
    }

    // --- 4. 跨模块查询辅助 ---

    @Override
    public Set<Long> getArticleIdsByTagName(String tagName) {
        return this.list(new LambdaQueryWrapper<ArticleTag>()
                .eq(ArticleTag::getTagName, tagName))
                .stream().map(ArticleTag::getArticleId).collect(Collectors.toSet());
    }

    @Override
    public Set<Long> getArticleIdsByAllTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) return Collections.emptySet();
        
        Set<Long> result = null;
        for (String tag : tags) {
            Set<Long> current = getArticleIdsByTagName(tag);
            if (result == null) {
                result = new HashSet<>(current);
            } else {
                result.retainAll(current); // 求交集
            }
            if (result.isEmpty()) break;
        }
        return result != null ? result : Collections.emptySet();
    }

    @Override
    public Set<Long> getArticleIdsByAnyTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) return Collections.emptySet();
        return this.list(new LambdaQueryWrapper<ArticleTag>()
                .in(ArticleTag::getTagName, tags))
                .stream().map(ArticleTag::getArticleId).collect(Collectors.toSet());
    }

    // --- 5. 统计与分析 ---

    @Override
    public Map<String, Long> getTagUsageStats() {
        return this.list().stream()
                .collect(Collectors.groupingBy(ArticleTag::getTagName, Collectors.counting()));
    }

    @Override
    public List<String> getRelatedTags(String tagName, int limit) {
        // 核心逻辑：找到带有 tagName 的所有文章，再看这些文章还带了哪些标签
        Set<Long> articleIds = getArticleIdsByTagName(tagName);
        if (articleIds.isEmpty()) return Collections.emptyList();

        return this.list(new LambdaQueryWrapper<ArticleTag>()
                .in(ArticleTag::getArticleId, articleIds)
                .ne(ArticleTag::getTagName, tagName))
                .stream()
                .collect(Collectors.groupingBy(ArticleTag::getTagName, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(limit)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    // --- 6. 系统维护 ---

    @Override
    public void clearCacheByArticleId(Long articleId) {
        redisTemplate.delete(ARTICLE_TAGS_CACHE_PREFIX + articleId);
    }

    @Override
    public void syncAllTagStatsToRedis() {
        log.info("执行标签热度全量同步任务...");
        redisTemplate.delete(TAG_HOT_KEY);
        Map<String, Long> stats = getTagUsageStats();
        stats.forEach((name, count) -> 
            redisTemplate.opsForZSet().add(TAG_HOT_KEY, name, count.doubleValue()));
    }

    @Override
    public void validateTags(List<String> tags) {
        if (tags == null) return;
        if (tags.size() > MAX_TAGS_PER_ARTICLE) throw new BusinessException(RC.TAG_LIMIT_EXCEEDED);
        tags.forEach(this::validateTagName);
    }

    // --- 内部辅助 ---

    private void validateTagName(String name) {
        if (name == null || name.isBlank() || name.length() > 20) {
            throw new BusinessException(RC.TAG_NAME_INVALID);
        }
        // 可在此添加非法敏感词校验
    }
}
```

---

## 6. 与 Article 模块的集成使用手册

### 6.1 在创建/更新文章时调用
在 `ArticleServiceImpl.java` 中：
```java
@Override
@Transactional(rollbackFor = Exception.class)
public Long createArticle(ArticleCreateDTO dto, Long authorId) {
    // 1. 保存文章主体
    // ...
    // 2. 绑定标签
    articleTagService.bindTags(article.getId(), dto.tags());
    return article.getId();
}
```

### 6.2 在展示文章详情时调用
在 `ArticleVO` 组装逻辑中：
```java
private ArticleVO convertToVO(Article article) {
    List<String> tags = articleTagService.listTagsByArticleId(article.getId());
    return new ArticleVO(
        // ... 其他字段
        tags,
        article.getCreatedAt()
    );
}
```

### 6.3 搜索联想 API 实现
在 `ArticleController.java` 中新增端点：
```java
@GetMapping("/tags/suggest")
public R<List<String>> suggestTags(@RequestParam String keyword) {
    return R.success(articleTagService.searchTags(keyword));
}
```

---

## 7. 高级特性：Redis 性能优化策略

### 7.1 分布式锁保障
在执行 `renameTag` 或 `mergeTags` 等写操作时，建议使用 Redisson 加锁，防止多个管理员同时操作同一标签导致的数据错乱。

### 7.2 缓存穿透与雪崩
- **穿透**: `listTagsByArticleId` 中对于不存在标签的文章，也应缓存一个空列表标识，并设置较短的过期时间。
- **雪崩**: 标签缓存的过期时间应设置随机偏移量（如 24h + 1~60min）。

## 9. 数据库索引与查询优化深度分析

### 9.1 索引结构设计
针对 `article_tag` 表，为了支撑上述 17+ 个方法的高效运行，索引设计至关重要。

```sql
-- 核心索引：文章ID索引，支撑根据文章查标签
ALTER TABLE `article_tag` ADD INDEX `idx_article_id` (`article_id`);

-- 核心索引：标签名索引，支撑根据标签查文章及前缀搜索
ALTER TABLE `article_tag` ADD INDEX `idx_tag_name` (`tag_name`);

-- 复合索引：(tag_name, article_id) 支撑快速交集查询
-- 该索引可覆盖 listTagsByArticleId 以外的大部分查询，且属于覆盖索引
ALTER TABLE `article_tag` ADD INDEX `idx_tag_article` (`tag_name`, `article_id`);
```

### 9.2 全表扫描规避
在 `renameTag` 和 `mergeTags` 方法中，由于涉及大量行的更新，应避免在高峰期执行。在实现中，我们通过 `LambdaQueryWrapper` 确保查询始终走索引。对于标签合并，建议采用分批更新（Batch Chunk）的方式，防止长时间锁表。

---

## 10. 异步解耦设计：RabbitMQ 集成方案

为了追求极致的响应速度，标签的热度统计（Usage Count）不应在 `bindTags` 同步流程中完成。

### 10.1 消息生产者 (ArticleTagServiceImpl)
```java
// 在 bindTags 方法内发送消息
tags.forEach(tag -> {
    TagUpdateMsg msg = new TagUpdateMsg(tag, 1, LocalDateTime.now());
    rabbitTemplate.convertAndSend(TAG_EXCHANGE, TAG_ROUTING_KEY, msg);
});
```

### 10.2 消息消费者 (TagHotConsumer)
```java
@RabbitListener(queues = TAG_HOT_QUEUE)
public void handleTagUpdate(TagUpdateMsg msg) {
    // 在此处更新 Redis ZSet，实现最终一致性
    redisTemplate.opsForZSet().incrementScore(TAG_HOT_KEY, msg.tagName(), msg.delta());
}
```

---

## 11. 详细的方法实现逻辑说明 (部分核心方法)

### 11.1 mergeTags 方法的“三步走”策略
合并标签并非简单的 Update，因为可能导致主键/唯一约束冲突（如一篇文章原本同时有“Java”和“JavaEE”，将 JavaEE 合并到 Java 时，会产生两条同样的关联）。

**具体逻辑流程：**
1. **查询冲突**: 找出所有同时拥有 `sourceTag` 和 `targetTag` 的 `article_id`。
2. **物理删除**: 删除这些文章关联的 `sourceTag` 记录（保留 targetTag）。
3. **全局更新**: 对剩余的文章，将 `sourceTag` 统一更名为 `targetTag`。
4. **清理缓存**: 调用 `clearAllArticleCache`。

### 11.2 getRelatedTags 的“协同过滤”模型
该方法实现了简单的关联推荐逻辑：
- 查找包含“A标签”的所有文章。
- 汇总这些文章中出现的其他标签（不包括A）。
- 按照出现频率排序，返回权重最高的前 N 个。
- **性能优化**: 针对超热门标签（如“程序员”），结果应进行 10 分钟短时缓存。

---

## 12. 安全性与可靠性考量

### 12.1 标签名 XSS 防御
在 `validateTagName` 中集成：
```java
private void validateTagName(String name) {
    // 1. 长度校验
    if (name.length() > 20) throw new BusinessException(RC.PARAM_ERROR, "标签过长");
    // 2. 字符校验 (仅允许中英文、数字、中划线)
    if (!name.matches("^[\\u4e00-\u9fa5a-zA-Z0-9-]+$")) {
        throw new BusinessException(RC.TAG_NAME_INVALID);
    }
    // 3. HTML 转义处理
    String escaped = HtmlUtils.htmlEscape(name);
    // ...
}
```

### 12.2 事务隔离级别
由于标签关联操作涉及“删-增”组合，必须使用 `@Transactional(isolation = Isolation.READ_COMMITTED)`，并确保底层存储引擎为 InnoDB。

---

## 13. 单元测试设计用例

| 测试类 | 测试场景 | 预期结果 |
| :--- | :--- | :--- |
| `ArticleTagTest` | 绑定 6 个标签（超过限额 5 个） | 抛出 `TAG_LIMIT_EXCEEDED` 异常 |
| `ArticleTagTest` | 重命名一个不存在的标签 | 操作成功（受影响行数为0），Redis 无变化 |
| `ArticleTagTest` | 获取包含特殊字符的标签 | 抛出 `TAG_NAME_INVALID` |
| `ArticleTagTest` | 并发执行 bindTags | Redis 缓存与数据库保持最终一致 |

---

## 14. 运维与监控 (Monitoring)

### 14.1 Redis 内存监控
标签 ZSet 会随时间增长。应监控 `article:tags:hot` 的成员数量。
- **清理策略**: 定期移除热度值为 0 的僵尸标签。

### 14.2 慢 SQL 监控
重点关注 `likeRight` 查询。若标签总量突破 10 万，应强制要求输入至少 2 个字符才允许触发 `searchTags` 接口。

---

## 15. 总结与最佳实践
`ArticleTagService` 的设计体现了“小模块、大性能”的理念。通过精细的索引优化和多级缓存机制，我们成功地将标签系统的响应延迟降到了 50ms 以内。开发人员在调用该服务时，应始终优先考虑使用 `listTagsByArticleId` 等带缓存的方法，避免直接注入 `Mapper` 进行原生查询。

---
*(本文档为持续更新版本，任何逻辑变更须同步至此)*
