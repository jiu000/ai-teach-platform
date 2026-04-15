package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.entity.CourseEpisode;
import com.teach.teach.mapper.CourseEpisodeMapper;
import com.teach.teach.service.CourseEpisodeService;
import org.springframework.stereotype.Service;

@Service
public class CourseEpisodeServiceImpl
        extends ServiceImpl<CourseEpisodeMapper, CourseEpisode>
        implements CourseEpisodeService {
}