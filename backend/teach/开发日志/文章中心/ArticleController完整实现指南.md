# ArticleController 完整实现指南

> **文档版本**: v1.0.0  
> **最后更新**: 2026-02-01  
> **适用模块**: 文章中心（Article Center）  
> **文档描述**: 本文档提供ArticleController的完整实现代码，包含所有业务方法的接口定义、参数说明、权限控制和代码实现。

---

## 1. 控制器完整代码

以下是ArticleController的完整实现代码，包含了当前缺失的所有方法：

```java
package com.teach.teach.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.teach.teach.common.R;
import com.teach.teach.common.RC;
import com.teach.teach.dto.*;
import com.teach.teach.dto.ArticleDTO.ArticleCreateDTO;
import com.teach.teach.dto.ArticleDTO.ArticleQueryDTO;
import com.teach.teach.dto.ArticleDTO.ArticleUpdateDTO;
import com.teach.teach.dto.UserDTO.UserInfoDTO;
import com.teach.teach.dto.VO.ArticleStatsVO;
import com.teach.teach.dto.VO.ArticleVO;
import com.teach.teach.dto.VO.TagVO;
import com.teach.teach.entity.Article;
import com.teach.teach.enums.ArticleStatus;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.security.SecurityUser;
import com.teach.teach.service.ArticleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 文章知识控制器
 * 提供文章的创建、查询、更新、删除、统计等完整功能
 */
@RestController
@RequestMapping("/api/articles")
@Slf4j
@RequiredArgsConstructor
@Tag(name = "Article", description = "文章管理接口")
public class ArticleController {

    private final ArticleService articleService;

    private static final String LOG_PREFIX = "[ArticleController]";

    // ==================== 核心CRUD方法 ====================

    /**
     * 获取当前登录用户的ID
     * 从SecurityContext中提取当前认证用户信息
     *
     * @return 当前用户ID
     * @throws BusinessException 用户未登录时抛出
     */
    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof SecurityUser) {
            SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();
            return securityUser.getUser().getId();
        }
        throw new BusinessException(RC.USER_NOT_LOGIN);
    }

    /**
     * 获取当前用户信息
     *
     * @return 当前登录用户信息
     */
    private UserInfoDTO getCurrentUserInfo() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof SecurityUser) {
            SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();
            return UserInfoDTO.builder()
                    .id(securityUser.getUser().getId())
                    .username(securityUser.getUsername())
                    .userType(securityUser.getUser().getUserType())
                    .build();
        }
        throw new BusinessException(RC.USER_NOT_LOGIN);
    }

    /**
     * 创建文章
     * 登录用户可以创建新文章
     *
     * @param dto 文章创建请求参数
     * @return 创建的文章ID
     */
    @PostMapping
    @Operation(summary = "创建文章", description = "创建一篇新文章，需要用户登录")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "创建成功", content = @Content(schema = @Schema(implementation = R.class))),
            @ApiResponse(responseCode = "400", description = "参数验证失败"),
            @ApiResponse(responseCode = "401", description = "未登录")
    })
    public R<Long> createArticle(@Valid @RequestBody ArticleCreateDTO dto) {
        Long userId = getCurrentUserId();
        log.info("{}用户 {} 创建文章，标题: {}", LOG_PREFIX, userId, dto.title());

        Long articleId = articleService.createArticle(dto, userId);
        log.info("{}文章创建成功，ID: {}", LOG_PREFIX, articleId);

        return R.success("文章创建成功", articleId);
    }

    /**
     * 更新文章
     * 文章作者可以更新自己的文章，管理员可以更新所有文章
     *
     * @param id 文章ID
     * @param dto 文章更新请求参数
     * @return 无返回数据
     */
    @PutMapping("/{id}")
    @Operation(summary = "更新文章", description = "更新指定文章的内容，需要是文章作者或管理员")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "更新成功"),
            @ApiResponse(responseCode = "403", description = "无权限修改"),
            @ApiResponse(responseCode = "404", description = "文章不存在")
    })
    public R<Void> updateArticle(
            @Parameter(description = "文章ID", required = true, example = "1")
            @PathVariable Long id,
            @Valid @RequestBody ArticleUpdateDTO dto) {
        Long userId = getCurrentUserId();
        log.info("{}用户 {} 更新文章 {}", LOG_PREFIX, userId, id);

        articleService.updateArticle(id, dto, userId);
        log.info("{}文章 {} 更新成功", LOG_PREFIX, id);

        return R.success("文章更新成功", null);
    }

    /**
     * 删除文章
     * 文章作者可以删除自己的文章，管理员可以删除所有文章
     *
     * @param id 文章ID
     * @return 无返回数据
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除文章", description = "删除指定文章，需要是文章作者或管理员")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "删除成功"),
            @ApiResponse(responseCode = "403", description = "无权限删除"),
            @ApiResponse(responseCode = "404", description = "文章不存在")
    })
    public R<Void> deleteArticle(
            @Parameter(description = "文章ID", required = true, example = "1")
            @PathVariable Long id) {
        Long userId = getCurrentUserId();
        log.info("{}用户 {} 删除文章 {}", LOG_PREFIX, userId, id);

        articleService.deleteArticle(id, userId);
        log.info("{}文章 {} 删除成功", LOG_PREFIX, id);

        return R.success("文章删除成功", null);
    }

    /**
     * 批量删除文章
     * 管理员可以批量删除文章
     *
     * @param ids 文章ID列表
     * @return 无返回数据
     */
    @DeleteMapping("/batch")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "批量删除文章", description = "批量删除指定文章列表，需要管理员权限")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "批量删除成功"),
            @ApiResponse(responseCode = "403", description = "无权限执行此操作")
    })
    public R<Void> batchDeleteArticles(
            @Parameter(description = "文章ID列表", required = true)
            @RequestBody List<Long> ids) {
        Long userId = getCurrentUserId();
        log.info("{}用户 {} 批量删除文章，数量: {}", LOG_PREFIX, userId, ids.size());

        articleService.batchDeleteArticles(ids, userId);
        log.info("{}批量删除文章成功，数量: {}", LOG_PREFIX, ids.size());

        return R.success("批量删除成功", null);
    }

    /**
     * 获取文章详情
     * 任何人都可以查看已发布的文章
     *
     * @param id 文章ID
     * @return 文章详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "获取文章详情", description = "获取指定文章的详细信息")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "获取成功", content = @Content(schema = @Schema(implementation = ArticleVO.class))),
            @ApiResponse(responseCode = "404", description = "文章不存在")
    })
    public R<ArticleVO> getArticleDetail(
            @Parameter(description = "文章ID", required = true, example = "1")
            @PathVariable Long id) {
        log.info("{}获取文章 {} 详情", LOG_PREFIX, id);

        ArticleVO articleVO = articleService.getArticleDetail(id);
        log.info("{}文章 {} 获取成功", LOG_PREFIX, id);

        return R.success(articleVO);
    }

    /**
     * 获取热门文章
     * 任何人可以查看热门文章排行榜
     *
     * @param limit 返回数量限制，默认10
     * @return 热门文章列表
     */
    @GetMapping("/hot")
    @Operation(summary = "获取热门文章", description = "获取浏览量最高的文章列表")
    public R<List<ArticleVO>> getHotArticles(
            @Parameter(description = "返回数量限制", example = "10")
            @RequestParam(defaultValue = "10") Integer limit) {
        log.info("{}获取热门文章，limit: {}", LOG_PREFIX, limit);

        List<ArticleVO> hotArticles = articleService.getHotArticles(limit);
        log.info("{}获取热门文章成功，数量: {}", LOG_PREFIX, hotArticles.size());

        return R.success(hotArticles);
    }

    /**
     * 分页查询文章
     * 支持多条件筛选和分页
     *
     * @param current 当前页码，默认1
     * @param size 每页数量，默认10
     * @param query 查询条件
     * @return 分页文章列表
     */
    @PostMapping("/page")
    @Operation(summary = "分页查询文章", description = "分页查询文章列表，支持多条件筛选")
    public R<IPage<ArticleVO>> listArticlePage(
            @Parameter(description = "当前页码", example = "1")
            @RequestParam(defaultValue = "1") Integer current,
            @Parameter(description = "每页数量", example = "10")
            @RequestParam(defaultValue = "10") Integer size,
            @RequestBody ArticleQueryDTO query) {
        log.info("{}分页查询文章，current: {}, size: {}, keyword: {}",
                LOG_PREFIX, current, size, query.keyword());

        Page<Article> page = new Page<>(current, size);
        IPage<ArticleVO> result = articleService.listArticlePage(page, query);
        log.info("{}分页查询成功，总数: {}", LOG_PREFIX, result.getTotal());

        return R.success(result);
    }

    // ==================== 搜索与推荐功能 ====================

    /**
     * 搜索文章
     * 支持关键词全文检索
     *
     * @param keyword 搜索关键词
     * @param current 当前页码，默认1
     * @param size 每页数量，默认10
     * @return 搜索结果列表
     */
    @GetMapping("/search")
    @Operation(summary = "搜索文章", description = "根据关键词搜索文章，支持分页")
    public R<IPage<ArticleVO>> searchArticles(
            @Parameter(description = "搜索关键词", required = true, example = "Spring Boot")
            @RequestParam String keyword,
            @Parameter(description = "当前页码", example = "1")
            @RequestParam(defaultValue = "1") Integer current,
            @Parameter(description = "每页数量", example = "10")
            @RequestParam(defaultValue = "10") Integer size) {
        log.info("{}搜索文章，keyword: {}, current: {}, size: {}", LOG_PREFIX, keyword, current, size);

        Page<Article> page = new Page<>(current, size);
        List<ArticleVO> results = articleService.searchArticles(keyword, page);

        // 构建分页结果
        IPage<ArticleVO> resultPage = new Page<>(current, size);
        resultPage.setTotal(results.size());
        resultPage.setRecords(results);

        log.info("{}搜索文章成功，数量: {}", LOG_PREFIX, results.size());

        return R.success(resultPage);
    }

    /**
     * 获取文章推荐
     * 基于当前文章推荐相关内容
     *
     * @param articleId 当前文章ID
     * @param limit 返回数量限制，默认5
     * @return 推荐文章列表
     */
    @GetMapping("/{articleId}/recommend")
    @Operation(summary = "获取文章推荐", description = "根据当前文章智能推荐相关内容")
    public R<List<ArticleVO>> getRecommendedArticles(
            @Parameter(description = "当前文章ID", required = true, example = "1")
            @PathVariable Long articleId,
            @Parameter(description = "返回数量限制", example = "5")
            @RequestParam(defaultValue = "5") Integer limit) {
        log.info("{}获取文章 {} 的推荐，limit: {}", LOG_PREFIX, articleId, limit);

        List<ArticleVO> recommendedArticles = articleService.getRecommendedArticles(articleId, limit);
        log.info("{}获取推荐文章成功，数量: {}", LOG_PREFIX, recommendedArticles.size());

        return R.success(recommendedArticles);
    }

    /**
     * 增加文章浏览量
     * 每调用一次浏览量+1，用于页面初始化时调用
     *
     * @param id 文章ID
     * @return 无返回数据
     */
    @PostMapping("/{id}/view")
    @Operation(summary = "增加文章浏览量", description = "增加指定文章的浏览量统计")
    public R<Void> incrementViewCount(
            @Parameter(description = "文章ID", required = true, example = "1")
            @PathVariable Long id) {
        log.info("{}增加文章 {} 浏览量", LOG_PREFIX, id);

        articleService.incrementViewCount(id);

        return R.success();
    }

    // ==================== 状态管理功能 ====================

    /**
     * 更新文章状态
     * 文章作者可以更新自己文章的状态，管理员可以更新所有文章状态
     *
     * @param id 文章ID
     * @param status 新状态
     * @return 无返回数据
     */
    @PutMapping("/{id}/status")
    @Operation(summary = "更新文章状态", description = "更新指定文章的状态（草稿/发布/下架），需要是文章作者或管理员")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "状态更新成功"),
            @ApiResponse(responseCode = "403", description = "无权限操作"),
            @ApiResponse(responseCode = "404", description = "文章不存在")
    })
    public R<Void> updateArticleStatus(
            @Parameter(description = "文章ID", required = true, example = "1")
            @PathVariable Long id,
            @Parameter(description = "新状态", required = true, schema = @Schema(implementation = ArticleStatus.class))
            @RequestParam ArticleStatus status) {
        Long userId = getCurrentUserId();
        log.info("{}用户 {} 更新文章 {} 状态为 {}", LOG_PREFIX, userId, id, status);

        articleService.updateStatus(id, status, userId);
        log.info("{}文章 {} 状态更新成功", LOG_PREFIX, id);

        return R.success("状态更新成功", null);
    }

    /**
     * 发布文章
     * 将草稿状态的文章发布
     *
     * @param id 文章ID
     * @return 无返回数据
     */
    @PostMapping("/{id}/publish")
    @Operation(summary = "发布文章", description = "将草稿状态的文章发布为已发布状态")
    public R<Void> publishArticle(
            @Parameter(description = "文章ID", required = true, example = "1")
            @PathVariable Long id) {
        Long userId = getCurrentUserId();
        log.info("{}用户 {} 发布文章 {}", LOG_PREFIX, userId, id);

        articleService.updateStatus(id, ArticleStatus.PUBLISHED, userId);
        log.info("{}文章 {} 发布成功", LOG_PREFIX, id);

        return R.success("文章发布成功", null);
    }

    /**
     * 下架文章
     * 将已发布的文章下架
     *
     * @param id 文章ID
     * @return 无返回数据
     */
    @PostMapping("/{id}/offline")
    @Operation(summary = "下架文章", description = "将已发布状态的文章下架为已下架状态")
    public R<Void> offlineArticle(
            @Parameter(description = "文章ID", required = true, example = "1")
            @PathVariable Long id) {
        Long userId = getCurrentUserId();
        log.info("{}用户 {} 下架文章 {}", LOG_PREFIX, userId, id);

        articleService.updateStatus(id, ArticleStatus.OFFLINE, userId);
        log.info("{}文章 {} 下架成功", LOG_PREFIX, id);

        return R.success("文章下架成功", null);
    }

    // ==================== 统计功能 ====================

    /**
     * 获取文章统计信息
     * 获取各学科的文章数量和浏览量统计
     *
     * @return 学科文章统计列表
     */
    @GetMapping("/stats")
    @Operation(summary = "获取文章统计", description = "获取各学科的文章数量和浏览量统计信息")
    public R<List<ArticleStatsVO>> getArticleStats() {
        log.info("{}获取文章统计信息", LOG_PREFIX);

        List<ArticleStatsVO> stats = articleService.getSubjectArticleStats();
        log.info("{}获取文章统计成功，数量: {}", LOG_PREFIX, stats.size());

        return R.success(stats);
    }

    /**
     * 获取用户的文章数量
     *
     * @param authorId 用户ID
     * @return 文章数量
     */
    @GetMapping("/count")
    @Operation(summary = "获取用户文章数", description = "获取指定用户的文章数量")
    public R<Long> getAuthorArticleCount(
            @Parameter(description = "用户ID", required = true, example = "1")
            @RequestParam Long authorId) {
        log.info("{}获取用户 {} 的文章数量", LOG_PREFIX, authorId);

        Long count = articleService.getAuthorArticleCount(authorId);

        return R.success(count);
    }

    /**
     * 获取当前用户的文章数量
     *
     * @return 文章数量
     */
    @GetMapping("/my-count")
    @Operation(summary = "获取当前用户文章数", description = "获取当前登录用户的文章数量")
    public R<Long> getMyArticleCount() {
        Long userId = getCurrentUserId();
        log.info("{}获取用户 {} 的文章数量", LOG_PREFIX, userId);

        Long count = articleService.getAuthorArticleCount(userId);

        return R.success(count);
    }

    /**
     * 获取当前用户的文章列表
     *
     * @param current 当前页码，默认1
     * @param size 每页数量，默认10
     * @param status 文章状态筛选
     * @return 分页文章列表
     */
    @GetMapping("/my-articles")
    @Operation(summary = "获取当前用户的文章列表", description = "获取当前登录用户的文章列表")
    public R<IPage<ArticleVO>> getMyArticles(
            @Parameter(description = "当前页码", example = "1")
            @RequestParam(defaultValue = "1") Integer current,
            @Parameter(description = "每页数量", example = "10")
            @RequestParam(defaultValue = "10") Integer size,
            @Parameter(description = "文章状态筛选", schema = @Schema(implementation = ArticleStatus.class))
            @RequestParam(required = false) ArticleStatus status) {
        Long userId = getCurrentUserId();
        log.info("{}获取用户 {} 的文章列表，status: {}", LOG_PREFIX, userId, status);

        Page<Article> page = new Page<>(current, size);
        ArticleQueryDTO query = new ArticleQueryDTO();
        query.setAuthorId(userId);
        query.setStatus(status);

        IPage<ArticleVO> result = articleService.listArticlePage(page, query);

        return R.success(result);
    }

    // ==================== 标签功能 ====================

    /**
     * 搜索标签
     * 根据关键词搜索标签
     *
     * @param query 标签搜索查询参数
     * @return 标签列表
     */
    @PostMapping("/tags/search")
    @Operation(summary = "搜索标签", description = "根据关键词搜索文章标签")
    public R<List<TagVO>> searchTags(@RequestBody TagSearchQuery query) {
        log.info("{}搜索标签，keyword: {}, limit: {}", LOG_PREFIX, query.keyword(), query.limit());

        // 标签搜索逻辑（需要ArticleTagService支持）
        List<TagVO> tags = articleService.searchTags(query.keyword(), query.limit());

        return R.success(tags);
    }

    /**
     * 获取热门标签
     * 获取使用频率最高的标签
     *
     * @param limit 返回数量限制，默认10
     * @return 热门标签列表
     */
    @GetMapping("/tags/hot")
    @Operation(summary = "获取热门标签", description = "获取使用频率最高的标签列表")
    public R<List<TagVO>> getHotTags(
            @Parameter(description = "返回数量限制", example = "10")
            @RequestParam(defaultValue = "10") Integer limit) {
        log.info("{}获取热门标签，limit: {}", LOG_PREFIX, limit);

        List<TagVO> hotTags = articleService.getHotTags(limit);

        return R.success(hotTags);
    }

    /**
     * 获取文章的标签
     *
     * @param articleId 文章ID
     * @return 标签列表
     */
    @GetMapping("/{articleId}/tags")
    @Operation(summary = "获取文章标签", description = "获取指定文章的标签列表")
    public R<List<String>> getArticleTags(
            @Parameter(description = "文章ID", required = true, example = "1")
            @PathVariable Long articleId) {
        log.info("{}获取文章 {} 的标签", LOG_PREFIX, articleId);

        List<String> tags = articleService.getArticleTags(articleId);

        return R.success(tags);
    }

    // ==================== 缓存管理功能 ====================

    /**
     * 清理文章缓存
     * 管理员可以手动清理指定文章的缓存
     *
     * @param id 文章ID
     * @return 无返回数据
     */
    @PostMapping("/{id}/clear-cache")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "清理文章缓存", description = "清理指定文章的缓存，需要管理员权限")
    public R<Void> clearArticleCache(
            @Parameter(description = "文章ID", required = true, example = "1")
            @PathVariable Long id) {
        log.info("{}管理员清理文章 {} 缓存", LOG_PREFIX, id);

        articleService.clearArticleCache(id);

        return R.success("缓存清理成功", null);
    }

    /**
     * 清理所有文章缓存
     * 管理员可以手动清理所有文章缓存
     *
     * @return 无返回数据
     */
    @PostMapping("/clear-all-cache")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "清理所有文章缓存", description = "清理所有文章的缓存，需要管理员权限")
    public R<Void> clearAllCache() {
        Long userId = getCurrentUserId();
        log.info("{}管理员 {} 清理所有文章缓存", LOG_PREFIX, userId);

        articleService.clearAllArticleCache();

        return R.success("全量缓存清理成功", null);
    }

    /**
     * 同步浏览量到数据库
     * 管理员可以手动触发浏览量同步
     *
     * @return 无返回数据
     */
    @PostMapping("/sync-view-count")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "同步浏览量到数据库", description = "将Redis中的浏览量同步到数据库，需要管理员权限")
    public R<Void> syncViewCount() {
        Long userId = getCurrentUserId();
        log.info("{}管理员 {} 触发浏览量同步", LOG_PREFIX, userId);

        articleService.syncViewCountToDb();

        return R.success("浏览量同步成功", null);
    }
}
```

