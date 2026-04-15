package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.entity.QuestionTestCase;
import com.teach.teach.mapper.QuestionTestCaseMapper;
import com.teach.teach.service.QuestionTestCaseService;
import org.springframework.stereotype.Service;

/**
 * 题目测试用例 Service 实现类
 */
@Service
public class QuestionTestCaseServiceImpl extends ServiceImpl<QuestionTestCaseMapper, QuestionTestCase> implements QuestionTestCaseService {
}
