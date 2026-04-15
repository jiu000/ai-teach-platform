package com.teach.teach.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.teach.teach.dto.ArticleDTO.ArticleCreateDTO;
import com.teach.teach.dto.ArticleDTO.ArticleQueryDTO;
import com.teach.teach.dto.ArticleDTO.ArticleUpdateDTO;
import com.teach.teach.dto.VO.ArticleStatsVO;
import com.teach.teach.dto.VO.ArticleVO;
import com.teach.teach.dto.VO.TagVO;
import com.teach.teach.entity.Article;
import com.teach.teach.enums.ArticleStatus;

import java.util.List;

/**
 * 文章知识服务接口
 */
public interface ArticleService extends IService<Article> {
    /**
     * 搜索文章 (支持全文检索)
     * @param keyword 关键词
     * @return 文章列表
     */
    List<Article> searchArticles(String keyword);

    /**
     * 创建文章
     * @param dto
     * @param authorId
     * @return
     */
    Long createArticle(ArticleCreateDTO dto, Long authorId);

    /**
     * 更新文章
     * @param id
     * @param dto
     * @param userId
     */
    void updateArticle(Long id,ArticleUpdateDTO dto,Long userId);

    /***
     * 删除文章
     * @param id
     * @param userId
     */
    void deleteArticle(Long id,Long userId);

    /**
     * 批量删除文章
     */
    void batchDeleteArticles(List<Long> ids,Long userId);

    /**
     * 获取文章详情
     * @param id
     * @return
     */
    ArticleVO getArticleDetail(Long id);

    /**
     * 分页查询文章
     * @param page
     * @param dto
     * @return
     */
    IPage<ArticleVO> listArticlePage(Page<Article> page, ArticleQueryDTO dto);


    /**
     * 查询文章
     * @param keyword
     * @param page
     * @return
     */
    List<ArticleVO> searchArticles(String keyword, Page<Article> page);

    /***
     * 热门排行
     * @param limit
     * @return
     */
    List<ArticleVO> getHotArticles(int limit);

    /**
     * 智能推荐
     * @param articleId
     * @param limit
     * @return
     */
    List<ArticleVO> getRecommendedArticles(Long articleId, int limit);

    // --- 状态与统计 ---

    /**
     * 更新文章状态
     * @param id
     * @param status
     * @param userId
     */
    void updateStatus(Long id, ArticleStatus status, Long userId);

    /**
     * 增加文章浏览数
     * @param id
     */
    void incrementViewCount(Long id); // Redis + MQ


    /**
     * 获取文章简介
     * @return
     */
    List<ArticleStatsVO> getSubjectArticleStats();

    /**
     * 获取用户文章数
     * @param authorId
     * @return
     */
    Long getAuthorArticleCount(Long authorId);

    // --- 缓存管理 ---

    /**
     * 清理文章缓存
     * @param id
     */
    void clearArticleCache(Long id);

    /**
     * 清除所有文章缓存
     */
    void clearAllArticleCache();

    // --- 数据同步 ---

    /**
     * 讲缓存同步至数据库
     */
    void syncViewCountToDb();

    /**
     * 搜索标签
     * @param keyword 关键词
     * @param limit 返回数量
     * @return 标签列表
     */
    List<TagVO> searchTags(String keyword, Integer limit);

    /**
     * 获取热门标签
     * @param limit 返回数量
     * @return 热门标签列表
     */
    List<TagVO> getHotTags(Integer limit);

    /**
     * 获取文章的标签列表
     * @param articleId 文章ID
     * @return 标签列表
     */
    List<String> getArticleTags(Long articleId);

}