---

## 2. 需要新增的DTO类

在实现上述Controller之前，需要确保以下DTO类已存在：

### 2.1 UserInfoDTO（用户信息DTO）

```java
package com.teach.teach.dto;

import com.teach.teach.enums.UserType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

/**
 * 用户信息DTO（精简版，用于Controller内部使用）
 */
@Builder
@Schema(description = "用户信息")
public record UserInfoDTO(
        @Schema(description = "用户ID")
        Long id,
        
        @Schema(description = "用户名")
        String username,
        
        @Schema(description = "用户类型")
        UserType userType
) {}
```

### 2.2 TagSearchQuery（标签搜索查询）

```java
package com.teach.teach.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * 标签搜索查询对象
 */
@Schema(description = "标签搜索查询")
public record TagSearchQuery(
        @Schema(description = "搜索关键词", example = "Java")
        String keyword,
        
        @Schema(description = "返回数量限制", example = "10")
        @Min(value = 1, message = "最小值为1")
        @Max(value = 100, message = "最大值为100")
        Integer limit
) {}
```

### 2.3 TagVO（标签展示对象）

```java
package com.teach.teach.dto.VO;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 标签展示对象
 */
@Schema(description = "标签信息")
public record TagVO(
        @Schema(description = "标签名称")
        String tagName,
        
        @Schema(description = "使用次数")
        Integer count,
        
        @Schema(description = "权重（用于标签云计算）")
        Double weight
) {}
```

