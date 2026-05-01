package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 非编程类练习提交记录实体类
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("exercise_submission")
public class ExerciseSubmission {

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 题目ID
     */
    private Long questionId;

    /**
     * 用户提交的答案
     */
    private String userAnswer;

    /**
     * 判题结果
     */
    private Boolean isCorrect;

    /**
     * 得分
     */
    private BigDecimal score;

    /**
     * AI判题评语
     */
    private String aiFeedback;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime submittedAt;
}
