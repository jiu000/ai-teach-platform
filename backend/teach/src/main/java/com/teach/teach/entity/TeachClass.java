package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.teach.teach.enums.ClassStatus;
import com.teach.teach.enums.Semester;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 班级信息实体类
 */
@Data
@TableName("class")
public class TeachClass {

    /**
     * 班级ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 班级代码
     */
    private String classCode;

    /**
     * 班级名称
     */
    private String className;

    /**
     * 所属课程ID
     */
    private Long courseId;

    /**
     * 班级负责教师ID
     */
    private Long teacherId;

    /**
     * 学年，如2024-2025
     */
    private String academicYear;

    /**
     * 学期
     */
    private Semester semester;

    /**
     * 最大学生数
     */
    private Integer maxStudents;

    /**
     * 当前学生数
     */
    private Integer currentStudents;

    /**
     * 上课时间安排
     */
    private String classTime;

    /**
     * 上课地点
     */
    private String location;

    /**
     * 班级状态
     */
    private ClassStatus status;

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
