package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.teach.teach.enums.Difficulty;
import com.teach.teach.enums.QuestionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 综合练习题实体类
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName(value = "exercise_question", autoResultMap = true)
public class ExerciseQuestion {

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 所属学科ID
     */
    private Long subjectId;

    /**
     * 题目标题
     */
    private String title;

    /**
     * 题目正文内容
     */
    private String content;

    /**
     * 题目类型
     */
    private QuestionType questionType;

    /**
     * 选择题选项 (JSON数组)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> options;

    /**
     * 参考答案
     */
    private String answer;

    /**
     * 题目解析
     */
    private String analysis;

    /**
     * 难度等级
     */
    private Difficulty difficulty;

    /**
     * 创建者ID
     */
    private Long creatorId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @TableLogic(value = "null", delval = "NOW()")
    private LocalDateTime deletedAt;
}
