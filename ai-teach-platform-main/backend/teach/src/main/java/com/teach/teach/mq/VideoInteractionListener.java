package com.teach.teach.mq;

import com.teach.teach.config.VideoMqConfig;
import com.teach.teach.entity.UserVideoInteraction;
import com.teach.teach.mapper.UserVideoInteractionMapper;
import com.teach.teach.mapper.VideoMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

@Component
@Slf4j
@RequiredArgsConstructor
public class VideoInteractionListener {

    private final UserVideoInteractionMapper interactionMapper;
    private final VideoMapper videoMapper;
    
    // 统计计数器
    private final AtomicLong processedCount = new AtomicLong(0);
    private final AtomicLong errorCount = new AtomicLong(0);

    @RabbitListener(queues = VideoMqConfig.QUEUE_VIDEO_INTERACTION)
    @Transactional
    public void handleInteraction(Map<String, Object> msg) {
        long startTime = System.currentTimeMillis();
        String messageId = null;
        
        try {
            // 提取消息基本信息
            Long videoId = Long.valueOf(msg.get("videoId").toString());
            Long userId = Long.valueOf(msg.get("userId").toString());
            String type = msg.get("type").toString();
            Long timestamp = Long.valueOf(msg.get("time").toString());
            messageId = videoId + "-" + userId + "-" + type;
            
            log.info("[{}] 开始处理视频交互: videoId={}, userId={}, type={}, timestamp={}", 
                    messageId, videoId, userId, type, timestamp);

            // 参数验证
            if (videoId <= 0 || userId <= 0) {
                log.warn("[{}] 无效的参数: videoId={}, userId={}", messageId, videoId, userId);
                errorCount.incrementAndGet();
                return;
            }

            // 根据交互类型执行不同的操作
            switch (type) {
                case "LIKE":
                    handleLike(videoId, userId, messageId);
                    break;
                case "UNLIKE":
                    handleUnlike(videoId, userId, messageId);
                    break;
                case "COLLECT":
                    handleCollect(videoId, userId, messageId);
                    break;
                case "CANCEL_COLLECT":
                    handleCancelCollect(videoId, userId, messageId);
                    break;
                default:
                    log.warn("[{}] 未知的交互类型: {}", messageId, type);
                    errorCount.incrementAndGet();
                    return;
            }

            long processTime = System.currentTimeMillis() - startTime;
            long totalCount = processedCount.incrementAndGet();
            
            log.info("[{}] 视频交互处理完成: videoId={}, userId={}, type={}, 耗时={}ms, 总处理数={}", 
                    messageId, videoId, userId, type, processTime, totalCount);

        } catch (NumberFormatException e) {
            log.error("[{}] 消息格式错误，无法解析数字参数: {}", messageId, msg, e);
            errorCount.incrementAndGet();
        } catch (Exception e) {
            log.error("[{}] 处理交互消息失败: msg={}", messageId, msg, e);
            errorCount.incrementAndGet();
            // 注意：这里不应该抛出异常，否则会导致消息重回队列
            // 可以考虑发送到死信队列进行后续处理
        }
    }

    /**
     * 处理点赞操作
     */
    private void handleLike(Long videoId, Long userId, String traceId) {
        try {
            // 检查是否已存在点赞记录
            UserVideoInteraction existing = interactionMapper.selectByUserAndVideo(userId, videoId, "LIKE");
            if (existing == null) {
                // 创建新的点赞记录
                UserVideoInteraction interaction = new UserVideoInteraction();
                interaction.setUserId(userId);
                interaction.setVideoId(videoId);
                interaction.setInteractionType("LIKE");
                interaction.setCreatedAt(LocalDateTime.now());
                interaction.setUpdatedAt(LocalDateTime.now());
                
                interactionMapper.insert(interaction);
                log.debug("[{}] 新增点赞记录: userId={}, videoId={}", traceId, userId, videoId);
            } else {
                log.debug("[{}] 点赞记录已存在，无需重复创建: userId={}, videoId={}", traceId, userId, videoId);
            }
        } catch (Exception e) {
            log.error("[{}] 处理点赞操作失败: userId={}, videoId={}", traceId, userId, videoId, e);
            throw e; // 重新抛出以便事务回滚
        }
    }

    /**
     * 处理取消点赞操作
     */
    private void handleUnlike(Long videoId, Long userId, String traceId) {
        try {
            // 软删除点赞记录
            int affectedRows = interactionMapper.softDeleteByUserAndVideo(userId, videoId, "LIKE");
            if (affectedRows > 0) {
                log.debug("[{}] 取消点赞成功: userId={}, videoId={}", traceId, userId, videoId);
            } else {
                log.debug("[{}] 未找到点赞记录或已取消: userId={}, videoId={}", traceId, userId, videoId);
            }
        } catch (Exception e) {
            log.error("[{}] 处理取消点赞操作失败: userId={}, videoId={}", traceId, userId, videoId, e);
            throw e;
        }
    }

    /**
     * 处理收藏操作
     */
    private void handleCollect(Long videoId, Long userId, String traceId) {
        try {
            // 检查是否已存在收藏记录
            UserVideoInteraction existing = interactionMapper.selectByUserAndVideo(userId, videoId, "COLLECT");
            if (existing == null) {
                // 创建新的收藏记录
                UserVideoInteraction interaction = new UserVideoInteraction();
                interaction.setUserId(userId);
                interaction.setVideoId(videoId);
                interaction.setInteractionType("COLLECT");
                interaction.setCreatedAt(LocalDateTime.now());
                interaction.setUpdatedAt(LocalDateTime.now());
                
                interactionMapper.insert(interaction);
                log.debug("[{}] 新增收藏记录: userId={}, videoId={}", traceId, userId, videoId);
            } else {
                log.debug("[{}] 收藏记录已存在，无需重复创建: userId={}, videoId={}", traceId, userId, videoId);
            }
        } catch (Exception e) {
            log.error("[{}] 处理收藏操作失败: userId={}, videoId={}", traceId, userId, videoId, e);
            throw e;
        }
    }

    /**
     * 处理取消收藏操作
     */
    private void handleCancelCollect(Long videoId, Long userId, String traceId) {
        try {
            // 软删除收藏记录
            int affectedRows = interactionMapper.softDeleteByUserAndVideo(userId, videoId, "COLLECT");
            if (affectedRows > 0) {
                log.debug("[{}] 取消收藏成功: userId={}, videoId={}", traceId, userId, videoId);
            } else {
                log.debug("[{}] 未找到收藏记录或已取消: userId={}, videoId={}", traceId, userId, videoId);
            }
        } catch (Exception e) {
            log.error("[{}] 处理取消收藏操作失败: userId={}, videoId={}", traceId, userId, videoId, e);
            throw e;
        }
    }
    
    /**
     * 获取处理统计信息
     */
    public Map<String, Long> getStatistics() {
        return Map.of(
            "processedCount", processedCount.get(),
            "errorCount", errorCount.get(),
            "successRate", processedCount.get() > 0 ? 
                Math.round((double)(processedCount.get() - errorCount.get()) / processedCount.get() * 100) : 0
        );
    }
}