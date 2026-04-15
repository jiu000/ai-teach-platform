package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 学科管理实体类
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("subject")
public class Subject {

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 学科名称
     */
    private String subjectName;

    /**
     * 学科代码
     */
    private String subjectCode;

    /**
     * 学科描述
     */
    private String description;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @TableLogic(value = "null", delval = "NOW()")
    private LocalDateTime deletedAt;
}
