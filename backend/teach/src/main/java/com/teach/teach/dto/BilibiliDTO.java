package com.teach.teach.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * Bilibili 爬虫相关 DTO
 */
public class BilibiliDTO {

    /**
     * 获取视频列表请求
     */
    public record BilibiliListRequest(
            @NotBlank(message = "URL不能为空") String url
    ) {}

    /**
     * 视频信息
     */
    @Data
    public static class BilibiliVideoInfo {
        private Integer index;
        private String title;
        private Integer duration;
        private String url;
    }

    /**
     * 视频列表响应
     */
    @Data
    public static class BilibiliListResponse {
        private Boolean success;
        private Integer total;
        private List<BilibiliVideoInfo> videos;
        private String error;
    }

    /**
     * 批量导入请求
     */
    public record BilibiliBatchImportRequest(
            @NotNull(message = "课程ID不能为空") Long courseId,
            @NotBlank(message = "URL不能为空") String url,
            @NotNull(message = "视频索引不能为空") List<Integer> videoIndexes,
            List<String> videoTitles
    ) {}

    /**
     * 爬取任务进度
     */
    @Data
    public static class CrawlTaskProgress {
        private String taskId;
        private Integer total;
        private Integer completed;
        private Integer failed;
        private String currentTitle;
        private String status; // RUNNING, COMPLETED, FAILED
        private String errorMessage;
    }
}
