package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.teach.teach.enums.EnrollmentStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 学生班级关联实体类
 */
@Data
@TableName("student_class")
public class StudentClass {

    /**
     * 关联ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 学生ID
     */
    private Long studentId;

    /**
     * 班级ID
     */
    private Long classId;

    /**
     * 选课状态
     */
    private EnrollmentStatus enrollmentStatus;

    /**
     * 正式选课时间
     */
    private LocalDateTime enrolledAt;

    /**
     * 最终成绩
     */
    private BigDecimal finalScore;

    /**
     * 绩点
     */
    private BigDecimal gradePoint;

    /**
     * 班级排名
     */
    private Integer ranking;

    /**
     * 课程反馈
     */
    private String feedback;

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
