package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.entity.ExerciseQuestion;
import com.teach.teach.mapper.ExerciseQuestionMapper;
import com.teach.teach.service.ExerciseQuestionService;
import org.springframework.stereotype.Service;

/**
 * 综合练习题服务实现类
 */
@Service
public class ExerciseQuestionServiceImpl extends ServiceImpl<ExerciseQuestionMapper, ExerciseQuestion> implements ExerciseQuestionService {
}
