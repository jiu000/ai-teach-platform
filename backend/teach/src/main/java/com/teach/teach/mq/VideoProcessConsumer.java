package com.teach.teach.mq;

import com.teach.teach.config.VideoMqConfig;
import com.teach.teach.entity.Video;
import com.teach.teach.enums.VideoStatus;
import com.teach.teach.service.VideoService;
import com.teach.teach.utils.CosUtil;
import com.teach.teach.utils.VideoFrameExtractor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Map;

/**
 * 视频处理消费者 - 监听转码队列，自动提取封面并更新状态
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class VideoProcessConsumer {

    private static final String LOG_PREFIX = "【VideoProcessConsumer】";
    private static final String KEY_VIDEO_DETAIL = "video:detail:";

    private final VideoService videoService;
    private final VideoFrameExtractor videoFrameExtractor;
    private final CosUtil cosUtil;
    private final RedisTemplate<String, Object> redisTemplate;

    @RabbitListener(queues = VideoMqConfig.QUEUE_VIDEO_TRANSCODE)
    public void processVideo(Map<String, Object> msg) {
        Long videoId = null;
        try {
            videoId = Long.valueOf(msg.get("videoId").toString());
            String videoUrl = (String) msg.get("url");
            log.info("{} 开始处理视频, ID: {}, URL: {}", LOG_PREFIX, videoId, videoUrl);

            Video video = videoService.getById(videoId);
            if (video == null) {
                log.warn("{} 视频不存在, ID: {}", LOG_PREFIX, videoId);
                return;
            }

            // 如果没有封面，提取视频第一帧作为封面
            if (!StringUtils.hasText(video.getCoverUrl())) {
                byte[] frameData = videoFrameExtractor.extractFirstFrame(videoUrl);
                if (frameData != null) {
                    String coverUrl = cosUtil.uploadBytes(frameData, "cover/video/", "jpg");
                    video.setCoverUrl(coverUrl);
                    log.info("{} 视频封面已自动生成, ID: {}, coverUrl: {}", LOG_PREFIX, videoId, coverUrl);
                } else {
                    log.warn("{} 视频帧提取失败，跳过封面生成, ID: {}", LOG_PREFIX, videoId);
                }
            }

            // 更新视频状态为已发布
            video.setStatus(VideoStatus.PUBLISHED);
            videoService.updateById(video);

            // 清除缓存
            redisTemplate.delete(KEY_VIDEO_DETAIL + videoId);

            log.info("{} 视频处理完成, ID: {}", LOG_PREFIX, videoId);
        } catch (Exception e) {
            log.error("{} 视频处理失败, ID: {}", LOG_PREFIX, videoId, e);
        }
    }
}
