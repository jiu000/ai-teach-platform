package com.teach.teach.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.teach.teach.common.R;
import com.teach.teach.common.RC;
import com.teach.teach.dto.*;
import com.teach.teach.dto.ArticleDTO.ArticleCreateDTO;
import com.teach.teach.dto.ArticleDTO.ArticleQueryDTO;
import com.teach.teach.dto.ArticleDTO.ArticleUpdateDTO;
import com.teach.teach.dto.VO.ArticleStatsVO;
import com.teach.teach.dto.VO.ArticleVO;
import com.teach.teach.dto.VO.TagVO;
import com.teach.teach.entity.Article;
import com.teach.teach.enums.ArticleStatus;
import com.teach.teach.exception.BusinessException;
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
import com.teach.teach.security.SecurityUser;

import java.util.List;

@RestController
@RequestMapping("/api/articles")
@Slf4j
@RequiredArgsConstructor
@Tag(name = "Article", description = "文章管理接口")
public class ArticleController {

    private final ArticleService articleService;

    private final String LOG_PREFIX = "[ArticleController]";

    /**
     * 获取当前登陆用户的id
     * @return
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
     * 创建文章
     * @param dto
     * @return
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

        // 根据状态返回不同提示消息
        ArticleStatus targetStatus = dto.status() != null ? dto.status() : ArticleStatus.DRAFT;
        String message = targetStatus == ArticleStatus.PUBLISHED
                ? "文章上传成功，等待审核中"
                : "文章创建成功";

        return R.success(message, articleId);
    }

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
        return R.success("文章删除成功", null);
    }

    @DeleteMapping("/batch")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_AMDIN')")
    @Operation(summary = "批量删除文章",description = "批量删除指定文章列表，需要管理员权限")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200",description = "批量删除成功"),
            @ApiResponse(responseCode = "403",description = "无权限执行此操作")
    })
    public R<Void> batchDeleteArticles(
            @Parameter(description = "文章id列表",required = true)
            @RequestBody List<Long> ids
    ){
        Long userId = getCurrentUserId();
        log.info("{}用户 {} 批量删除文章，数量: {}", LOG_PREFIX, userId, ids.size());
        articleService.batchDeleteArticles(ids,userId);
        return R.success("批量删除成功",null);
    }

    /**
     * 获取文章详情
     * @param id
     * @return
     */

