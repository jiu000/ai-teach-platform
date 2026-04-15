package com.teach.teach.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.teach.teach.dto.VO.VideoStatisticsVO;
import com.teach.teach.dto.VideoDTO.*;
import com.teach.teach.dto.VO.VideoVO;
import com.teach.teach.entity.Video;

import java.util.List;

/**
 * 视频资源服务接口
 */
public interface VideoService extends IService<Video> {

    /**
     * 创建视频
     * @param dto
     * @return
     */
    Long createVideo(VideoUploadDTO  dto);

    /**
     * 更新视频
     * @param dto
     */
    void updateVideo(VideoUpdateDTO dto);


    /**
     * 删除视频
     */
    void deleteVideo(Long videoId);

    /**
     * 审核视频
     */
    void auditVideo(VideoAuditDTO dto);

    /**
     * 获取视频详情
     */
    VideoVO getVideoDetail(Long videoId);

    /**
     * 分页查询视频
     */
    IPage<VideoVO> listVideoPage(Page<Video> page,VideoQueryDTO dto);

    /**
     * 增加视频浏览量
     */
    void incrementViewCount(Long videoId);

    /**
     * 为该视频点赞
     */
    void likeVideo(Long videoId);

    /**
     * 不感兴趣该视频
     */
    void unlikeVideo(Long videoId);
    /**
     * 判断是否喜欢该视频
     */
    boolean hasLiked(Long videoId,Long userId);

    /**
     * 收藏该视频
     */
    void collectVideo(Long videoId);

    /**
     * 取消收藏
     */
    void cancelCollectVideo(Long videoId);

    /**
     * 播放进程
     * @param dto
     */
    void recordWatchProgress(WatchProgressDTO dto);


    /**
     *
     */
    Integer getLastWatchProgress(Long videoId);

    /**
     * 获取用户观看历史
     */
    IPage<VideoVO> getUserWatchHistory(Page<Video> page);

    /***
     * 获取热门视频
     */
    List<VideoVO> getHotVideos(int limit);

    /**
     * 获取有关的视频
     */
    List<VideoVO> getRelatedVideos(Long videoId);

    /**
     *
     */
    VideoStatisticsVO getVideoStatistics(Long videoId);

    /**
     * 批量为缺少封面的视频发送封面提取任务
     * @return 发送的任务数量
     */
    int batchExtractCovers();

}