### 2.4 ArticleStatsVO（文章统计展示对象）

```java
package com.teach.teach.dto.VO;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 文章统计展示对象
 */
@Schema(description = "学科文章统计")
public record ArticleStatsVO(
        @Schema(description = "学科ID")
        Long subjectId,
        
        @Schema(description = "学科名称")
        String subjectName,
        
        @Schema(description = "文章数量")
        Long articleCount,
        
        @Schema(description = "总浏览量")
        Long totalViews
) {}
```

---

## 3. 需要在ArticleService中添加的方法

为了支持Controller的完整功能，需要在ArticleService接口中添加以下方法：

```java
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
```

---

## 4. 权限控制说明

### 4.1 角色权限对照表

| 接口路径 | HTTP方法 | 所需权限 | 说明 |
|---------|---------|---------|------|
| /api/articles | POST | 登录用户 | 创建文章 |
| /api/articles/{id} | PUT | 登录用户（作者/管理员） | 更新文章 |
| /api/articles/{id} | DELETE | 登录用户（作者/管理员） | 删除文章 |
| /api/articles/batch | DELETE | ADMIN/SUPER_ADMIN | 批量删除文章 |
| /api/articles/{id}/status | PUT | 登录用户（作者/管理员） | 更新文章状态 |
| /api/articles/{id}/publish | POST | 登录用户（作者/管理员） | 发布文章 |
| /api/articles/{id}/offline | POST | 登录用户（作者/管理员） | 下架文章 |
| /api/articles/{id}/clear-cache | POST | ADMIN/SUPER_ADMIN | 清理文章缓存 |
| /api/articles/clear-all-cache | POST | ADMIN/SUPER_ADMIN | 清理所有缓存 |
| /api/articles/sync-view-count | POST | ADMIN/SUPER_ADMIN | 同步浏览量 |

