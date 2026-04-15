package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.teach.teach.enums.AiReviewStatus;
import com.teach.teach.enums.SubmissionStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 代码提交记录实体类
 */
@Data
@TableName(value = "code_submission", autoResultMap = true)
public class CodeSubmission {

    /**
     * 提交ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 提交唯一代码
     */
    private String submissionCode;

    /**
     * 提交用户ID
     */
    private Long userId;

    /**
     * 题目ID
     */
    private Long questionId;

    /**
     * 所属班级ID
     */
    private Long classId;

    /**
     * 作业ID
     */
    private Long assignmentId;

    /**
     * 源代码
     */
    private String sourceCode;

    /**
     * 编程语言
     */
    private String language;

    /**
     * 判题状态
     */
    private SubmissionStatus status;

    /**
     * 编译结果 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String compileResult;

    /**
     * 运行结果 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String runResult;

    /**
     * 得分
     */
    private BigDecimal score;

    /**
     * 时间消耗(毫秒)
     */
    private Integer timeUsed;

    /**
     * 内存消耗(KB)
     */
    private Integer memoryUsed;

    /**
     * 通过的测试用例数
     */
    private Integer passedCases;

    /**
     * 总测试用例数
     */
    private Integer totalCases;

    /**
     * AI批改状态
     */
    private AiReviewStatus aiReviewStatus;

    /**
     * 提交时间
     */
    private LocalDateTime submittedAt;

    /**
     * 判题完成时间
     */
    private LocalDateTime judgedAt;

    /**
     * AI批改完成时间
     */
    private LocalDateTime reviewedAt;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /**
     * 软删除时间
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @TableLogic(value = "null", delval = "NOW()")
    private LocalDateTime deletedAt;

    /**
     * 执行软删除操作的用户ID
     */
    private Long deletedBy;
}
