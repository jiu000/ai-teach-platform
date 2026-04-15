package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.entity.TeachClass;
import com.teach.teach.mapper.TeachClassMapper;
import com.teach.teach.service.TeachClassService;
import org.springframework.stereotype.Service;

/**
 * 班级信息 Service 实现类
 */
@Service
public class TeachClassServiceImpl extends ServiceImpl<TeachClassMapper, TeachClass> implements TeachClassService {
}
