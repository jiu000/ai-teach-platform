package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.common.RC;
import com.teach.teach.config.VideoMqConfig;
import com.teach.teach.dto.NotificationEventDTO;
import com.teach.teach.dto.VO.VideoStatisticsVO;
import com.teach.teach.dto.VideoDTO.*;
import com.teach.teach.dto.VO.VideoVO;
import com.teach.teach.entity.Subject;
import com.teach.teach.entity.User;
import com.teach.teach.entity.Video;
import com.teach.teach.entity.CourseEpisode;
import com.teach.teach.enums.VideoStatus;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.mapper.VideoMapper;
import com.teach.teach.mapper.CourseEpisodeMapper;
import com.teach.teach.security.SecurityUser;
import com.teach.teach.service.*;
import com.teach.teach.entity.OperationLog;
import com.teach.teach.utils.JsonUtil;
import jodd.time.TimeUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.swing.text.View;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collector;
import java.util.stream.Collectors;

/**
 * 视频资源服务实现类
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class VideoServiceImpl extends ServiceImpl<VideoMapper, Video> implements VideoService {

    private final UserService userService;
    private final SubjectService subjectService;
    private final OperationLogService operationLogService;
    private final CourseEpisodeMapper courseEpisodeMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final RedissonClient redissonClient;
    private final NotificationDispatchService notificationDispatchService;

    // --- Constants ---
    private static final String KEY_VIDEO_DETAIL = "video:detail:";
    private static final String KEY_VIDEO_VIEW = "video:view:";
    private static final String KEY_VIDEO_LIKE = "video:like:users:";
    private static final String KEY_VIDEO_LIKE_COUNT = "video:like:count:";
    private static final String KEY_VIDEO_COLLECT = "video:collect:users:";
    private static final String KEY_USER_LIKE = "user:like:videos:";
    private static final String KEY_USER_COLLECT = "user:collect:videos:";
    private static final String KEY_WATCH_PROGRESS = "user:watch:progress:";
    private static final String KEY_USER_HISTORY = "user:history:";
    private static final String KEY_HOT_RANK = "video:hot:rank";
    private static final String KEY_VIDEO_RELATED = "video:related:";
    private static final String LOCK_VIDEO_DETAIL = "lock:video:detail:";
    private static final String KEY_VIDEO_PAGE = "video:page:";

    private static final String QUEUE_VIDEO_TRANSCODE = "video.transcode.queue";
    private static final String QUEUE_VIDEO_PUBLISH = "video.publish.queue";
    private static final String QUEUE_VIDEO_INTERACTION = "video.interaction.queue";

    private static final String LOG_PREFIX = "【VideoServiceImpl】";

    Long getCurrentUserId(){
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if(auth!=null&&auth.getPrincipal() instanceof SecurityUser){
            return ((SecurityUser) auth.getPrincipal()).getUser().getId();
        }
        throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
    }

    private boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof SecurityUser) {
            return authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") ||
                            a.getAuthority().equals("ROLE_SUPER_ADMIN"));
        }
        return false;
    }

    /**
     * 创建视频
     *
     * @param dto
     * @return
     */
    @Override
    @Transactional
    public Long createVideo(VideoUploadDTO  dto) {
        Video video = new Video();
        BeanUtils.copyProperties(dto,video);
        video.setUploaderId(getCurrentUserId());
        video.setStatus(VideoStatus.PROCESSING); // PROCESSING
        video.setViewCount(0L);
        this.save(video);

        Map<String, Object> msg = new HashMap<>();
        msg.put("videoId", video.getId());
        msg.put("url", dto.getVideoUrl());
        rabbitTemplate.convertAndSend(VideoMqConfig.VIDEO_EXCHANGE, VideoMqConfig.ROUTING_KEY_TRANSCODE, msg);

        return video.getId();
    }

    /**
     * 更新视频
     *
     * @param dto
     */
    @Override
    @Transactional
    public void updateVideo(VideoUpdateDTO dto) {
        Video video = this.getById(dto.getId());
        if (video == null) throw new BusinessException("视频不存在");
        Long currentUserId = getCurrentUserId();
        if(!video.getUploaderId().equals(currentUserId)&&!isAdmin()){
            throw new BusinessException(RC.PERMISSION_DENIED.getCode(),"无权修改此视频");
        }
        BeanUtils.copyProperties(dto,video);

        this.updateById(video);

        redisTemplate.delete(KEY_VIDEO_DETAIL + video.getId());
        clearVideoPageCache();

    }

    /**
     * 删除视频
     *
     * @param videoId
     */
    @Override
    public void deleteVideo(Long videoId) {
        Video video = this.getById(videoId);
        if (video == null) return;
        Long currentUserId = getCurrentUserId();
        if(!video.getUploaderId().equals(currentUserId)&&!isAdmin()){
            throw new BusinessException(RC.PERMISSION_DENIED.getCode(),"您无权执行此操作");
        }
        this.removeById(video);
        // 清理缓存
        redisTemplate.delete(KEY_VIDEO_DETAIL + videoId);
        redisTemplate.opsForZSet().remove(KEY_HOT_RANK, videoId);
        clearVideoPageCache();

    }

    /**
     * 审核视频
     *
     * @param dto
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public void auditVideo(VideoAuditDTO dto) {
        if(!isAdmin()){
            throw new BusinessException(RC.PERMISSION_DENIED.getCode(),"您无权执行此操作");
        }
        Video video = this.getById(dto.videoId());
        if (video == null) {
            throw new BusinessException(RC.VIDEO_NOT_EXISTING);
        }
        
        VideoStatus oldStatus = video.getStatus();
        String result;
        
        if(dto.pass()){
            video.setStatus(VideoStatus.PUBLISHED);
            result = "通过";
            rabbitTemplate.convertAndSend(VideoMqConfig.VIDEO_EXCHANGE, VideoMqConfig.ROUTING_KEY_PUBLISH, video.getId());
        }else {
            video.setStatus(VideoStatus.REJECTED);
            result = "拒绝";
        }
        this.updateById(video);
        redisTemplate.delete(KEY_VIDEO_DETAIL + video.getId());
        clearVideoPageCache();

        if(dto.pass()){
            notificationDispatchService.send(
                    NotificationEventDTO.builder()
                            .bizType("VIDEO_AUDIT")
                            .title("视频审核通过")
                            .content("你发布的视频《" + video.getTitle() + "》已审核通过，现已发布。")
                            .level("IMPORTANT")
                            .senderId(getCurrentUserId())
                            .targetType("USER")
                            .targetUserId(video.getUploaderId())
                            .bizId(video.getId())
                            .bizStatus("APPROVED")
                            .actionUrl("/teacher/videos")
                            .build()
            );
        } else {
            String reason = dto.reason() == null || dto.reason().isBlank() ? "无" : dto.reason();
            notificationDispatchService.send(
                    NotificationEventDTO.builder()
                            .bizType("VIDEO_AUDIT")
                            .title("视频审核未通过")
                            .content("你发布的视频《" + video.getTitle() + "》未通过审核，原因：" + reason)
                            .level("IMPORTANT")
                            .senderId(getCurrentUserId())
                            .targetType("USER")
                            .targetUserId(video.getUploaderId())
                            .bizId(video.getId())
                            .bizStatus("REJECTED")
                            .actionUrl("/teacher/videos")
                            .build()
            );
        }


        // 记录操作日志
        try {
            OperationLog log = new OperationLog();
            log.setUserId(getCurrentUserId());
            log.setOperationType("AUDIT_VIDEO");
            log.setOperationTarget("video:" + video.getId());
            log.setOperationDetail(String.format("审核视频: %s, 结果: %s, 原因: %s, 原状态: %s",
                    video.getTitle(), result, dto.reason() != null ? dto.reason() : "无", oldStatus));
            operationLogService.save(log);
        } catch (Exception e) {
            log.error("{}记录审核日志失败", LOG_PREFIX, e);
        }

    }

    /**
     * 获取视频详情
     *
     * @param videoId
     */
    @Override
    public VideoVO getVideoDetail(Long videoId) {
        //1.查缓存
        String cacheKey = KEY_VIDEO_DETAIL + videoId;

        VideoVO vo = (VideoVO) redisTemplate.opsForValue().get(cacheKey);
        if (vo != null) {
            log.info("{}从缓存中获取视频详情成功",LOG_PREFIX);
            fillRealTimeData(vo);
            return vo;
        }
        log.info("{}从缓存中获取视频详情失败",LOG_PREFIX);

        // 2. 缓存击穿保护
        RLock lock = redissonClient.getLock(LOCK_VIDEO_DETAIL + videoId);
        try {
            if (lock.tryLock(5, 10, TimeUnit.SECONDS)) {
                // Double Check
                vo = (VideoVO) redisTemplate.opsForValue().get(cacheKey);
                if (vo != null) {
                    fillRealTimeData(vo);
                    return vo;
                }

                // 查库
                Video video = this.getById(videoId);
                if (video == null) {
                    // 缓存空对象防止穿透
                    redisTemplate.opsForValue().set(cacheKey, new VideoVO(), 5, TimeUnit.MINUTES);
                    throw new BusinessException("视频不存在");
                }

                vo = convertToVO(video);
                // 写入缓存 (1小时 + 随机)
                long ttl = 3600 + new Random().nextInt(600);
                redisTemplate.opsForValue().set(cacheKey, vo, ttl, TimeUnit.SECONDS);

                log.info("{}从数据库中获取视频详情成功",LOG_PREFIX);
                fillRealTimeData(vo);
                return vo;
            } else {
                throw new BusinessException(RC.SYSTEM_ERROR);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(RC.SYSTEM_ERROR);
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    private void fillRealTimeData(VideoVO vo) {
        if (vo.getId() == null) return;

        // 从 Redis 获取实时播放量
        Object viewCount = redisTemplate.opsForValue().get(KEY_VIDEO_VIEW + vo.getId());
        if (viewCount != null) {
            vo.setViewCount(Long.valueOf(viewCount.toString()));
        }

        // 填充点赞数
        Object likeCount = redisTemplate.opsForValue().get(KEY_VIDEO_LIKE_COUNT + vo.getId());
        if (likeCount != null) {
            // vo.setLikeCount(...) // 假设 VideoVO 有此字段
        }
    }


    /**
     * 分页查询视频（公开查询走Redis缓存）
     *
     * @param page
     * @param dto
     */
    @Override
    public IPage<VideoVO> listVideoPage(Page<Video> page, VideoQueryDTO dto) {
        // 仅对前台公开查询使用缓存：无uploaderId、非管理员视角
        boolean cacheable = dto.uploaderId() == null && !isAdmin();

        if (cacheable) {
            String cacheKey = KEY_VIDEO_PAGE
                    + page.getCurrent() + ":" + page.getSize()
                    + ":s:" + (dto.subjectId() != null ? dto.subjectId() : "all")
                    + ":k:" + (StringUtils.hasText(dto.keyword()) ? dto.keyword().hashCode() : "none");
            try {
                String json = (String) redisTemplate.opsForValue().get(cacheKey);
                if (json != null) {
                    log.info("{}从缓存获取视频分页成功, key={}", LOG_PREFIX, cacheKey);
                    return JsonUtil.parseParametricObject(json,
                            Page.class, VideoVO.class);
                }
            } catch (Exception e) {
                log.warn("{}读取视频分页缓存失败: {}", LOG_PREFIX, e.getMessage());
            }

            IPage<VideoVO> result = doListVideoPage(page, dto);

            try {
                long ttl = 300 + new Random().nextInt(60);
                redisTemplate.opsForValue().set(cacheKey, JsonUtil.toJSONString(result), ttl, TimeUnit.SECONDS);
            } catch (Exception e) {
                log.warn("{}写入视频分页缓存失败: {}", LOG_PREFIX, e.getMessage());
            }
            return result;
        }

        return doListVideoPage(page, dto);
    }

    private IPage<VideoVO> doListVideoPage(Page<Video> page, VideoQueryDTO dto) {
        LambdaQueryWrapper<Video> queryWrapper = new LambdaQueryWrapper<>();

        // Status filtering logic
        if (dto.status() != null) {
            if (isAdmin()) {
                queryWrapper.eq(Video::getStatus, dto.status());
            } else {
                queryWrapper.eq(Video::getStatus, VideoStatus.PUBLISHED);
            }
        } else {
             queryWrapper.eq(Video::getStatus, VideoStatus.PUBLISHED);
        }

        if(dto.subjectId()!=null){
            queryWrapper.eq(Video::getSubjectId, dto.subjectId());
        }
        if(dto.uploaderId()!=null){
            queryWrapper.eq(Video::getUploaderId, dto.uploaderId());
        }
        if(StringUtils.hasText(dto.keyword())){
            queryWrapper.and(w->w.like(Video::getTitle, dto.keyword())
                    .or()
                    .like(Video::getDescription, dto.keyword()));
        }
        // 排除课程集数中的视频，课程视频只能在课程中观看
        queryWrapper.notInSql(Video::getId, "SELECT video_id FROM course_episode");
        queryWrapper.orderByDesc(Video::getCreatedAt);
        Page<Video> videoPage = this.page(page, queryWrapper);
        List<VideoVO> vos = videoPage.getRecords().stream().map(this::convertToVO).collect(Collectors.toList());
        IPage<VideoVO> result = new Page<>(page.getCurrent(), page.getSize(), videoPage.getTotal());
        result.setRecords(vos);

        return result;
    }

    /**
     * 增加视频浏览量
     *
     * @param videoId
     */
    @Override
    public void incrementViewCount(Long videoId) {
        redisTemplate.opsForValue().increment(KEY_VIDEO_VIEW + videoId);
        // 记录日榜
        String today = LocalDate.now().toString();
        redisTemplate.opsForHash().increment("video:daily:view:" + today, videoId.toString(), 1);
    }

    /**
     * 为该视频点赞
     *
     * @param videoId
     */
    @Override
    public void likeVideo(Long videoId) {
        Long userId = getCurrentUserId();
        // Redis Set 去重
        Long result = redisTemplate.opsForSet().add(KEY_VIDEO_LIKE + videoId, userId);
        if (result != null && result > 0) {
            redisTemplate.opsForSet().add(KEY_USER_LIKE + userId, videoId);
            redisTemplate.opsForValue().increment(KEY_VIDEO_LIKE_COUNT + videoId);
            redisTemplate.opsForZSet().incrementScore(KEY_HOT_RANK, videoId, 2.0); // 热度+2

            // 异步落库
            sendInteractionMsg(videoId, userId, "LIKE");
        }
    }

    /**
     * 不感兴趣该视频
     *
     * @param videoId
     */
    @Override
    public void unlikeVideo(Long videoId) {
        Long currentUserId = getCurrentUserId();
        Long remove = redisTemplate.opsForSet().remove(KEY_VIDEO_LIKE + videoId, currentUserId);
        if(remove!=null&&remove>0){
            redisTemplate.opsForSet().remove(KEY_USER_LIKE+ currentUserId,videoId);
            redisTemplate.opsForValue().decrement(KEY_VIDEO_LIKE_COUNT + videoId);
            redisTemplate.opsForZSet().incrementScore(KEY_HOT_RANK, videoId, -2.0);

            sendInteractionMsg(videoId, currentUserId, "UNLIKE");
        }
    }

    /**
     * 判断是否喜欢该视频
     *
     * @param videoId
     * @param userId
     */
    @Override
    public boolean hasLiked(Long videoId, Long userId) {
        return Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(KEY_VIDEO_LIKE + videoId, userId));
    }

    /**
     * 收藏该视频
     *
     * @param videoId
     */
    @Override
    public void collectVideo(Long videoId) {
        Long currentUserId = getCurrentUserId();
        Long add = redisTemplate.opsForSet().add(KEY_VIDEO_COLLECT + videoId, currentUserId);
        if(add!=null &&add>0){
            redisTemplate.opsForSet().add(KEY_USER_COLLECT + currentUserId,videoId);
            redisTemplate.opsForZSet().incrementScore(KEY_HOT_RANK,videoId,5.0);
            sendInteractionMsg(videoId,currentUserId,"COLLECT");
        }
    }

    /**
     * 取消收藏
     *
     * @param videoId
     */
    @Override
    public void cancelCollectVideo(Long videoId) {
        Long currentUserId = getCurrentUserId();
        Long remove = redisTemplate.opsForSet().remove(KEY_VIDEO_COLLECT + videoId, currentUserId);
        if(remove!=null&&remove>0){
            redisTemplate.opsForSet().remove(KEY_USER_COLLECT + currentUserId,videoId);
            redisTemplate.opsForZSet().incrementScore(KEY_HOT_RANK, videoId, -5.0);
            sendInteractionMsg(videoId,currentUserId,"CANCEL_COLLECT");
        }
    }

    /**
     * 播放进程
     *
     * @param dto
     */
    @Override
    public void recordWatchProgress(WatchProgressDTO dto) {
        Long currentUserId = getCurrentUserId();
        String key = KEY_WATCH_PROGRESS + currentUserId;
        redisTemplate.opsForHash().put(key,dto.videoId().toString(),dto.progressSeconds());
        redisTemplate.expire(key,30,TimeUnit.DAYS);
        // 记录历史 (List)
        String historyKey = KEY_USER_HISTORY + currentUserId;
        redisTemplate.opsForList().remove(historyKey, 0, dto.videoId()); // 移除旧的
        redisTemplate.opsForList().leftPush(historyKey, dto.videoId()); // 插入头部
        redisTemplate.opsForList().trim(historyKey, 0, 99); // 保留最近100条
    }

    /**
     * @param videoId
     */
    @Override
    public Integer getLastWatchProgress(Long videoId) {
        Long currentUserId = getCurrentUserId();
        Object val = redisTemplate.opsForHash().get(KEY_WATCH_PROGRESS + currentUserId, videoId.toString());
        return val != null ? (Integer) val : 0;
    }

    /**
     * 获取用户观看历史
     *
     * @param page
     */
    @Override
    public IPage<VideoVO> getUserWatchHistory(Page<Video> page) {
        Long userId = getCurrentUserId();
        String historyKey = KEY_USER_HISTORY + userId;
        long start = (page.getCurrent() - 1) * page.getSize();
        long end = start + page.getSize() - 1;
        List<Object> videoIdsObj = redisTemplate.opsForList().range(historyKey, start, end);
        if(videoIdsObj==null||videoIdsObj.isEmpty()){
            return new Page<>();
        }

        List<Long> videoIds = videoIdsObj.stream()
                .map(id->Long.valueOf(id.toString()))
                .collect(Collectors.toList());

        List<Video> videos = this.listByIds(videoIds);

        Map<Long, Video> videoMap = videos.stream().collect(Collectors.toMap(Video::getId, v -> v));
        List<VideoVO> vos = videoIds.stream().map(videoMap::get)
                .filter(Objects::nonNull)
                .map(this::convertToVO)
                .collect(Collectors.toList());
        IPage<VideoVO> result = new Page<>(page.getCurrent(), page.getSize());
        result.setRecords(vos);
        result.setTotal(redisTemplate.opsForList().size(historyKey));

        return result;
    }

    /***
     * 获取热门视频
     * @param limit
     */
    @Override
    public List<VideoVO> getHotVideos(int limit) {
        Set<Object> ids = redisTemplate.opsForZSet().reverseRange(KEY_HOT_RANK, 0, limit - 1);
        if(ids==null||ids.isEmpty()){
            return this.list(new LambdaQueryWrapper<Video>()
                    .eq(Video::getStatus, VideoStatus.PUBLISHED)
                    .notInSql(Video::getId, "SELECT video_id FROM course_episode")
                    .orderByDesc(Video::getViewCount)
                    .last("LIMIT "+ limit))
                    .stream().map(this::convertToVO).collect(Collectors.toList());
        }
        List<Long> videoIds = ids.stream().map(id->Long.valueOf(id.toString())).collect(Collectors.toList());
        List<Video> videos = this.listByIds(videoIds);
        Map<Long,Video> map = videos.stream().collect(Collectors.toMap(Video::getId,v->v));
        return videoIds.stream()
                .map(map::get)
                .filter(Objects::nonNull)
                .filter(v -> v.getStatus() == VideoStatus.PUBLISHED)
                .filter(v -> !isCourseEpisode(v.getId()))
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }

    /**
     * 获取有关的视频
     *
     * @param videoId
     */
    @Override
    public List<VideoVO> getRelatedVideos(Long videoId) {
        String cacheKey = KEY_VIDEO_RELATED + videoId;
        List<VideoVO> cached = (List<VideoVO>) redisTemplate.opsForValue().get(cacheKey);

        if(cached!=null){
            log.info("{}缓存查询相关视频成功",LOG_PREFIX);
            return cached;
        }

        Video current = this.getById(videoId);
        if(current==null){
            return Collections.emptyList();
        }
        List<Video> related = this.list(new LambdaQueryWrapper<Video>()
                .eq(Video::getSubjectId, current.getSubjectId())
                .eq(Video::getStatus, VideoStatus.PUBLISHED)
                .ne(Video::getId, videoId)
                .notInSql(Video::getId, "SELECT video_id FROM course_episode")
                .orderByDesc(Video::getViewCount)
                .last("LIMIT 10")
        );
        log.info("{}缓存查询相关视频失败，查询数据库",LOG_PREFIX);
        List<VideoVO> vos = related.stream().map(this::convertToVO).collect(Collectors.toList());
        redisTemplate.opsForValue().set(cacheKey,vos,1,TimeUnit.DAYS);
        return vos;
    }

    /**
     * @param videoId
     */
    @Override
    public VideoStatisticsVO getVideoStatistics(Long videoId) {
        Long views = 0L;
        Object viewObj = redisTemplate.opsForValue().get(KEY_VIDEO_VIEW + videoId);
        if (viewObj != null) views = Long.valueOf(viewObj.toString());

        Long likes = 0L;
        Object likeObj = redisTemplate.opsForValue().get(KEY_VIDEO_LIKE_COUNT + videoId);
        if (likeObj != null) likes = Long.valueOf(likeObj.toString());

        Long collects = redisTemplate.opsForSet().size(KEY_VIDEO_COLLECT + videoId);

        return VideoStatisticsVO.builder()
                .videoId(videoId)
                .viewCount(views)
                .likeCount(likes)
                .collectCount(collects)
                .commentCount(0L) // 需要注入 CommentService 查询
                .build();
    }

    private void clearVideoPageCache() {
        try {
            Set<String> keys = redisTemplate.keys(KEY_VIDEO_PAGE + "*");
            if (keys != null && !keys.isEmpty()) redisTemplate.delete(keys);
        } catch (Exception e) {
            log.warn("{}清除视频分页缓存失败: {}", LOG_PREFIX, e.getMessage());
        }
    }

    private VideoVO convertToVO(Video video) {
        String uploaderName = "Unknown";
        if (video.getUploaderId() != null) {
            try {
                User user = userService.getById(video.getUploaderId());
                if (user != null) uploaderName = StringUtils.hasText(user.getRealName()) ? user.getRealName() : user.getUsername();
            } catch (Exception ignored) {}
        }

        String subjectName = "Unknown";
        if (video.getSubjectId() != null) {
            try {
                Subject subject = subjectService.getById(video.getSubjectId());
                if (subject != null) subjectName = subject.getSubjectName();
            } catch (Exception ignored) {}
        }

        return new VideoVO(
                video.getId(),
                video.getTitle(),
                video.getDescription(),
                video.getVideoUrl(),
                video.getCoverUrl(),
                uploaderName,
                subjectName,
                video.getViewCount(),
                video.getDuration(),
                video.getStatus(),
                video.getCreatedAt()
        );
    }

    private void sendInteractionMsg(Long videoId, Long userId, String type) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("videoId", videoId);
        msg.put("userId", userId);
        msg.put("type", type);
        msg.put("time", System.currentTimeMillis());
        rabbitTemplate.convertAndSend(QUEUE_VIDEO_INTERACTION, msg);
    }

    /**
     * 判断视频是否属于课程集数
     */
    private boolean isCourseEpisode(Long videoId) {
        return courseEpisodeMapper.selectCount(
                new LambdaQueryWrapper<CourseEpisode>()
                        .eq(CourseEpisode::getVideoId, videoId)
        ) > 0;
    }

    /**
     * 批量为缺少封面的视频发送封面提取任务
     */
    @Override
    public int batchExtractCovers() {
        List<Video> videos = this.lambdaQuery()
                .and(w -> w.isNull(Video::getCoverUrl).or().eq(Video::getCoverUrl, ""))
                .isNotNull(Video::getVideoUrl)
                .list();

        int count = 0;
        for (Video video : videos) {
            if (!StringUtils.hasText(video.getVideoUrl())) continue;
            Map<String, Object> msg = new HashMap<>();
            msg.put("videoId", video.getId());
            msg.put("url", video.getVideoUrl());
            rabbitTemplate.convertAndSend(VideoMqConfig.VIDEO_EXCHANGE, VideoMqConfig.ROUTING_KEY_TRANSCODE, msg);
            count++;
        }
        log.info("{} 批量封面提取：已发送 {} 个任务", LOG_PREFIX, count);
        return count;
    }
}
