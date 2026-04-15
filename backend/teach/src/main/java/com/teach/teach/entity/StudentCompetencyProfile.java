package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.teach.teach.enums.CompetencyLevel;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 学生能力画像实体类
 */
@Data
@TableName(value = "student_competency_profile", autoResultMap = true)
public class StudentCompetencyProfile {

    /**
     * 画像ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 学生ID
     */
    private Long studentId;

    /**
     * 科目
     */
    private String subject;

    /**
     * 总体水平
     */
    private CompetencyLevel overallLevel;

    /**
     * 知识点掌握度 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String knowledgeMastery;

    /**
     * 技能指标 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String skillMetrics;

    /**
     * 学习模式分析 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String learningPatterns;

    /**
     * 薄弱领域 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String weakAreas;

    /**
     * 优势领域 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String strengthAreas;

    /**
     * 推荐学习主题 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String recommendedTopics;

    /**
     * 预测成绩
     */
    private BigDecimal predictedScore;

    /**
     * 最后更新时间
     */
    private LocalDateTime lastUpdated;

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
