package com.teach.teach.task;

import com.teach.teach.service.VideoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class VideoScheduledTasks {
    private final RedisTemplate<String, Object> redisTemplate;
    private final VideoService videoService;

    // 每5分钟同步播放量
    @Scheduled(cron = "0 0/5 * * * ?")
    public void syncViewCounts() {
        log.info("开始同步视频播放量...");
        ScanOptions options = ScanOptions.scanOptions().match("video:view:*").count(100).build();
        try (Cursor<byte[]> cursor = redisTemplate.getConnectionFactory().getConnection().scan(options)) {
            while (cursor.hasNext()) {
                String key = new String(cursor.next());
                Long videoId = Long.valueOf(key.replace("video:view:", ""));
                Object val = redisTemplate.opsForValue().get(key);
                if (val != null) {
                    Long views = Long.valueOf(val.toString());
                    // 批量更新或逐个更新
//                    videoService.updateViewCount(videoId, views); // Changed from videoService.updateViewCount(videoId, views);
                }
            }
        }
        log.info("同步完成");
    }

    // 每小时重构热门榜单
    @Scheduled(cron = "0 0 0/1 * * ?")
    public void rebuildHotRank() {
        log.info("开始重构热门榜单...");
        // 逻辑：查询近期视频，计算得分，ZADD 覆盖
    }
}
