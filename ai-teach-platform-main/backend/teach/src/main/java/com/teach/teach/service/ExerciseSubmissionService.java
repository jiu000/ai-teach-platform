package com.teach.teach.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.teach.teach.dto.ExerciseDTO.ExerciseSubmitDTO;
import com.teach.teach.dto.VO.ExerciseSubmissionVO;
import com.teach.teach.entity.ExerciseSubmission;

/**
 * 练习提交服务接口
 */
public interface ExerciseSubmissionService extends IService<ExerciseSubmission> {

    /**
     * 提交练习答案并自动判题
     */
    ExerciseSubmissionVO submitAnswer(ExerciseSubmitDTO dto, Long userId);

    /**
     * 获取用户某道题的做题记录
     */
    IPage<ExerciseSubmissionVO> getUserQuestionHistory(Long questionId, Long userId, Integer current, Integer size);

    /**
     * 获取用户所有做题记录
     */
    IPage<ExerciseSubmissionVO> getUserSubmissions(Long userId, Integer current, Integer size);

    /**
     * 获取用户做题统计
     */
    ExerciseStatsVO getUserExerciseStats(Long userId);

    /**
     * 练习统计VO
     */
    record ExerciseStatsVO(
            Long totalSubmissions,
            Long correctCount,
            Long incorrectCount,
            Double correctRate
    ) {}
}