### 4.2 公开接口

以下接口无需登录即可访问：

| 接口路径 | HTTP方法 | 说明 |
|---------|---------|------|
| /api/articles/{id} | GET | 获取文章详情 |
| /api/articles/hot | GET | 获取热门文章 |
| /api/articles/page | POST | 分页查询文章 |
| /api/articles/search | GET | 搜索文章 |
| /api/articles/{id}/recommend | GET | 获取文章推荐 |
| /api/articles/{id}/view | POST | 增加浏览量 |
| /api/articles/stats | GET | 获取文章统计 |
| /api/articles/count | GET | 获取用户文章数 |
| /api/articles/my-articles | GET | 获取当前用户文章列表 |
| /api/articles/my-count | GET | 获取当前用户文章数 |
| /api/articles/tags/search | POST | 搜索标签 |
| /api/articles/tags/hot | GET | 获取热门标签 |
| /api/articles/{id}/tags | GET | 获取文章标签 |

---

## 5. 接口调用流程图

### 5.1 文章创建流程

```mermaid
graph TD
    A[开始] --> B[验证用户登录状态]
    B --> C[获取当前用户ID]
    C --> D[校验请求参数]
    D --> E{参数校验是否通过?}
    E -->|否| F[返回参数错误]
    E -->|是| G[调用ArticleService.createArticle]
    G --> H[创建文章记录]
    H --> I[保存文章标签]
    I --> J[清除相关缓存]
    J --> K[返回文章ID]
    K --> L[结束]
```

