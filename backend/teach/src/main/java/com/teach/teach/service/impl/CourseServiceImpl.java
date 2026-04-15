package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.common.RC;
import com.teach.teach.config.VideoMqConfig;
import com.teach.teach.dto.CourseDTO;
import com.teach.teach.dto.VO.CourseEpisodeVO;
import com.teach.teach.dto.VO.CourseVO;
import com.teach.teach.entity.*;
import com.teach.teach.enums.CourseEnrollmentStatus;
import com.teach.teach.enums.CourseStatus;
import com.teach.teach.enums.VideoStatus;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.mapper.CourseMapper;
import com.teach.teach.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.teach.teach.dto.CourseDTO.*;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.concurrent.TimeUnit;


/**
 * 课程信息 Service 实现类
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class CourseServiceImpl extends ServiceImpl<CourseMapper, Course> implements CourseService {
    private static final String LOG_PREFIX = "[CourseServiceImpl] : ";

    private static final String KEY_COURSE_DETAIL = "course::detail:";
    private static final String LOCK_COURSE_DETAIL = "lock:course:detail";
    private static final String KEY_COURSE_EPISODES = "course::episodes:";
    private static final String KEY_COURSE_PAGE = "course::page:";

    private final UserService userService;
    private final CourseEpisodeService courseEpisodeService;
    private final SubjectService subjectService;
    private final VideoService videoService;
    private final RedisTemplate<String,Object> redisTemplate;
    private final RedissonClient redissonClient;
    private final CourseEnrollmentService courseEnrollmentService;
    private final RabbitTemplate rabbitTemplate;


    /**
     * 创建课程
     *
     * @param dto
     * @param teacherId
     */
    @Override
    @Transactional
    public CourseVO createCourse(CourseCreateDTO dto, Long teacherId) {
        boolean exists = lambdaQuery().eq(Course::getCourseCode, dto.courseCode())
                .exists();
        if(exists){
            throw new BusinessException(RC.COURSE_CODE_DUPLICATE);
        }

        //构建实体
        Course course = new Course();
        course.setCourseCode(dto.courseCode());
        course.setCourseName(dto.courseName());
        course.setDescription(dto.description());
        course.setSubject(dto.subject());
        course.setCoverImage(dto.coverImage());
        course.setTeacherId(teacherId);
        course.setStatus(CourseStatus.DRAFT);

        save(course);
        log.info("{} 教师 {} 创建课程: {}", LOG_PREFIX, teacherId, course.getId());

        CourseVO vo = convertToVO(course);
        setCourseCache(course.getId(),vo);
        return vo;
    }

    /**
     * 更新课程信息
     *
     * @param dto
     * @param operatorId
     */
    @Override
    @Transactional
    public CourseVO updateCourse(Long courseId,CourseUpdateDTO dto, Long operatorId) {
        Course course = getById(courseId);
        if(course==null){
            throw new BusinessException(RC.COURSE_NOT_FOUND);
        }
        checkCoursePermission(course,operatorId);

        Optional.ofNullable(dto.courseName())
                .filter(StringUtils::hasText)
                .ifPresent(course::setCourseName);
        Optional.ofNullable(dto.description())
                .ifPresent(course::setDescription);
        Optional.ofNullable(dto.subject())
                .filter(StringUtils::hasText)
                .ifPresent(course::setSubject);
        Optional.ofNullable(dto.coverImage())
                .ifPresent(course::setCoverImage);
        Optional.ofNullable(dto.status())
                .ifPresent(course::setStatus);

        updateById(course);
        log.info("{} 用户 {} 更新课程 {}", LOG_PREFIX, operatorId, courseId);

        // 清除缓存
        evictCourseCache(courseId);
        return convertToVO(course);
    }

    /**
     * 删除课程
     *
     * @param courseId
     * @param operatorId
     */
    @Override
    @Transactional
    public void deleteCourse(Long courseId, Long operatorId) {
        Course course = getById(courseId);
        if(course==null){
            throw new BusinessException(RC.COURSE_NOT_FOUND);
        }
        if(course.getStatus()==CourseStatus.PUBLISHED){
            throw new BusinessException(RC.COURSE_ALREADY_PUBLISHED);
        }
        removeById(courseId);
        evictCourseCache(courseId);
        log.info("{} 用户 {} 删除课程 {}", LOG_PREFIX, operatorId, courseId);

    }

    /**
     * 获取课程详情（带Redis缓存 + Redisson分布式锁防击穿）
     *
     * @param courseId
     */
    @Override
    public CourseVO getCourseDetail(Long courseId,Long operatorId) {
        // 1. 尝试读缓存（JSON字符串存取，避免多态反序列化问题）
        String cacheKey = KEY_COURSE_DETAIL + courseId;
        CourseVO cachedVO = null;
        try {
            Object cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached instanceof String json) {
                cachedVO = com.teach.teach.utils.JsonUtil.parseObject(json, CourseVO.class);
                if (cachedVO != null) {
                    log.info("{} 从缓存获取课程详情成功, courseId={}", LOG_PREFIX, courseId);
                }
            }
        } catch (Exception e) {
            log.warn("{} 读取课程缓存失败: {}", LOG_PREFIX, e.getMessage());
        }

        // 2. 缓存未命中 -> Redisson锁防击穿
        if (cachedVO == null) {
            RLock lock = redissonClient.getLock(LOCK_COURSE_DETAIL + ":" + courseId);
            try {
                if (lock.tryLock(5, 10, TimeUnit.SECONDS)) {
                    // Double Check
                    try {
                        Object cached2 = redisTemplate.opsForValue().get(cacheKey);
                        if (cached2 instanceof String json2) {
                            cachedVO = com.teach.teach.utils.JsonUtil.parseObject(json2, CourseVO.class);
                        }
                    } catch (Exception ignored) {}

                    if (cachedVO == null) {
                        Course course = getById(courseId);
                        if (course == null) {
                            throw new BusinessException(RC.COURSE_NOT_FOUND);
                        }
                        cachedVO = convertToVO(course);
                        setCourseCache(courseId, cachedVO);
                        log.info("{} 从数据库获取课程详情成功, courseId={}", LOG_PREFIX, courseId);
                    }
                } else {
                    throw new BusinessException(RC.COURSE_NOT_FOUND);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new BusinessException(RC.COURSE_NOT_FOUND);
            } finally {
                if (lock.isHeldByCurrentThread()) lock.unlock();
            }
        }

        // 3. 权限检查（不缓存权限结果，每次实时判断）
        Course course = getById(courseId);
        if (course == null) {
            throw new BusinessException(RC.COURSE_NOT_FOUND);
        }
        boolean hasAccess = checkCourseAccessPermission(course, operatorId);
        cachedVO.setAccessGranted(hasAccess);

        if (!hasAccess) {
            List<CourseEpisodeVO> episodeVOs = getEpisodes(courseId);
            episodeVOs.forEach(ep -> ep.setVideoUrl(null));
            cachedVO.setEpisodes(episodeVOs);
        }

        return cachedVO;
    }

    /**
     * 分页查询课程列表（公开查询走Redis缓存）
     *
     * @param query
     */
    @Override
    public IPage<CourseVO> pageCourses(CourseDTO.CourseQueryDTO query) {
        int pageNum = query.pageNum() != null ? query.pageNum() : 1;
        int pageSize = query.pageSize() != null ? query.pageSize() : 10;

        // 仅对前台公开查询使用缓存：无teacherId、状态为PUBLISHED
        boolean cacheable = query.teacherId() == null
                && query.status() == CourseStatus.PUBLISHED;

        if (cacheable) {
            String cacheKey = KEY_COURSE_PAGE
                    + pageNum + ":" + pageSize
                    + ":s:" + (StringUtils.hasText(query.subject()) ? query.subject().hashCode() : "all")
                    + ":k:" + (StringUtils.hasText(query.keyword()) ? query.keyword().hashCode() : "none");
            try {
                Object cached = redisTemplate.opsForValue().get(cacheKey);
                if (cached instanceof String json) {
                    log.info("{} 从缓存获取课程分页成功, key={}", LOG_PREFIX, cacheKey);
                    return com.teach.teach.utils.JsonUtil.parseParametricObject(json,
                            Page.class, CourseVO.class);
                }
            } catch (Exception e) {
                log.warn("{} 读取课程分页缓存失败: {}", LOG_PREFIX, e.getMessage());
            }

            IPage<CourseVO> result = doPageCourses(pageNum, pageSize, query);

            try {
                long ttl = 300 + new Random().nextInt(60);
                redisTemplate.opsForValue().set(cacheKey,
                        com.teach.teach.utils.JsonUtil.toJSONString(result), ttl, TimeUnit.SECONDS);
            } catch (Exception e) {
                log.warn("{} 写入课程分页缓存失败: {}", LOG_PREFIX, e.getMessage());
            }
            return result;
        }

        return doPageCourses(pageNum, pageSize, query);
    }

    private IPage<CourseVO> doPageCourses(int pageNum, int pageSize, CourseDTO.CourseQueryDTO query) {
        LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(query.keyword()),
                        Course::getCourseName, query.keyword())
                .eq(StringUtils.hasText(query.subject()),
                        Course::getSubject, query.subject())
                .eq(query.status() != null,
                        Course::getStatus, query.status())
                .eq(query.teacherId() != null,
                        Course::getTeacherId, query.teacherId())
                .orderByDesc(Course::getCreatedAt);

        IPage<Course> page = page(new Page<>(pageNum, pageSize), wrapper);

        return page.convert(this::convertToVO);
    }

    /**
     * 发布课程
     *
     * @param courseId
     * @param operatorId
     */
    @Override
    @Transactional
    public void publishCourse(Long courseId, Long operatorId) {
        Course course = getById(courseId);
        if(course==null){
            throw new BusinessException(RC.COURSE_NOT_FOUND);
        }
        checkCoursePermission(course,operatorId);
        course.setStatus(CourseStatus.PUBLISHED);
        updateById(course);
        evictCourseCache(courseId);
        log.info("{} 课程 {} 已发布", LOG_PREFIX, courseId);

    }

    /**
     * 归档课程
     *
     * @param courseId
     * @param operatorId
     */
    @Override
    @Transactional
    public void archiveCourse(Long courseId, Long operatorId) {
        Course course = getById(courseId);
        if(course==null){
            throw new BusinessException(RC.COURSE_NOT_FOUND);
        }
        checkCoursePermission(course,operatorId);
        course.setStatus(CourseStatus.ARCHIVED);
        updateById(course);
        evictCourseCache(courseId);
        log.info("{} 课程 {} 已归档", LOG_PREFIX, courseId);
    }

    /**
     * 添加集数
     */
    @Override
    @Transactional
    public CourseEpisodeVO addEpisode(Long courseId,EpisodeAddDTO dto,Long operatorId){
        Course course = getById(courseId);
        if(course==null){
            throw new BusinessException(RC.COURSE_NOT_FOUND);
        }
        checkCoursePermission(course,operatorId);

        Video video = new Video();
        video.setTitle(dto.title());
        video.setVideoUrl(dto.videoUrl());
        video.setCoverUrl(dto.coverUrl());
        video.setDescription(dto.description());
        video.setDuration(dto.duration());
        video.setUploaderId(operatorId);
        // 视频科目与课程保持一致

        Subject subject = subjectService.lambdaQuery().eq(Subject::getSubjectName, course.getSubject()).one();
        if(subject!=null){
            video.setSubjectId(subject.getId());
        }

        // 如果没有上传封面，先设为PROCESSING状态，异步提取封面后再改为PUBLISHED
        boolean needCoverExtract = !StringUtils.hasText(dto.coverUrl());
        video.setStatus(needCoverExtract ? VideoStatus.PROCESSING : VideoStatus.PUBLISHED);
        videoService.save(video);

        // 没有封面时，发送消息到视频处理队列异步提取第一帧作为封面
        if (needCoverExtract) {
            Map<String, Object> msg = new HashMap<>();
            msg.put("videoId", video.getId());
            msg.put("url", dto.videoUrl());
            rabbitTemplate.convertAndSend(VideoMqConfig.VIDEO_EXCHANGE, VideoMqConfig.ROUTING_KEY_TRANSCODE, msg);
            log.info("{} 课程集数视频无封面，已发送封面提取消息, videoId: {}", LOG_PREFIX, video.getId());
        }

        // 2. 创建集数关联
        CourseEpisode episode = new CourseEpisode();
        episode.setCourseId(courseId);
        episode.setVideoId(video.getId());
        episode.setEpisodeNumber(dto.episodeNumber());
        episode.setEpisodeTitle(dto.episodeTitle());
        episode.setSortOrder(dto.episodeNumber());
        episode.setIsFree(dto.isFree() != null ? dto.isFree() : false);
        courseEpisodeService.save(episode);
        // 3. 更新课程冗余计数
        updateCourseStats(courseId);
        evictCourseCache(courseId);

        return convertEpisodeToVO(episode, video);
    }

    /**
     * 删除集数
     */
    @Transactional
    public void removeEpisode(Long courseId,Long episodeId,Long operatorId){
        Course course = getById(courseId);
        if(course==null){
            throw new BusinessException(RC.RESOURCE_NOT_FOUND);
        }
        checkCoursePermission(course,operatorId);
        courseEpisodeService.removeById(episodeId);

        reorderEpisodes(courseId);
        updateCourseStats(courseId);
        evictCourseCache(courseId);
    }

    @Transactional
    public CourseEpisodeVO updateEpisode(Long courseId,Long episodeId,EpisodeUpdateDTO dto, Long operator){
        Course course = getById(courseId);
        if(course==null){
            throw new BusinessException(RC.COURSE_NOT_FOUND);
        }
        checkCoursePermission(course,operator);
        CourseEpisode episode = courseEpisodeService.getById(episodeId);
        if(episode==null||!episode.getCourseId().equals(courseId)){
            throw new BusinessException(RC.COURSE_EPISODE_NOT_FOUND);
        }
        if (dto.episodeTitle() != null) episode.setEpisodeTitle(dto.episodeTitle());
        if (dto.episodeNumber() != null) episode.setEpisodeNumber(dto.episodeNumber());
        if (dto.isFree() != null) episode.setIsFree(dto.isFree());
        courseEpisodeService.updateById(episode);

        // 更新集数后清除课程缓存
        evictCourseCache(courseId);

        Video video = videoService.getById(episode.getVideoId());
        return convertEpisodeToVO(episode, video);
    }

    /**
     * 获取课程集数列表（轻量版：不含 videoUrl，用于侧边栏展示）
     * 使用 IN 查询替代 N+1，并缓存结果
     */
    @Override
    public List<CourseEpisodeVO> getEpisodes(Long courseId) {
        // 1. 尝试读缓存（JSON字符串存取，避免多态反序列化问题）
        String cacheKey = KEY_COURSE_EPISODES + courseId;
        try {
            Object cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached instanceof String json) {
                List<CourseEpisodeVO> cachedList = com.teach.teach.utils.JsonUtil.parseList(json, CourseEpisodeVO.class);
                if (cachedList != null) {
                    log.info("{} 从缓存获取集数列表成功, courseId={}", LOG_PREFIX, courseId);
                    return cachedList;
                }
            }
        } catch (Exception e) {
            log.warn("{} 读取集数缓存失败: {}", LOG_PREFIX, e.getMessage());
        }

        // 2. 查询集数列表
        List<CourseEpisode> episodes = courseEpisodeService.lambdaQuery()
                .eq(CourseEpisode::getCourseId, courseId)
                .orderByAsc(CourseEpisode::getSortOrder)
                .list();

        if (episodes.isEmpty()) {
            return List.of();
        }

        // 3. 批量 IN 查询所有关联视频（1条SQL替代N条）
        List<Long> videoIds = episodes.stream()
                .map(CourseEpisode::getVideoId)
                .toList();
        Map<Long, Video> videoMap = videoService.listByIds(videoIds).stream()
                .collect(java.util.stream.Collectors.toMap(Video::getId, v -> v));

        List<CourseEpisodeVO> result = episodes.stream().map(ep -> {
            Video video = videoMap.get(ep.getVideoId());
            CourseEpisodeVO vo = convertEpisodeToVO(ep, video);
            // 轻量返回：剥离 videoUrl（前端通过 getEpisodeDetail 按需获取）
            vo.setVideoUrl(null);
            return vo;
        }).toList();

        // 4. 写入缓存（JSON字符串，30分钟 + 随机抖动防缓存雪崩）
        try {
            long ttl = 1800 + new Random().nextInt(300);
            String json = com.teach.teach.utils.JsonUtil.toJSONString(result);
            if (json != null) {
                redisTemplate.opsForValue().set(cacheKey, json, ttl, TimeUnit.SECONDS);
            }
        } catch (Exception e) {
            log.warn("{} 写入集数缓存失败: {}", LOG_PREFIX, e.getMessage());
        }

        return result;
    }

    /**
     * 获取单集详情（含视频URL），带权限校验
     * 用于前端懒加载：用户点击某一集时才请求完整数据
     */
    @Override
    public CourseEpisodeVO getEpisodeDetail(Long courseId, Long episodeId, Long operatorId) {
        Course course = getById(courseId);
        if (course == null) {
            throw new BusinessException(RC.COURSE_NOT_FOUND);
        }

        CourseEpisode episode = courseEpisodeService.getById(episodeId);
        if (episode == null || !episode.getCourseId().equals(courseId)) {
            throw new BusinessException(RC.COURSE_EPISODE_NOT_FOUND);
        }

        // 权限校验：需要有课程访问权限才能获取视频URL
        boolean hasAccess = checkCourseAccessPermission(course, operatorId);
        Video video = videoService.getById(episode.getVideoId());
        CourseEpisodeVO vo = convertEpisodeToVO(episode, video);

        // 无权限时剥离视频URL
        if (!hasAccess) {
            vo.setVideoUrl(null);
        }

        return vo;
    }

    //私有方法

    /***
     * 写入课程缓存
     * @param courseId
     * @param vo
     */
    private void setCourseCache(Long courseId,CourseVO vo){
        try{
            long ttl = 3600 + new Random().nextInt(600);
            String json = com.teach.teach.utils.JsonUtil.toJSONString(vo);
            if (json != null) {
                redisTemplate.opsForValue().set(KEY_COURSE_DETAIL + courseId, json, ttl, TimeUnit.SECONDS);
            }
        }catch (Exception e){
            log.warn("{} 写入课程缓存失败: {}", LOG_PREFIX, e.getMessage());
        }
    }

    /**
     * 清除课程缓存
     * @param courseId
     */
    private void evictCourseCache(Long courseId){
        try{
            redisTemplate.delete(KEY_COURSE_DETAIL + courseId);
            redisTemplate.delete(KEY_COURSE_EPISODES + courseId);
            // 清除分页缓存
            Set<String> pageKeys = redisTemplate.keys(KEY_COURSE_PAGE + "*");
            if (pageKeys != null && !pageKeys.isEmpty()) redisTemplate.delete(pageKeys);
        }catch (Exception e){
            log.warn("{} 清除课程缓存失败: {}", LOG_PREFIX, e.getMessage());
        }
    }



    /**
     *  检查权限
     */
    private void checkCoursePermission(Course course,Long operatorId){
        User operator = userService.getUserByUserId(operatorId);
        //管理员/超管
        String userType = operator.getUserType().getCode();
        if("ADMIN".equals(userType)||"SUPER_ADMIN".equals(userType)){
            return;
        }
        //教师只能操作自己的操作
        if(!course.getTeacherId().equals(operatorId)){
            throw new BusinessException(RC.COURSE_NOT_OWNER);
        }
    }



    private CourseVO convertToVO(Course course){
        CourseVO vo = new CourseVO();
        BeanUtils.copyProperties(course,vo);
        User teacher = userService.getUserByUserId(course.getTeacherId());
        if(teacher!=null){
            vo.setTeacherName(teacher.getRealName()!=null
            ? teacher.getRealName():teacher.getUsername());
        }
        return vo;
    }

    /**
     * 更新课程统计
     */
    private void updateCourseStats(Long courseId){
        List<CourseEpisode> episodes = courseEpisodeService.lambdaQuery().eq(CourseEpisode::getCourseId, courseId)
                .list();
        int count =  episodes.size();
        int totalDuration = 0;
        for(CourseEpisode ep: episodes){
            Video video = videoService.getById(ep.getVideoId());
            if(video!=null&&video.getDuration()!=null){
                totalDuration += video.getDuration();
            }
        }
        lambdaUpdate()
                .eq(Course::getId, courseId)
                .set(Course::getEpisodeCount, count)
                .set(Course::getTotalDuration, totalDuration)
                .update();
    }

    /**
     * 重新编号集数
     */
    private void reorderEpisodes(Long courseId) {
        List<CourseEpisode> episodes = courseEpisodeService.lambdaQuery()
                .eq(CourseEpisode::getCourseId, courseId)
                .orderByAsc(CourseEpisode::getSortOrder)
                .list();
        for (int i = 0; i < episodes.size(); i++) {
            episodes.get(i).setEpisodeNumber(i + 1);
            episodes.get(i).setSortOrder(i + 1);
        }
        courseEpisodeService.updateBatchById(episodes);
    }



    /**
     * 将 CourseEpisode + Video 转为 VO
     */
    private CourseEpisodeVO convertEpisodeToVO(CourseEpisode episode, Video video) {
        CourseEpisodeVO vo = new CourseEpisodeVO();
        vo.setId(episode.getId());
        vo.setCourseId(episode.getCourseId());
        vo.setVideoId(episode.getVideoId());
        vo.setEpisodeNumber(episode.getEpisodeNumber());
        vo.setEpisodeTitle(episode.getEpisodeTitle());
        vo.setSortOrder(episode.getSortOrder());
        vo.setIsFree(episode.getIsFree());
        if (video != null) {
            vo.setVideoTitle(video.getTitle());
            vo.setVideoUrl(video.getVideoUrl());
            vo.setCoverUrl(video.getCoverUrl());
            vo.setDuration(video.getDuration());
            vo.setViewCount(video.getViewCount());
        }
        return vo;
    }

    /**
     * 校验用户是否有权播放课程视频
     * @return true=有权限, false=无权限（不再抛异常）
     */
    private boolean checkCourseAccessPermission(Course course, Long operatorId) {
        if (operatorId == null) {
            return false;
        }

        User operator = userService.getUserByUserId(operatorId);
        String userType = operator.getUserType().getCode();

        // 管理员/超管直接放行
        if ("ADMIN".equals(userType) || "SUPER_ADMIN".equals(userType)) {
            return true;
        }

        // 教师：只有课程负责人有权限
        if ("TEACHER".equals(userType)) {
            return course.getTeacherId().equals(operatorId)||courseEnrollmentService.hasAccess(course.getId(), operatorId);
        }

        // 学生：需要选课申请已通过
        if ("STUDENT".equals(userType)) {
            return courseEnrollmentService.hasAccess(course.getId(), operatorId);
        }

        return false;
    }
}
