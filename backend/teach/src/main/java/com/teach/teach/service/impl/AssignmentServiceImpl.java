package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.entity.Assignment;
import com.teach.teach.mapper.AssignmentMapper;
import com.teach.teach.service.AssignmentService;
import org.springframework.stereotype.Service;

/**
 * 作业 Service 实现类
 */
@Service
public class AssignmentServiceImpl extends ServiceImpl<AssignmentMapper, Assignment> implements AssignmentService {

}