### 5.2 文章查询流程

```mermaid
graph TD
    A[开始] --> B[接收查询请求]
    B --> C{是否需要认证?}
    C -->|是| D[验证Token]
    C -->|否| E[直接处理]
    D --> F{Token是否有效?}
    F -->|否| G[返回401未认证]
    F -->|是| E
    E --> H[构建查询条件]
    H --> I[调用Service查询]
    I --> J{是否命中缓存?}
    J -->|是| K[返回缓存数据]
    J -->|否| L[查询数据库]
    L --> M[结果存入缓存]
    M --> K
    K --> N[返回结果]
    N --> O[结束]
```

---

## 6. 错误处理

### 6.1 常见错误码

| 错误码 | 说明 | 处理建议 |
|--------|------|----------|
| 200 | 操作成功 | - |
| 400 | 参数错误 | 检查请求参数格式 |
| 401 | 未登录 | 引导用户登录 |
| 403 | 无权限 | 检查用户角色权限 |
| 404 | 资源不存在 | 检查资源ID是否正确 |
| 3101 | 文章不存在 | 检查文章ID |
| 3102 | 非本人文章 | 检查操作权限 |
| 500 | 系统异常 | 联系管理员 |

### 6.2 异常处理示例

```java
@GetMapping("/{id}")
public R<ArticleVO> getArticleDetail(@PathVariable Long id) {
    try {
        ArticleVO article = articleService.getArticleDetail(id);
        return R.success(article);
    } catch (BusinessException e) {
        if (e.getCode().equals(RC.ARTICLE_NOT_FOUND.getCode())) {
            return R.error(404, "文章不存在");
        }
        return R.error(e.getCode(), e.getMessage());
    } catch (Exception e) {
        log.error("获取文章详情异常: {}", e.getMessage(), e);
        return R.error(500, "系统异常");
    }
}
```

