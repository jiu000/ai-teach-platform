package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("course_episode")
public class CourseEpisode {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long courseId;

    private Long videoId;

    private Integer episodeNumber;

    private String episodeTitle;

    private Integer sortOrder;

    private Boolean isFree;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}