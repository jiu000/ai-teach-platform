package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.teach.teach.enums.CourseStatus;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName(value = "course", autoResultMap = true)
public class Course {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String courseCode;

    private String courseName;

    private String description;

    private String subject;

    private String coverImage;

    private Integer episodeCount;

    private Integer totalDuration;

    private Long teacherId;

    private CourseStatus status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @TableLogic(value = "null", delval = "NOW()")
    private LocalDateTime deletedAt;

    private Long deletedBy;
}