---

## 7. 前端集成示例

### 7.1 API服务层封装

```javascript
// articleApi.js
import axios from './request';

export const articleApi = {
  // 创建文章
  createArticle(data) {
    return axios.post('/api/articles', data);
  },
  
  // 更新文章
  updateArticle(id, data) {
    return axios.put(`/api/articles/${id}`, data);
  },
  
  // 删除文章
  deleteArticle(id) {
    return axios.delete(`/api/articles/${id}`);
  },
  
  // 批量删除
  batchDelete(ids) {
    return axios.delete('/api/articles/batch', { data: ids });
  },
  
  // 获取文章详情
  getDetail(id) {
    return axios.get(`/api/articles/${id}`);
  },
  
  // 获取热门文章
  getHotArticles(limit = 10) {
    return axios.get('/api/articles/hot', { params: { limit } });
  },
  
  // 分页查询
  getPage(params) {
    return axios.post('/api/articles/page', params);
  },
  
  // 搜索文章
  search(keyword, current = 1, size = 10) {
    return axios.get('/api/articles/search', { 
      params: { keyword, current, size } 
    });
  },
  
  // 获取推荐文章
  getRecommend(articleId, limit = 5) {
    return axios.get(`/api/articles/${articleId}/recommend`, { 
      params: { limit } 
    });
  },
  
  // 增加浏览量
  incrementView(id) {
    return axios.post(`/api/articles/${id}/view`);
  },
  
  // 更新状态
  updateStatus(id, status) {
    return axios.put(`/api/articles/${id}/status`, null, { 
      params: { status } 
    });
  },
  
  // 发布文章
  publish(id) {
    return axios.post(`/api/articles/${id}/publish`);
  },
  
  // 下架文章
  offline(id) {
    return axios.post(`/api/articles/${id}/offline`);
  },
  
  // 获取统计
  getStats() {
    return axios.get('/api/articles/stats');
  },
  
  // 获取当前用户文章
  getMyArticles(params) {
    return axios.get('/api/articles/my-articles', { params });
  },
  
  // 获取热门标签
  getHotTags(limit = 10) {
    return axios.get('/api/articles/tags/hot', { params: { limit } });
  }
};
```

