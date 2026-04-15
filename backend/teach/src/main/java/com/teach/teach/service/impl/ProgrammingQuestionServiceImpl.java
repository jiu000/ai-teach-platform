package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.entity.ProgrammingQuestion;
import com.teach.teach.mapper.ProgrammingQuestionMapper;
import com.teach.teach.service.ProgrammingQuestionService;
import org.springframework.stereotype.Service;

/**
 * 编程题目 Service 实现类
 */
@Service
public class ProgrammingQuestionServiceImpl extends ServiceImpl<ProgrammingQuestionMapper, ProgrammingQuestion> implements ProgrammingQuestionService {
}
