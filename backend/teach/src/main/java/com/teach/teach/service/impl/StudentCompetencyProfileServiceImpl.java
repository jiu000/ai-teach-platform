package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.entity.StudentCompetencyProfile;
import com.teach.teach.mapper.StudentCompetencyProfileMapper;
import com.teach.teach.service.StudentCompetencyProfileService;
import org.springframework.stereotype.Service;

/**
 * 学生能力画像 Service 实现类
 */
@Service
public class StudentCompetencyProfileServiceImpl extends ServiceImpl<StudentCompetencyProfileMapper, StudentCompetencyProfile> implements StudentCompetencyProfileService {
}
