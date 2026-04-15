package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.teach.teach.enums.ArticleStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 文章知识实体类
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("article")
public class Article {

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 文章标题
     */
    private String title;

    /**
     * 文章内容
     */
    private String content;

    /**
     * 文章摘要
     */
    private String summary;

    /**
     * 文章封面
     */
    private String coverUrl;

    /**
     * 作者ID
     */
    private Long authorId;

    /**
     * 所属学科ID
     */
    private Long subjectId;

    /**
     * 阅读量
     */
    private Long viewCount;

    /**
     * 发布状态
     */
    private ArticleStatus status;

    private String reviewReason;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @TableLogic(value = "null", delval = "NOW()")
    private LocalDateTime deletedAt;
}
