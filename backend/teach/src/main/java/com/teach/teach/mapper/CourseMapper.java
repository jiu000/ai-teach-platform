package com.teach.teach.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.teach.teach.entity.Course;
import org.apache.ibatis.annotations.Mapper;

/**
 * 课程信息 Mapper 接口
 */
@Mapper
public interface CourseMapper extends BaseMapper<Course> {
}
