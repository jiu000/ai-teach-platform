package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.common.RC;
import com.teach.teach.entity.ExerciseQuestion;
import com.teach.teach.entity.ExerciseSubmission;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.mapper.ExerciseSubmissionMapper;
import com.teach.teach.service.ExerciseQuestionService;
import com.teach.teach.service.ExerciseSubmissionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * 练习提交服务实现类
 */
@Service
public class ExerciseSubmissionServiceImpl extends ServiceImpl<ExerciseSubmissionMapper, ExerciseSubmission> implements ExerciseSubmissionService {

    @Autowired
    private ExerciseQuestionService questionService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitAnswer(Long userId, Long questionId, String answer) {
        ExerciseQuestion question = questionService.getById(questionId);
        if (question == null) {
            throw new BusinessException(RC.RESOURCE_NOT_FOUND);
        }

        // 简易自动判题逻辑 (忽略首尾空格和大小写)
        boolean isCorrect = false;
        if (question.getAnswer() != null) {
            isCorrect = question.getAnswer().trim().equalsIgnoreCase(answer.trim());
        }

        ExerciseSubmission submission = ExerciseSubmission.builder()
                .userId(userId)
                .questionId(questionId)
                .userAnswer(answer)
                .isCorrect(isCorrect)
                .score(isCorrect ? new BigDecimal("100.00") : BigDecimal.ZERO)
                .build();

        this.save(submission);
    }
}
