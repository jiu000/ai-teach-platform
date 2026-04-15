package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.teach.teach.enums.AssignmentStatus;
import com.teach.teach.enums.AssignmentType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 作业实体类
 */
@Data
@TableName(value = "assignment", autoResultMap = true)
public class Assignment {

    /**
     * 作业ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 作业代码
     */
    private String assignmentCode;

    /**
     * 作业标题
     */
    private String title;

    /**
     * 作业描述
     */
    private String description;

    /**
     * 所属班级ID
     */
    private Long classId;

    /**
     * 作业类型
     */
    private AssignmentType type;

    /**
     * 作业状态
     */
    private AssignmentStatus status;

    /**
     * 发布时间
     */
    private LocalDateTime publishAt;

    /**
     * 开始时间
     */
    private LocalDateTime startAt;

    /**
     * 截止时间
     */
    private LocalDateTime endAt;

    /**
     * 是否允许迟交
     */
    private Boolean allowLateSubmission;

    /**
     * 迟交截止时间
     */
    private LocalDateTime lateSubmissionDeadline;

    /**
     * 迟交扣分比例
     */
    private BigDecimal latePenaltyRate;

    /**
     * 总分
     */
    private BigDecimal totalPoints;

    /**
     * 题目ID数组 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String questionIds;

    /**
     * 评分细则 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String gradingRubric;

    /**
     * 是否启用AI批改
     */
    private Boolean aiGradingEnabled;

    /**
     * 创建者ID
     */
    private Long creatorId;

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

    private LocalDateTime deletedAt;

    /**
     * 执行软删除操作的用户ID
     */
    private Long deletedBy;
}
