package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * AI代码批改报告实体类
 */
@Data
@TableName(value = "code_review_report", autoResultMap = true)
public class CodeReviewReport {

    /**
     * 报告ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 关联的提交ID
     */
    private Long submissionId;

    /**
     * 总体评分(百分制)
     */
    private BigDecimal overallScore;

    /**
     * 正确性评分
     */
    private BigDecimal correctnessScore;

    /**
     * 效率评分
     */
    private BigDecimal efficiencyScore;

    /**
     * 可读性评分
     */
    private BigDecimal readabilityScore;

    /**
     * 健壮性评分
     */
    private BigDecimal robustnessScore;

    /**
     * 代码风格评分
     */
    private BigDecimal styleScore;

    /**
     * 编译错误信息 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String compilationErrors;

    /**
     * 运行时错误信息 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String runtimeErrors;

    /**
     * 静态分析结果 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String staticAnalysis;

    /**
     * 复杂度指标 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String complexityMetrics;

    /**
     * AI生成的自然语言反馈
     */
    private String aiFeedback;

    /**
     * 改进建议数组 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String improvementSuggestions;

    /**
     * 常见错误分析 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String commonMistakes;

    /**
     * 相似解决方案 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String similarSolutions;

    /**
     * 批改时间
     */
    private LocalDateTime reviewedAt;

    /**
     * 使用的AI模型版本
     */
    private String aiModelVersion;

    /**
     * 处理耗时(毫秒)
     */
    private Integer processingTime;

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
