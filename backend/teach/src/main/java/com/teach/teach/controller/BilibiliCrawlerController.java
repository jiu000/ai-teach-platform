package com.teach.teach.controller;

import com.teach.teach.common.R;
import com.teach.teach.common.RC;
import com.teach.teach.dto.BilibiliDTO.*;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.security.SecurityUser;
import com.teach.teach.service.BilibiliCrawlerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/bilibili")
@RequiredArgsConstructor
@Tag(name = "Bilibili爬虫", description = "Bilibili视频合集爬取与导入")
public class BilibiliCrawlerController {

    private final BilibiliCrawlerService crawlerService;

    @PostMapping("/list")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "获取视频列表", description = "获取Bilibili合集的视频列表信息")
    public R<BilibiliListResponse> listVideos(@Valid @RequestBody BilibiliListRequest request) {
        log.info("[BilibiliCrawler] 获取视频列表, URL: {}", request.url());
        BilibiliListResponse response = crawlerService.listVideos(request.url());
        if (Boolean.TRUE.equals(response.getSuccess())) {
            return R.success(response);
        }
        return R.error("获取视频列表失败: " + response.getError());
    }

    @PostMapping("/import")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "批量导入视频", description = "从Bilibili合集批量下载视频并导入为课程集数")
    public R<String> batchImport(@Valid @RequestBody BilibiliBatchImportRequest request) {
        Long userId = getCurrentUserId();
        log.info("[BilibiliCrawler] 批量导入, 课程ID: {}, 视频数: {}", request.courseId(), request.videoIndexes().size());
        String taskId = crawlerService.batchImport(
                request.courseId(), request.url(),
                request.videoIndexes(), request.videoTitles(), userId);
        return R.success("导入任务已启动", taskId);
    }

    @GetMapping("/progress/{taskId}")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "查询导入进度", description = "查询批量导入任务的进度")
    public R<CrawlTaskProgress> getProgress(@PathVariable String taskId) {
        CrawlTaskProgress progress = crawlerService.getProgress(taskId);
        return R.success(progress);
    }

    @PostMapping("/cancel/{taskId}")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "取消导入任务", description = "取消正在进行的批量导入任务")
    public R<Void> cancelTask(@PathVariable String taskId) {
        log.info("[BilibiliCrawler] 取消任务: {}", taskId);
        crawlerService.cancelTask(taskId);
        return R.success("任务已取消", null);
    }

    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof SecurityUser) {
            SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();
            return securityUser.getUser().getId();
        }
        throw new BusinessException(RC.USER_NOT_LOGIN);
    }
}
