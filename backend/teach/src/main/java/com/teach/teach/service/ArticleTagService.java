package com.teach.teach.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.teach.teach.dto.VO.TagVO;
import com.teach.teach.entity.ArticleTag;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 文章标签服务接口
 */
public interface ArticleTagService extends IService<ArticleTag> {
    /**
     * 绑定文章标签
     * @param articleId 文章ID
     * @param tags 标签列表
     */
    void bindTags(Long articleId, List<String> tags);


    /**
     * 【Article调用】删除文章关联的所有标签
     * 用于文章彻底删除时的清理逻辑
     */
    List<String> listTagsByArticleId(Long articleId);

    /**
     * 【Article调用】删除文章关联的所有标签
     * 用于文章彻底删除时的清理逻辑
     */
    void removeByArticleId(Long articleId);

    /**
     * 获取热门标键排行
     * redis ZSet 实现
     */
    List<TagVO> listHtoTags(int limit);

    /**
     * 标签搜索/联想建议
     */
    List<String> searchTags(String keywords);


    /**
     * 生成标签云数据
     */
    List<TagVO> getTagCloud(int limit);

    /**
     * 全局重命名标签
     */
    void renameTag(String oldName,String newName);


    /**
     * 合并标签
     */
    void mergeTags(String sourceTag,String targetTag);

    /**
     * 从特定文章中删除单个标签
     */
    void removeTagFromArticle(Long articleId,String tagName);

    /***
     * 根据标签名获取文章id集合
     */
    Set<Long> getArticleIdsByTagName(String tagName);

    /**
     * 根据多个标签进行交集查询（and关系）
     */

    Set<Long> getArticleIdsByAllTags(List<String> tags);

    /**
     * 根据多个标签进行并集操作（or关系）
     */
    Set<Long>getArticleIdsByAnyTags(List<String> tags);

    /**
     * 获取标签使用量统计
     */
    Map<String,Long> getTagUsageStats();

    /**
     * 获取关联标签
     */
    List<String> getRelatedTags(String tagName,int limit);

    /**
     * 清除特定文章的标签缓存
     */
    void clearCacheByArticleId(Long ArticleId);

    /**
     * 手动同步所有标签热度到redis
     */
    void syncAllTagStatsToRedis();

    /**
     * 校验标签是否合法
     */
    void validateTags(List<String> tags);
}
