package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.common.RC;
import com.teach.teach.config.ArticleReviewMqConfig;
import com.teach.teach.dto.AiReviewResult;
import com.teach.teach.dto.ArticleDTO.ArticleCreateDTO;
import com.teach.teach.dto.ArticleDTO.ArticleQueryDTO;
import com.teach.teach.dto.ArticleDTO.ArticleUpdateDTO;
import com.teach.teach.dto.ArticleReviewMessageDTO;
import com.teach.teach.dto.UserDTO.UserInfoDTO;
import com.teach.teach.dto.VO.ArticleStatsVO;
import com.teach.teach.dto.VO.ArticleVO;
import com.teach.teach.dto.VO.TagVO;
import com.teach.teach.entity.Article;
import com.teach.teach.entity.Subject;
import com.teach.teach.enums.ArticleStatus;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.mapper.ArticleMapper;
import com.teach.teach.service.*;
import com.teach.teach.utils.JsonUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 文章知识服务实现类
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ArticleServiceImpl extends ServiceImpl<ArticleMapper, Article> implements ArticleService {

    private final ArticleTagService articleTagService;
    private final SubjectService subjectService;
    private final UserService userService;
    private final AiContentReviewService aiContentReviewService;
    private final StringRedisTemplate redisTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final RedissonClient redissonClient;

    private static final String ARTICLE_CACHE_PREFIX = "article:detail:";
    private static final String ARTICLE_VIEW_COUNT_PREFIX = "article:view_count:";
    private static final String HOT_ARTICLES_KEY = "article:hot:list";
    private static final String ARTICLE_PAGE_CACHE_PREFIX = "article:page:";
    private static final String ARTICLE_RECOMMEND_CACHE_PREFIX = "article:recommend:";
    private static final String HOT_TAGS_CACHE_KEY = "article:hot:tags";

    private static final String LOG_PREFIX = "【articleService: 】";

    @Override
    public List<Article> searchArticles(String keyword) {
        // 利用 MySQL 的 FULLTEXT INDEX (MATCH...AGAINST)
        // 注意：由于 MyBatis-Plus LambdaQueryWrapper 不直接支持 MATCH AGAINST，使用 apply 注入原生 SQL
        return this.list(new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, ArticleStatus.PUBLISHED)
                .apply("MATCH(title, content) AGAINST({0} IN NATURAL LANGUAGE MODE)", keyword)
                .orderByDesc(Article::getCreatedAt));
    }

    /**
     * 创建文章
     *
     * @param dto
     * @param authorId
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createArticle(ArticleCreateDTO dto, Long authorId) {
        if (dto==null||authorId ==null||authorId<=0){
            throw new BusinessException(RC.PARAM_ERROR.getCode(),"创建文章时参数为空");
        }

        ArticleStatus targetStatus = dto.status() != null ? dto.status() : ArticleStatus.DRAFT;

// 如果用户选择发布，则先保存为"审核中"状态，异步进行AI审核
        ArticleStatus saveStatus = targetStatus;
        if (targetStatus == ArticleStatus.PUBLISHED) {
            saveStatus = ArticleStatus.REVIEWING;  // 改为审核中状态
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

        // 如果目标是发布，发送 MQ 消息触发异步 AI 审核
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
        if(dto.tags()!=null&&!dto.tags().isEmpty()){
            articleTagService.bindTags(article.getId(), dto.tags());
        }
        // 新增文章需刷新列表缓存
        clearAllArticleCache();
        return article.getId();
    }

    /**
     * 更新文章
     * @param id
     * @param dto
     * @param userId
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateArticle(Long id, ArticleUpdateDTO dto, Long userId) {
        Article article = getAndCheckAuthor(id, userId);

        article.setTitle(dto.title());
        article.setContent(dto.content());
        article.setSummary(dto.summary());
        article.setCoverUrl(dto.coverUrl());
        article.setSubjectId(dto.subjectId());

        // 判断目标状态：如果要发布，走异步审核流程
        ArticleStatus targetStatus = dto.status() != null ? dto.status() : article.getStatus();
        if (targetStatus == ArticleStatus.PUBLISHED) {
            article.setStatus(ArticleStatus.REVIEWING);
            article.setReviewReason(null);
        } else {
            article.setStatus(targetStatus);
        }

        this.updateById(article);

        // 更新标签（先删后增）
        articleTagService.removeByArticleId(id);
        if (dto.tags() != null) {
            articleTagService.bindTags(id, dto.tags());
        }

        // 如果目标是发布，发送 MQ 消息触发异步 AI 审核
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

    /***
     * 删除文章
     * @param id
     * @param userId
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteArticle(Long id, Long userId) {
        getAndCheckAuthor(id,userId);
        this.removeById(id);
        articleTagService.removeByArticleId(id);
        clearArticleCache(id);
    }

    /**
     * 批量删除文章
     *
     * @param ids
     * @param userId
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchDeleteArticles(List<Long> ids, Long userId) {
        for (Long id : ids) {
            deleteArticle(id, userId);
        }
    }

    /**
     * 获取文章详情
     *
     * @param id
     * @return
     */
    @Override
    public ArticleVO getArticleDetail(Long id) {
        // 获取当前登录用户ID（未登录则为null）
        Long currentUserId = getCurrentUserIdOrNull();

        String cacheKey = ARTICLE_CACHE_PREFIX + id;
        String json = redisTemplate.opsForValue().get(cacheKey);
        if(json!=null){
            log.info("{}从缓冲中获取文章详情成功！", LOG_PREFIX);
            ArticleVO cached = JsonUtil.parseObject(json, ArticleVO.class);
            // 缓存中的文章也需要检查状态（可能状态更新后缓存未及时清除）
            if (cached.status() != ArticleStatus.PUBLISHED) {
                // 作者本人可以查看自己任何状态的文章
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
        RLock lock = redissonClient.getLock("lock:article:"+ id);
        try{
            if(lock.tryLock(5,2, TimeUnit.SECONDS)){
                json = redisTemplate.opsForValue().get(cacheKey);
                if(json!=null){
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

                // 检查文章状态：非已发布状态，只有作者本人可以访问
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
        }finally {
            if (lock.isHeldByCurrentThread()) lock.unlock();
        }
        throw new BusinessException(RC.SYSTEM_ERROR);
    }

    /**
     * 安全获取当前登录用户ID，未登录返回null（不抛异常）
     */
    private Long getCurrentUserIdOrNull() {
        try {
            org.springframework.security.core.Authentication authentication =
                    org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof com.teach.teach.security.SecurityUser) {
                com.teach.teach.security.SecurityUser securityUser =
                        (com.teach.teach.security.SecurityUser) authentication.getPrincipal();
                return securityUser.getUser().getId();
            }
        } catch (Exception e) {
            log.debug("{}获取当前用户ID失败: {}", LOG_PREFIX, e.getMessage());
        }
        return null;
    }

    /**
     * 分页查询文章（公开查询走Redis缓存）
     *
     * @param page
     * @param query
     * @return
     */
    @Override
    public IPage<ArticleVO> listArticlePage(Page<Article> page, ArticleQueryDTO query) {
        // 仅对前台公开查询使用缓存：无authorId、无时间范围筛选、状态为PUBLISHED
        boolean cacheable = query.getAuthorId() == null
                && query.getStartTime() == null
                && query.getEndTime() == null
                && query.getStatus() == ArticleStatus.PUBLISHED;

        if (cacheable) {
            String cacheKey = ARTICLE_PAGE_CACHE_PREFIX
                    + page.getCurrent() + ":" + page.getSize()
                    + ":s:" + (query.getSubjectId() != null ? query.getSubjectId() : "all")
                    + ":k:" + (query.getKeyword() != null ? query.getKeyword().hashCode() : "none");
            try {
                String json = redisTemplate.opsForValue().get(cacheKey);
                if (json != null) {
                    log.info("{}从缓存获取文章分页成功, key={}", LOG_PREFIX, cacheKey);
                    return JsonUtil.parseParametricObject(json,
                            com.baomidou.mybatisplus.extension.plugins.pagination.Page.class, ArticleVO.class);
                }
            } catch (Exception e) {
                log.warn("{}读取文章分页缓存失败: {}", LOG_PREFIX, e.getMessage());
            }

            IPage<ArticleVO> result = doListArticlePage(page, query);

            try {
                long ttl = 300 + new Random().nextInt(60);
                redisTemplate.opsForValue().set(cacheKey, JsonUtil.toJSONString(result), ttl, TimeUnit.SECONDS);
            } catch (Exception e) {
                log.warn("{}写入文章分页缓存失败: {}", LOG_PREFIX, e.getMessage());
            }
            return result;
        }

        return doListArticlePage(page, query);
    }

    private IPage<ArticleVO> doListArticlePage(Page<Article> page, ArticleQueryDTO query) {
        LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<Article>()
                .eq(query.getSubjectId() != null, Article::getSubjectId, query.getSubjectId())
                .eq(query.getStatus() != null, Article::getStatus, query.getStatus())
                .eq(query.getAuthorId() != null, Article::getAuthorId, query.getAuthorId())
                .between(query.getStartTime() != null && query.getEndTime() != null,
                        Article::getCreatedAt, query.getStartTime(), query.getEndTime())
                .orderByDesc(Article::getCreatedAt);

        if (query.getKeyword() != null) {
            wrapper.and(w -> w.like(Article::getTitle, query.getKeyword())
                    .or().like(Article::getContent, query.getKeyword()));
        }

        IPage<Article> articlePage = this.page(page, wrapper);
        return articlePage.convert(this::convertToVO);
    }

    /**
     * 查询文章
     *
     * @param keyword
     * @param page
     * @return
     */
    @Override
    public List<ArticleVO> searchArticles(String keyword, Page<Article> page) {
        return null;
    }

    /***
     * 热门排行
     * @param limit
     * @return
     */
    @Override
    public List<ArticleVO> getHotArticles(int limit) {
        Set<String> hotIds = redisTemplate.opsForZSet().reverseRange(HOT_ARTICLES_KEY, 0, limit - 1);
        if (hotIds == null || hotIds.isEmpty()) {
            log.info("{}缓存查询热门排行失败，数据库查询：",LOG_PREFIX);
            // 降级查询数据库
            return this.list(new LambdaQueryWrapper<Article>()
                            .eq(Article::getStatus, ArticleStatus.PUBLISHED)
                            .orderByDesc(Article::getViewCount).last("LIMIT " + limit))
                    .stream().map(this::convertToVO).toList();
        }
        return hotIds.stream()
                .map(id -> {
                    try {
                        return getArticleDetail(Long.parseLong(id));
                    } catch (BusinessException e) {
                        return null; // 文章已下架或不存在，跳过
                    }
                })
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * 智能推荐（带Redis缓存）
     *
     * @param articleId
     * @param limit
     * @return
     */
    @Override
    public List<ArticleVO> getRecommendedArticles(Long articleId, int limit) {
        String cacheKey = ARTICLE_RECOMMEND_CACHE_PREFIX + articleId + ":" + limit;
        try {
            String json = redisTemplate.opsForValue().get(cacheKey);
            if (json != null) {
                log.info("{}从缓存获取推荐文章成功", LOG_PREFIX);
                return JsonUtil.parseList(json, ArticleVO.class);
            }
        } catch (Exception e) {
            log.warn("{}读取推荐文章缓存失败: {}", LOG_PREFIX, e.getMessage());
        }

        Article current = this.getById(articleId);
        if (current == null) {
            return List.of();
        }
        List<ArticleVO> result = this.list(new LambdaQueryWrapper<Article>()
                        .eq(Article::getSubjectId, current.getSubjectId())
                        .ne(Article::getId, articleId)
                        .eq(Article::getStatus, ArticleStatus.PUBLISHED)
                        .last("LIMIT " + limit))
                .stream().map(this::convertToVO).toList();

        try {
            long ttl = 1800 + new Random().nextInt(300);
            redisTemplate.opsForValue().set(cacheKey, JsonUtil.toJSONString(result), ttl, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("{}写入推荐文章缓存失败: {}", LOG_PREFIX, e.getMessage());
        }
        return result;
    }

    /**
     * 更新文章状态
     *
     * @param id
     * @param status
     * @param userId
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, ArticleStatus status, Long userId) {
        Article article = getAndCheckAuthor(id, userId);

        if (status == ArticleStatus.PUBLISHED) {
            // 改为"审核中"状态，异步进行AI审核
            article.setStatus(ArticleStatus.REVIEWING);
            article.setReviewReason(null);  // 清除之前的审核原因
            this.updateById(article);

            // 发送 MQ 消息触发异步 AI 审核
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

    /**
     * 增加文章浏览数
     *
     * @param id
     */
    @Override
    public void incrementViewCount(Long id) {
        String key = ARTICLE_VIEW_COUNT_PREFIX + id;
        redisTemplate.opsForValue().increment(key);
        // 更新热点排行榜分值
        redisTemplate.opsForZSet().incrementScore(HOT_ARTICLES_KEY, id.toString(), 1);
    }

    /**
     * 获取文章简介
     *
     * @return
     */
    @Override
    public List<ArticleStatsVO> getSubjectArticleStats() {
        return null;
    }

    /**
     * 获取用户文章数
     *
     * @param authorId
     * @return
     */
    @Override
    public Long getAuthorArticleCount(Long authorId) {
        return this.count(new LambdaQueryWrapper<Article>().eq(Article::getAuthorId, authorId));
    }

    /**
     * 清理文章缓存
     *
     * @param id
     */
    @Override
    public void clearArticleCache(Long id) {
        redisTemplate.delete(ARTICLE_CACHE_PREFIX + id);
        redisTemplate.delete(HOT_ARTICLES_KEY);
        // 清除该文章的推荐缓存
        Set<String> recommendKeys = redisTemplate.keys(ARTICLE_RECOMMEND_CACHE_PREFIX + id + ":*");
        if (recommendKeys != null) redisTemplate.delete(recommendKeys);
        // 清除分页缓存
        Set<String> pageKeys = redisTemplate.keys(ARTICLE_PAGE_CACHE_PREFIX + "*");
        if (pageKeys != null) redisTemplate.delete(pageKeys);
        // 清除热门标签缓存
        Set<String> hotTagKeys = redisTemplate.keys(HOT_TAGS_CACHE_KEY + ":*");
        if (hotTagKeys != null) redisTemplate.delete(hotTagKeys);
    }

    /**
     * 清除所有文章缓存
     */
    @Override
    public void clearAllArticleCache() {
        Set<String> keys = redisTemplate.keys(ARTICLE_CACHE_PREFIX + "*");
        if (keys != null) redisTemplate.delete(keys);
        redisTemplate.delete(HOT_ARTICLES_KEY);
        Set<String> pageKeys = redisTemplate.keys(ARTICLE_PAGE_CACHE_PREFIX + "*");
        if (pageKeys != null) redisTemplate.delete(pageKeys);
        Set<String> recommendKeys = redisTemplate.keys(ARTICLE_RECOMMEND_CACHE_PREFIX + "*");
        if (recommendKeys != null) redisTemplate.delete(recommendKeys);
        Set<String> hotTagKeys = redisTemplate.keys(HOT_TAGS_CACHE_KEY + ":*");
        if (hotTagKeys != null) redisTemplate.delete(hotTagKeys);
    }

    /**
     * 讲缓存同步至数据库
     */
    @Override
    @Scheduled(cron = "0 0/10 * * * ?")
    public void syncViewCountToDb() {
        Set<String> keys = redisTemplate.keys(ARTICLE_VIEW_COUNT_PREFIX + "*");
        if (keys == null) {
            log.info("{}浏览数同步失败，缓存无内容",LOG_PREFIX);
            return;
        }
        for (String key : keys) {
            Long id = Long.parseLong(key.replace(ARTICLE_VIEW_COUNT_PREFIX, ""));
            Long count = Long.parseLong(redisTemplate.opsForValue().get(key));

            this.update(new UpdateWrapper<Article>()
                    .setSql("view_count = view_count + " + count)
                    .eq("id", id));

            redisTemplate.delete(key); // 同步后重置 Redis 计数
        }
    }

    /**
     * 搜索标签
     *
     * @param keyword 关键词
     * @param limit   返回数量
     * @return 标签列表
     */
    @Override
    public List<TagVO> searchTags(String keyword, Integer limit) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return List.of();
        }

        log.info("{}搜索标签，关键词: {}, 限制数量: {}", LOG_PREFIX, keyword, limit);

        // 调用ArticleTagService的搜索方法
        List<String> tagNames = articleTagService.searchTags(keyword);

        // 限制返回数量并转换为TagVO
        int actualLimit = limit != null && limit > 0 ? Math.min(limit, 100) : 10;

        return tagNames.stream()
                .limit(actualLimit)
                .map(name -> new TagVO(name, 0, 0.0))
                .toList();
    }

    /**
     * 获取热门标签（带Redis缓存）
     *
     * @param limit 返回数量
     * @return 热门标签列表
     */
    @Override
    public List<TagVO> getHotTags(Integer limit) {
        int actualLimit = limit != null && limit > 0 ? Math.min(limit, 100) : 10;
        String cacheKey = HOT_TAGS_CACHE_KEY + ":" + actualLimit;

        try {
            String json = redisTemplate.opsForValue().get(cacheKey);
            if (json != null) {
                log.info("{}从缓存获取热门标签成功", LOG_PREFIX);
                return JsonUtil.parseList(json, TagVO.class);
            }
        } catch (Exception e) {
            log.warn("{}读取热门标签缓存失败: {}", LOG_PREFIX, e.getMessage());
        }

        log.info("{}获取热门标签，限制数量: {}", LOG_PREFIX, actualLimit);
        List<TagVO> result = articleTagService.listHtoTags(actualLimit);

        try {
            long ttl = 3600 + new Random().nextInt(600);
            redisTemplate.opsForValue().set(cacheKey, JsonUtil.toJSONString(result), ttl, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("{}写入热门标签缓存失败: {}", LOG_PREFIX, e.getMessage());
        }
        return result;
    }

    /**
     * 获取文章的标签列表
     *
     * @param articleId 文章ID
     * @return 标签列表
     */
    @Override
    public List<String> getArticleTags(Long articleId) {
        if (articleId == null || articleId <= 0) {
            return List.of();
        }

        log.info("{}获取文章 {} 的标签列表", LOG_PREFIX, articleId);

        return articleTagService.listTagsByArticleId(articleId);
    }

    // --- 内部辅助方法 ---

    private Article getAndCheckAuthor(Long id, Long userId) {
        Article article = this.getById(id);
        if (article == null) throw new BusinessException(RC.ARTICLE_NOT_FOUND);
        if (!article.getAuthorId().equals(userId) && !isAdmin()) {
            throw new BusinessException(RC.ARTICLE_AUTHOR_MISMATCH);
        }
        return article;
    }

    private boolean isAdmin() {
        org.springframework.security.core.Authentication authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof com.teach.teach.security.SecurityUser) {
            return authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") ||
                            a.getAuthority().equals("ROLE_SUPER_ADMIN"));
        }
        return false;
    }

    private ArticleVO convertToVO(Article article) {
        List<String> tags = articleTagService.listTagsByArticleId(article.getId());
        
        // 获取作者姓名
        String authorName = getAuthorName(article.getAuthorId());
        
        // 获取学科名称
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
                0L, // likeCount - 待实现点赞功能后替换
                tags,
                article.getStatus(),
                article.getReviewReason(),
                article.getCreatedAt()
        );
    }
    
    private String getAuthorName(Long authorId) {
        try {
            // 从UserService获取用户信息
            UserInfoDTO user = userService.getUserInfoById(authorId);
            return user != null ? user.username() : "未知用户";
        } catch (Exception e) {
            log.warn("获取用户信息失败: userId={}, error={}", authorId, e.getMessage());
            return "未知用户";
        }
    }
    
    private String getSubjectName(Long subjectId) {
        try {
            // 从Subject表获取学科信息
            Subject subject = subjectService.getById(subjectId);
            return subject != null ? subject.getSubjectName() : "未知学科";
        } catch (Exception e) {
            log.warn("获取学科信息失败: subjectId={}, error={}", subjectId, e.getMessage());
            return "未知学科";
        }
    }
}
