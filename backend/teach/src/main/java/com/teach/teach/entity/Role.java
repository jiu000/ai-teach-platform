package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统角色实体类
 */
@Data
@TableName("role")
public class Role {

    /**
     * 角色ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 角色代码，如ROLE_STUDENT
     */
    private String roleCode;

    /**
     * 角色显示名称
     */
    private String roleName;

    /**
     * 角色描述
     */
    private String description;

    /**
     * 是否为系统内置角色，1=是，0=否
     */
    private Boolean isSystem;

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
