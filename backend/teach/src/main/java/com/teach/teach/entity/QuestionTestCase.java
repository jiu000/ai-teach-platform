package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 题目测试用例实体类
 */
@Data
@TableName("question_test_case")
public class QuestionTestCase {

    /**
     * 测试用例ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 关联的题目ID
     */
    private Long questionId;

    /**
     * 用例名称
     */
    private String caseName;

    /**
     * 输入数据
     */
    private String inputData;

    /**
     * 期望输出
     */
    private String expectedOutput;

    /**
     * 是否为隐藏用例，1=是，0=否
     */
    private Boolean isHidden;

    /**
     * 用例权重(分值)
     */
    private Integer weight;

    /**
     * 单独的超时设置(毫秒)，NULL则使用题目默认
     */
    private Integer timeout;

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
