package com.teach.teach.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.teach.teach.common.R;
import com.teach.teach.dto.*;
import com.teach.teach.dto.VO.VideoStatisticsVO;
import com.teach.teach.dto.VO.VideoVO;
import com.teach.teach.dto.VideoDTO.*;
import com.teach.teach.entity.Video;
import com.teach.teach.service.VideoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
@RestController
@RequestMapping("/api/videos")
@Slf4j
@RequiredArgsConstructor
@Tag(name = "Video", description = "视频资源管理接口")
public class VideoController {
    private final VideoService videoService;

    @PostMapping
    @Operation(summary = "发布视频", description = "上传视频元数据，触发异步转码")
    public R<Long> createVideo(@RequestBody @Valid VideoUploadDTO dto) {
        Long videoId = videoService.createVideo(dto);
        return R.success(videoId);
    }

    @PutMapping
    @Operation(summary = "更新视频", description = "更新视频信息，仅作者或管理员可操作")
    public R<Void> updateVideo(@RequestBody @Valid VideoUpdateDTO dto) {
        videoService.updateVideo(dto);
        return R.success();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除视频", description = "逻辑删除视频，仅作者或管理员可操作")
    public R<Void> deleteVideo(@PathVariable Long id) {
        videoService.deleteVideo(id);
        return R.success();
    }

    @PostMapping("/audit")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    @Operation(summary = "审核视频", description = "管理员审核视频通过或拒绝")
    public R<Void> auditVideo(@RequestBody @Valid VideoAuditDTO dto) {
        videoService.auditVideo(dto);
        return R.success();
    }

    // --- 查询与详情接口 ---

    @GetMapping("/{id}")
    @Operation(summary = "获取视频详情", description = "包含实时播放量、点赞数等信息")
    public R<VideoVO> getVideoDetail(@PathVariable Long id) {
        VideoVO video = videoService.getVideoDetail(id);
        return R.success(video);
    }

    @PostMapping("/page")
    @Operation(summary = "分页查询视频", description = "支持按学科、关键词筛选")
    public R<IPage<VideoVO>> listVideoPage(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestBody VideoQueryDTO query) {
        Page<Video> page = new Page<>(current, size);
        IPage<VideoVO> result = videoService.listVideoPage(page, query);
        return R.success(result);
    }

    // --- 交互功能接口 ---

    @PostMapping("/{id}/view")
    @Operation(summary = "增加播放量", description = "每次播放调用，后端会进行防刷处理")
    public R<Void> incrementViewCount(@PathVariable Long id) {
        videoService.incrementViewCount(id);
        return R.success();
    }

    @PostMapping("/{id}/like")
    @Operation(summary = "点赞视频")
    public R<Void> likeVideo(@PathVariable Long id) {
        videoService.likeVideo(id);
        return R.success();
    }

    @PostMapping("/{id}/unlike")
    @Operation(summary = "取消点赞")
    public R<Void> unlikeVideo(@PathVariable Long id) {
        videoService.unlikeVideo(id);
        return R.success();
    }

    @GetMapping("/{id}/is-liked")
    @Operation(summary = "查询是否点赞")
    public R<Boolean> hasLiked(@PathVariable Long id) {
        // 假设从 SecurityContext 获取当前用户ID，这里需要 Service 支持传参或 Service 内部获取
        // 由于 Service 接口定义是 hasLiked(videoId, userId)，Controller 需获取 userId
        // 这里简化处理，假设 Service 内部获取当前用户，或者 Controller 获取后传入
        // 根据之前的 Service 实现，hasLiked 需要 userId 参数
        // 我们可以通过 SecurityUser 获取
        return R.success(videoService.hasLiked(id, getCurrentUserId()));
    }

    @PostMapping("/{id}/collect")
    @Operation(summary = "收藏视频")
    public R<Void> collectVideo(@PathVariable Long id) {
        videoService.collectVideo(id);
        return R.success();
    }

    @PostMapping("/{id}/cancel-collect")
    @Operation(summary = "取消收藏")
    public R<Void> cancelCollectVideo(@PathVariable Long id) {
        videoService.cancelCollectVideo(id);
        return R.success();
    }

    // --- 进度与历史接口 ---

    @PostMapping("/progress")
    @Operation(summary = "记录观看进度", description = "定期上报播放进度")
    public R<Void> recordWatchProgress(@RequestBody @Valid WatchProgressDTO dto) {
        videoService.recordWatchProgress(dto);
        return R.success();
    }

    @GetMapping("/{id}/progress")
    @Operation(summary = "获取上次观看进度", description = "用于断点续播")
    public R<Integer> getLastWatchProgress(@PathVariable Long id) {
        return R.success(videoService.getLastWatchProgress(id));
    }

    @GetMapping("/history")
    @Operation(summary = "获取观看历史", description = "分页获取用户的观看历史记录")
    public R<IPage<VideoVO>> getUserWatchHistory(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "20") Integer size) {
        Page<Video> page = new Page<>(current, size);
        return R.success(videoService.getUserWatchHistory(page));
    }

    // --- 榜单与推荐接口 ---

    @GetMapping("/hot")
    @Operation(summary = "获取热门视频榜单")
    public R<List<VideoVO>> getHotVideos(@RequestParam(defaultValue = "10") int limit) {
        return R.success(videoService.getHotVideos(limit));
    }

    @GetMapping("/{id}/related")
    @Operation(summary = "获取相关推荐视频")
    public R<List<VideoVO>> getRelatedVideos(@PathVariable Long id) {
        return R.success(videoService.getRelatedVideos(id));
    }

    @GetMapping("/{id}/statistics")
    @Operation(summary = "获取视频统计数据", description = "包括播放、点赞、收藏、评论数")
    public R<VideoStatisticsVO> getVideoStatistics(@PathVariable Long id) {
        return R.success(videoService.getVideoStatistics(id));
    }

    @PostMapping("/batch-extract-covers")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    @Operation(summary = "批量提取封面", description = "为所有缺少封面的视频批量发送封面提取任务")
    public R<Integer> batchExtractCovers() {
        int count = videoService.batchExtractCovers();
        return R.success("已发送 " + count + " 个封面提取任务", count);
    }

    // --- 辅助方法 ---

    private Long getCurrentUserId() {
        // 这里只是为了 hasLiked 方法调用，实际 ServiceImpl 中通常会自己获取
        // 但 hasLiked 接口设计为了传入 userId，所以这里演示获取方式
        // 实际建议 Service 提供 hasLiked(videoId) 内部获取当前用户
        // 或者 Controller 注入 UserService 获取
        // 为保持简洁，这里假设 SecurityContextHolder 可用
        try {
            var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof com.teach.teach.security.SecurityUser) {
                return ((com.teach.teach.security.SecurityUser) auth.getPrincipal()).getUser().getId();
            }
        } catch (Exception e) {
            // ignore
        }
        return null;
    }

}
