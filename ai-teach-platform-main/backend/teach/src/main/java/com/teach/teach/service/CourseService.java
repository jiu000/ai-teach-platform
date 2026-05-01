package com.teach.teach.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.teach.teach.dto.VO.CourseEpisodeVO;
import com.teach.teach.dto.VO.CourseVO;
import com.teach.teach.entity.Course;
import com.teach.teach.dto.CourseDTO.*;

import java.util.List;

/**
 * 课程信息 Service 接口
 */
public interface CourseService extends IService<Course> {
    /**
     * 创建课程
     */
    CourseVO createCourse(CourseCreateDTO dto, Long teacherId);

    /**
     * 更新课程信息
     */
    CourseVO updateCourse(Long courseId, CourseUpdateDTO dto, Long operatorId);

    /**
     * 删除课程
     */
    void deleteCourse(Long courseId, Long operatorId);

    /**
     * 获取课程详情
     */
    CourseVO getCourseDetail(Long courseId,Long operatorId);

    /**
     * 分特查询课程列表
     */
    IPage<CourseVO> pageCourses(CourseQueryDTO query);

    /**
     * 发布课程
     */
    void publishCourse(Long courseId, Long operatorId);

    /**
     * 归档课程
     */
    void archiveCourse(Long courseId, Long operatorId);

    CourseEpisodeVO addEpisode(Long courseId, EpisodeAddDTO dto, Long operatorId);

    void removeEpisode(Long courseId, Long episodeId, Long operatorId);

    CourseEpisodeVO updateEpisode(Long courseId, Long episodeId, EpisodeUpdateDTO dto, Long operatorId);
    List<CourseEpisodeVO> getEpisodes(Long courseId);

    /**
     * 获取单集详情（含完整视频信息，用于懒加载播放）
     */
    CourseEpisodeVO getEpisodeDetail(Long courseId, Long episodeId, Long operatorId);

}