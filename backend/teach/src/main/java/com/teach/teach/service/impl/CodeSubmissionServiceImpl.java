package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.entity.CodeSubmission;
import com.teach.teach.mapper.CodeSubmissionMapper;
import com.teach.teach.service.CodeSubmissionService;
import org.springframework.stereotype.Service;

/**
 * 代码提交记录 Service 实现类
 */
@Service
public class CodeSubmissionServiceImpl extends ServiceImpl<CodeSubmissionMapper, CodeSubmission> implements CodeSubmissionService {
}
