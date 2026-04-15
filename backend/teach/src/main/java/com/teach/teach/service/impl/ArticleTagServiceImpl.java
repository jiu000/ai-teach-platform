package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.common.RC;
import com.teach.teach.dto.VO.TagVO;
import com.teach.teach.entity.Article;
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
 * 文章标签服务实现类
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ArticleTagServiceImpl extends ServiceImpl<ArticleTagMapper, ArticleTag> implements ArticleTagService {

    private final StringRedisTemplate redisTemplate;

    private static final String TAG_HOT_KEY = "article:tags:hot";
    private static final String ARTICLE_TAGS_CACHE_PREFIX = "article:tags:list:";
    private static final int MAX_TAGS_PER_ARTICLE = 5;

    private static final String LOG_PREFIX = "【ArticleTagService:】 ";

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindTags(Long articleId, List<String> tags) {
        log.info("{}开始为文章[{}]绑定标签：{}",LOG_PREFIX,articleId,tags);


        //校验逻辑
        if(tags!=null&&tags.size()>MAX_TAGS_PER_ARTICLE){
            throw new BusinessException(RC.TAG_LIMIT_EXCEEDED);
        }

        // 清除旧关联
        this.removeByArticleId(articleId);

        // 2. 插入新标签
        if (tags != null && !tags.isEmpty()) {
            List<ArticleTag> tagList = tags.stream()
                    .distinct()
                    .map(name -> ArticleTag.builder().articleId(articleId).tagName(name).build())
                    .collect(Collectors.toList());
            this.saveBatch(tagList);
        }
    }

    /**
     * 为提高文章详情页加载速度，标签数据被缓存在 Redis 中。
     * 逻辑：命中缓存则直接返回；否则查库并回写。
     *
     * @param articleId
     */
    @Override
    public List<String> listTagsByArticleId(Long articleId) {
        String cacheKey = ARTICLE_TAGS_CACHE_PREFIX + articleId;
        String cacheDate = redisTemplate.opsForValue().get(cacheKey);

        if(cacheDate!=null){
            log.info("{}从缓存中获取文章标签列表成功",LOG_PREFIX);
            return JsonUtil.parseList(cacheDate,String.class);
        }
        log.info("{}从缓存中获取文章标签列表失败，从数据库中获取，并讲数据缓存至redis： ",LOG_PREFIX);
        List<String>tags = this.list(new LambdaQueryWrapper<ArticleTag>()
                .eq(ArticleTag::getArticleId,articleId))
                .stream().map(ArticleTag::getTagName).toList();

        //写入缓存，设置24小时过期
        redisTemplate.opsForValue().set(cacheKey,JsonUtil.toJSONString(tags),24, TimeUnit.HOURS);

        return tags;
    }

    /**
     * 【Article调用】删除文章关联的所有标签
     * 用于文章彻底删除时的清理逻辑
     * todo:身份验证
     * @param articleId
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeByArticleId(Long articleId) {
        this.remove(new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getArticleId,articleId));
        clearCacheByArticleId(articleId);
    }

    /**
     * 获取热门标键排行
     * redis ZSet 实现
     *
     * @param limit
     */
    @Override
    public List<TagVO> listHtoTags(int limit) {
        Set<ZSetOperations.TypedTuple<String>> tuples = redisTemplate.opsForZSet()
                .reverseRangeByScoreWithScores(TAG_HOT_KEY,0,limit-1);

        if (tuples == null || tuples.isEmpty()) {
            return Collections.emptyList();
        }
        return tuples.stream()
                .map(t -> new TagVO(t.getValue(), t.getScore().intValue(), t.getScore()))
                .collect(Collectors.toList());
    }

    /**
     * 标签搜索/联想建议
     *
     * @param keyword
     */
    @Override
    public List<String> searchTags(String keyword) {
        return this.baseMapper.selectList(new LambdaQueryWrapper<ArticleTag>()
                        .likeRight(ArticleTag::getTagName, keyword)
                        .select(ArticleTag::getTagName)
                        .last("GROUP BY tag_name LIMIT 10"))
                .stream().map(ArticleTag::getTagName).toList();
    }

    /**
     * 生成标签云数据
     *
     * @param limit
     */
    @Override
    public List<TagVO> getTagCloud(int limit) {
        return listHtoTags(limit);
    }

    /**
     * 全局重命名标签
     *
     * @param oldName
     * @param newName
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void renameTag(String oldName, String newName) {
        log.info("{}更新标签名称: ",LOG_PREFIX);
        validateTagName(newName);
        ArticleTag update = new ArticleTag();
        update.setTagName(newName);
        this.update(update, new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getTagName, oldName));

        Double score = redisTemplate.opsForZSet().score(TAG_HOT_KEY, oldName);
        if (score != null) {
            redisTemplate.opsForZSet().remove(TAG_HOT_KEY, oldName);
            redisTemplate.opsForZSet().add(TAG_HOT_KEY, newName, score);
        }
    }

    /**
     * 合并标签
     * todo:合并标签
     * @param sourceTag
     * @param targetTag
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void mergeTags(String sourceTag, String targetTag) {
        log.info("开始合并标签: {} -> {}", sourceTag, targetTag);
    }

    /**
     * 从特定文章中删除单个标签
     *
     * @param articleId
     * @param tagName
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeTagFromArticle(Long articleId, String tagName) {
        this.remove(new LambdaQueryWrapper<ArticleTag>()
                        .eq(ArticleTag::getArticleId,articleId)
                .eq(ArticleTag::getTagName,tagName));
        clearCacheByArticleId(articleId);
        redisTemplate.opsForZSet().incrementScore(TAG_HOT_KEY, tagName, -1);
    }

    /***
     * 根据标签名获取文章id集合
     * @param tagName
     */
    @Override
    public Set<Long> getArticleIdsByTagName(String tagName) {
        return this.list(new LambdaQueryWrapper<ArticleTag>()
                .eq(ArticleTag::getTagName,tagName))
                .stream().map(ArticleTag::getArticleId).collect(Collectors.toSet());
    }

    /**
     * 根据多个标签进行交集查询（and关系）
     *
     * @param tags
     */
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

    /**
     * 根据多个标签进行并集操作（or关系）
     *
     * @param tags
     */
    @Override
    public Set<Long> getArticleIdsByAnyTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) return Collections.emptySet();
        return this.list(new LambdaQueryWrapper<ArticleTag>()
                        .in(ArticleTag::getTagName, tags))
                .stream().map(ArticleTag::getArticleId).collect(Collectors.toSet());
    }

    /**
     * 获取标签使用量统计
     */
    @Override
    public Map<String, Long> getTagUsageStats() {
        return this.list().stream()
                .collect(Collectors.groupingBy(ArticleTag::getTagName,Collectors.counting()));
    }

    /**
     * 获取关联标签
     *
     * @param tagName
     * @param limit
     */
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

    /**
     * 清除特定文章的标签缓存
     *
     * @param articleId
     */
    @Override
    public void clearCacheByArticleId(Long articleId) {
        redisTemplate.delete(ARTICLE_TAGS_CACHE_PREFIX + articleId);
    }

    /**
     * 手动同步所有标签热度到redis
     */
    @Override
    public void syncAllTagStatsToRedis() {
        log.info("执行标签热度全量同步任务...");
        redisTemplate.delete(TAG_HOT_KEY);
        Map<String, Long> stats = getTagUsageStats();
        stats.forEach((name, count) ->
                redisTemplate.opsForZSet().add(TAG_HOT_KEY, name, count.doubleValue()));
    }

    /**
     * 校验标签是否合法
     *
     * @param tags
     */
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
