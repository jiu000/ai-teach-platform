package com.teach.teach.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.teach.teach.common.R;
import com.teach.teach.common.RC;
import com.teach.teach.dto.ExerciseDTO.ExerciseSubmitDTO;
import com.teach.teach.dto.VO.ExerciseSubmissionVO;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.security.SecurityUser;
import com.teach.teach.service.ExerciseSubmissionService;
import com.teach.teach.service.ExerciseSubmissionService.ExerciseStatsVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

/**
 * 练习提交控制器
 */
@RestController
@RequestMapping("/api/exercise-submissions")
@Slf4j
@RequiredArgsConstructor
public class ExerciseSubmissionController {

    private final ExerciseSubmissionService exerciseSubmissionService;

    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof SecurityUser) {
            SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();
            return securityUser.getUser().getId();
        }
        throw new BusinessException(RC.USER_NOT_LOGIN);
    }

    /**
     * 提交练习答案
     */
    @PostMapping
    public R<ExerciseSubmissionVO> submitAnswer(@Valid @RequestBody ExerciseSubmitDTO dto) {
        Long userId = getCurrentUserId();
        log.info("[ExerciseSubmissionController] 用户 {} 提交题目 {} 答案", userId, dto.getQuestionId());
        ExerciseSubmissionVO vo = exerciseSubmissionService.submitAnswer(dto, userId);
        return R.success(vo);
    }

    /**
     * 获取用户某道题的做题记录
     */
    @GetMapping("/question/{questionId}/history")
    public R<IPage<ExerciseSubmissionVO>> getUserQuestionHistory(
            @PathVariable Long questionId,
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size) {
        Long userId = getCurrentUserId();
        log.info("[ExerciseSubmissionController] 用户 {} 查询题目 {} 做题记录", userId, questionId);
        IPage<ExerciseSubmissionVO> page = exerciseSubmissionService.getUserQuestionHistory(questionId, userId, current, size);
        return R.success(page);
    }

    /**
     * 获取用户所有做题记录
     */
    @GetMapping("/my-records")
    public R<IPage<ExerciseSubmissionVO>> getMySubmissions(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size) {
        Long userId = getCurrentUserId();
        log.info("[ExerciseSubmissionController] 用户 {} 查询做题记录", userId);
        IPage<ExerciseSubmissionVO> page = exerciseSubmissionService.getUserSubmissions(userId, current, size);
        return R.success(page);
    }

    /**
     * 获取用户做题统计
     */
    @GetMapping("/my-stats")
    public R<ExerciseStatsVO> getMyStats() {
        Long userId = getCurrentUserId();
        log.info("[ExerciseSubmissionController] 用户 {} 查询做题统计", userId);
        ExerciseStatsVO stats = exerciseSubmissionService.getUserExerciseStats(userId);
        return R.success(stats);
    }
}
