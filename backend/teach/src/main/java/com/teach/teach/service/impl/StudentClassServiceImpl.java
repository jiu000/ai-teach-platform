package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.entity.StudentClass;
import com.teach.teach.mapper.StudentClassMapper;
import com.teach.teach.service.StudentClassService;
import org.springframework.stereotype.Service;

/**
 * 学生班级关联 Service 实现类
 */
@Service
public class StudentClassServiceImpl extends ServiceImpl<StudentClassMapper, StudentClass> implements StudentClassService {
}