    @GetMapping("/{id}")
    @Operation(summary = "获取文章详情", description = "获取指定文章的详细信息")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "获取成功", content = @Content(schema = @Schema(implementation = ArticleVO.class))),
            @ApiResponse(responseCode = "404", description = "文章不存在")
    })
    public R<ArticleVO> getArticleDetail(@PathVariable Long id) {
        log.info("{}获取文章 {} 详情", LOG_PREFIX, id);

        ArticleVO articleVO = articleService.getArticleDetail(id);
        return R.success(articleVO);
    }

    /**
     * 获取热门文章
     * @param limit
     * @return
     */
    @GetMapping("/hot")
    @Operation(summary = "获取热门文章", description = "获取浏览量最高的文章列表")
    public R<List<ArticleVO>> getHotArticles(
            @Parameter(description = "返回数量限制", example = "10")
            @RequestParam(defaultValue = "10") Integer limit) {
        log.info("{}获取热门文章，limit: {}", LOG_PREFIX, limit);

        List<ArticleVO> hotArticles = articleService.getHotArticles(limit);
        return R.success(hotArticles);
    }

    /***
     * 分页查询文章
     * @param query 查询参数（包含current、size、keyword等）
     * @return 分页文章列表
     */
    @PostMapping("/page")
    @Operation(summary = "分页查询文章", description = "分页查询文章列表，支持多条件筛选")
    public R<IPage<ArticleVO>> listArticlePage(
            @Parameter(description = "查询参数", required = true)
            @RequestBody ArticleQueryDTO query) {
        log.info("{}分页查询文章，current: {}, size: {}, keyword: {}",
                LOG_PREFIX, query.getCurrent(), query.getSize(), query.getKeyword());

        // 确保分页参数有默认值
        if (query.getCurrent() == null || query.getCurrent() < 1) {
            query.setCurrent(1);
        }
        if (query.getSize() == null || query.getSize() < 1) {
            query.setSize(10);
        }

        Page<Article> page = new Page<>(query.getCurrent(), query.getSize());
        IPage<ArticleVO> result = articleService.listArticlePage(page, query);
        log.info("{}分页查询成功，总数: {}", LOG_PREFIX, result.getTotal());

        return R.success(result);
    }

    /**
     * 搜索文章
     */
    @GetMapping("/search")
    @Operation(summary = "搜索文章",description = "根据关键词搜索文章，支持分页")
    public R<IPage<ArticleVO>> searchArticle(
            @Parameter(description = "搜索关键词", required = true, example = "Spring Boot")
            @RequestParam String keyword,
            @Parameter(description = "当前页码", example = "1")
            @RequestParam(defaultValue = "1") Integer current,
            @Parameter(description = "每页数量", example = "10")
            @RequestParam(defaultValue = "10") Integer size) {
        log.info("{}搜索文章，keyword: {}, current: {}, size: {}", LOG_PREFIX, keyword, current, size);
        Page<Article> page = new Page<>(current, size);
        List<ArticleVO> results = articleService.searchArticles(keyword, page);

        IPage<ArticleVO> resultPage = new Page<>(current, size);
        resultPage.setTotal(results.size());
        resultPage.setRecords(results);

        return R.success(resultPage);
    }

    /**
     * 获取文章推荐
     */
    @PostMapping("/{articleId}/recommend")
    @Operation(summary = "获取文章推荐", description = "根据当前文章智能推荐相关内容")
    public R<List<ArticleVO>> getRecommendArticles(
            @Parameter(description = "当前文章id",required = true,example = "1")
            @PathVariable Long articleId,
            @Parameter(description = "返回数量限制",example = "5")
            @RequestParam(defaultValue = "5") Integer limit){

        List<ArticleVO> recommendedArticles = articleService.getRecommendedArticles(articleId, limit);
        return R.success(recommendedArticles);
    }

    /**
     * 增加文章浏览量
     */
    @PostMapping("/{id}/view")
    @Operation(summary = "增加文章浏览量",description = "增加指定文章的浏览量")
    public R<Void> incrementView(
        @Parameter(description = "文章id",required = true,example = "1")
        @PathVariable Long id
    ){
        log.info("{}增加文章id为{}的浏览量",LOG_PREFIX,id);
        articleService.incrementViewCount(id);
        return R.success();
    }

    /**
     * 更新文章状态
     */
    @PutMapping("/{id}/status")
    @Operation(summary = "更新文章状态", description = "更新指定文章的状态（草稿/发布/下架），需要是文章作者或管理员")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "状态更新成功"),
            @ApiResponse(responseCode = "403", description = "无权限操作"),
            @ApiResponse(responseCode = "404", description = "文章不存在")
    })
    public R<Void> updateArticleStatus(
            @Parameter(description = "文章id",required = true,example = "1")
            @PathVariable Long id,
            @Parameter(description = "新状态",required = true,schema = @Schema(implementation = ArticleStatus.class))
            @RequestParam ArticleStatus status
    ){
        Long userId = getCurrentUserId();
        log.info("{}用户 {} 更新文章 {} 状态为 {}", LOG_PREFIX, userId, id, status);
        articleService.updateStatus(id, status, userId);

        String message = status == ArticleStatus.PUBLISHED
                ? "文章上传成功，等待审核中"
                : "状态更新成功";
        return R.success(message, null);
    }

    /**
     * 发布文章
     */
    @PostMapping("/{id}/publish")
    @Operation(summary = "发布文章",description = "将草稿状态的文章发布为已发布状态")
    public R<Void> publishArticle(
            @Parameter(description = "文章id",required = true,example = "1")
            @PathVariable Long id
    ){
        Long userId = getCurrentUserId();
        log.info("{}用户 {} 发布文章 {}", LOG_PREFIX, userId, id);
        articleService.updateStatus(id, ArticleStatus.PUBLISHED, userId);
        return R.success("文章上传成功，等待审核中", null);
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


    @GetMapping("/my-articles")
    @Operation(summary = "获取当前用户的文章列表",description = "获取当前登陆用户的文章列表")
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
        query.setCurrent(current);
        query.setSize(size);
        query.setAuthorId(userId);
        query.setStatus(status);
        IPage<ArticleVO> result = articleService.listArticlePage(page, query);

        return R.success(result);
    }

    /**
     * 搜索标签
     * @param query
     * @return
     */
    @PostMapping("/tags/search")
    @Operation(summary = "搜索标签",description = "根据关键词搜索文章标签")
    public R<List<TagVO>> search(@RequestBody TagSearchQuery query){
        log.info("{}搜索标签，keyword: {}, limit: {}", LOG_PREFIX, query.keyword(), query.limit());
        List<TagVO> tags = articleService.searchTags(query.keyword(), query.limit());
        return R.success(tags);
    }


    /**
     * 获取热门标签
     */
    @GetMapping("/tags/hot")
    @Operation(summary = "获取热门标签",description = "获取使用频率最高的标签列表")
    public R<List<TagVO>> getHotTags(
            @Parameter(description = "返回数量限制",example = "10")
            @RequestParam(defaultValue = "10") Integer limit
    ){
        log.info("{}获取热门标签，limit: {}", LOG_PREFIX, limit);
        List<TagVO> hotTags = articleService.getHotTags(limit);
        return R.success(hotTags);
    }
    /**
     * 获取文章的标签
     */
    @GetMapping("/{articleId}/tags")
    @Operation(summary = "获取文章标签", description = "获取指定文章的标签列表")
    public R<List<String>>getArticleTags(
            @Parameter(description = "文章id",required = true,example = "1")
            @PathVariable Long articleId
    ){
        log.info("{}获取文章 {} 的标签", LOG_PREFIX, articleId);
        List<String> tags = articleService.getArticleTags(articleId);
        return R.success(tags);
    }

    /**
     * 清理文章缓存
     */
    @PostMapping("/{id}/clear-cache")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @Operation(summary = "清理文章缓存",description = "清理指定文章的缓存")
    public R<Void> clearArticleCache(
            @Parameter(description = "文章id",required = true,example = "1")
            @PathVariable Long id
    ){
        log.info("{}管理员清理文章 {} 缓存", LOG_PREFIX, id);
        articleService.clearArticleCache(id);
        return R.success("缓存清理成功", null);
    }

    /***
     * @return
     */
    @PostMapping("/{id}/clear-all-cache")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @Operation(summary = "清理文章缓存",description = "清理指定文章的缓存")
    public R<Void> clearAllCache(){
        log.info("{}管理员清理所有文章缓存", LOG_PREFIX);
        articleService.clearAllArticleCache();
        return R.success("缓存清理成功", null);
    }
    /**
     * 同步浏览量到数据库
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
