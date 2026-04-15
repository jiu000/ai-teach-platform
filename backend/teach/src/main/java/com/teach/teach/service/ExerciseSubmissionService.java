package com.teach.teach.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.teach.teach.entity.ExerciseSubmission;

/**
 * 练习提交服务接口
 */
public interface ExerciseSubmissionService extends IService<ExerciseSubmission> {
    /**
     * 提交练习答案并判题
     * @param userId 用户ID
     * @param questionId 题目ID
     * @param answer 用户答案
     */
    void submitAnswer(Long userId, Long questionId, String answer);
}
