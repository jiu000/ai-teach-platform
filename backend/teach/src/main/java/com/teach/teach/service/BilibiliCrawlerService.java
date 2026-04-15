package com.teach.teach.service;

import com.teach.teach.dto.BilibiliDTO.*;

/**
 * Bilibili 爬虫服务接口
 */
public interface BilibiliCrawlerService {

    /**
     * 获取 Bilibili 合集视频列表
     */
    BilibiliListResponse listVideos(String url);

    /**
     * 批量导入视频到课程（异步）
     * @return taskId
     */
    String batchImport(Long courseId, String url, java.util.List<Integer> videoIndexes,
                       java.util.List<String> videoTitles, Long operatorId);

    /**
     * 查询导入进度
     */
    CrawlTaskProgress getProgress(String taskId);

    /**
     * 取消导入任务
     */
    void cancelTask(String taskId);

    /**
     * 异步执行批量导入（内部方法，通过代理调用以确保 @Async 生效）
     */
    void asyncImport(String taskId, Long courseId, String url,
                     java.util.List<Integer> videoIndexes,
                     java.util.List<String> videoTitles, Long operatorId);
}
