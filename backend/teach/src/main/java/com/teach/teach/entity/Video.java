package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.teach.teach.enums.VideoStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 视频资源实体类
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("video")
public class Video {

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 视频标题
     */
    private String title;

    /**
     * 视频描述
     */
    private String description;

    /**
     * 视频存储地址
     */
    private String videoUrl;

    /**
     * 视频封面图地址
     */
    private String coverUrl;

    /**
     * 上传者ID
     */
    private Long uploaderId;

    /**
     * 所属学科ID
     */
    private Long subjectId;

    /**
     * 播放量
     */
    private Long viewCount;

    /**
     * 视频时长(秒)
     */
    private Integer duration;

    @TableField("`status`")
    private VideoStatus status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @TableLogic(value = "null", delval = "NOW()")
    private LocalDateTime deletedAt;

    private Long deletedBy;
}
