package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.teach.teach.enums.Difficulty;
import com.teach.teach.enums.QuestionSource;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 编程题目实体类
 */
@Data
@TableName(value = "programming_question", autoResultMap = true)
public class ProgrammingQuestion {

    /**
     * 题目ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 题目唯一代码
     */
    private String questionCode;

    /**
     * 题目标题
     */
    private String title;

    /**
     * 题目详细描述
     */
    private String description;

    /**
     * 难度等级
     */
    private Difficulty difficulty;

    /**
     * 所属科目
     */
    private String subject;

    /**
     * 知识点标签数组 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String knowledgeTags;

    /**
     * 初始代码模板
     */
    private String templateCode;

    /**
     * 约束条件 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String constraints;

    /**
     * 输入格式描述
     */
    private String inputFormat;

    /**
     * 输出格式描述
     */
    private String outputFormat;

    /**
     * 样例输入
     */
    private String sampleInput;

    /**
     * 样例输出
     */
    private String sampleOutput;

    /**
     * 解题提示
     */
    private String hint;

    /**
     * 时间限制(毫秒)
     */
    private Integer timeLimit;

    /**
     * 内存限制(MB)
     */
    private Integer memoryLimit;

    /**
     * 题目来源
     */
    private QuestionSource source;

    /**
     * AI生成时的参数 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String aiGenerationParams;

    /**
     * 是否公开，1=是，0=否
     */
    private Boolean isPublic;

    /**
     * 创建者ID
     */
    private Long creatorId;

    /**
     * 所属课程ID
     */
    private Long courseId;

    /**
     * 使用次数统计
     */
    private Integer usageCount;

    /**
     * 平均得分
     */
    private BigDecimal avgScore;

    /**
     * 平均耗时(秒)
     */
    private Integer avgTimeSpent;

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