### 7.2 Vue3组合式API组件示例

```javascript
// useArticle.js
import { ref, computed } from 'vue';
import { articleApi } from '@/api/articleApi';

export function useArticle() {
  const articles = ref([]);
  const currentArticle = ref(null);
  const loading = ref(false);
  const error = ref(null);
  const pagination = ref({
    current: 1,
    size: 10,
    total: 0
  });

  // 获取文章列表
  const fetchArticles = async (query = {}) => {
    loading.value = true;
    error.value = null;
    try {
      const params = {
        current: pagination.value.current,
        size: pagination.value.size,
        ...query
      };
      const res = await articleApi.getPage(params);
      if (res.data.code === 200) {
        articles.value = res.data.data.records;
        pagination.value.total = res.data.data.total;
      }
    } catch (e) {
      error.value = e.response?.data?.message || '获取文章失败';
    } finally {
      loading.value = false;
    }
  };

  // 获取文章详情
  const fetchArticleDetail = async (id) => {
    loading.value = true;
    error.value = null;
    try {
      const res = await articleApi.getDetail(id);
      if (res.data.code === 200) {
        currentArticle.value = res.data.data;
        // 增加浏览量
        articleApi.incrementView(id);
        return res.data.data;
      }
    } catch (e) {
      error.value = e.response?.data?.message || '获取文章详情失败';
    } finally {
      loading.value = false;
    }
  };

  // 创建文章
  const createArticle = async (data) => {
    loading.value = true;
    error.value = null;
    try {
      const res = await articleApi.createArticle(data);
      if (res.data.code === 200) {
        return { success: true, id: res.data.data };
      }
      return { success: false, message: res.data.message };
    } catch (e) {
      return { success: false, message: e.response?.data?.message || '创建失败' };
    } finally {
      loading.value = false;
    }
  };

  // 删除文章
  const deleteArticle = async (id) => {
    loading.value = true;
    try {
      const res = await articleApi.deleteArticle(id);
      if (res.data.code === 200) {
        await fetchArticles();
        return { success: true };
      }
      return { success: false, message: res.data.message };
    } catch (e) {
      return { success: false, message: e.response?.data?.message || '删除失败' };
    } finally {
      loading.value = false;
    }
  };

  // 翻页
  const changePage = (page) => {
    pagination.value.current = page;
    fetchArticles();
  };

  return {
    articles,
    currentArticle,
    loading,
    error,
    pagination,
    fetchArticles,
    fetchArticleDetail,
    createArticle,
    deleteArticle,
    changePage
  };
}
```

---

## 8. 总结

本文档提供了ArticleController的完整实现指南，包含：

1. **核心CRUD方法**：创建、更新、删除、查询
2. **批量操作**：批量删除
3. **搜索功能**：关键词搜索、智能推荐
4. **状态管理**：发布、下架、状态更新
5. **统计功能**：文章统计、用户文章数
6. **标签功能**：标签搜索、热门标签
7. **缓存管理**：缓存清理、同步
8. **完整的权限控制**

前端团队可根据本文档进行接口对接和功能开发。
