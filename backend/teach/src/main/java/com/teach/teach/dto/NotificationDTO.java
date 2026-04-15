package com.teach.teach.dto;

import jakarta.validation.constraints.*;

public class NotificationDTO {

    /**
     * 站内信分页查询条件
     */
    public record NotificationQueryDTO(
            @Min(1) Long current,
            @Min(1) @Max(100) Long size,
            Integer isRead,
            String bizType
    ) {}

    /**
     * 管理员发布系统公告请求
     */
    public record SystemNoticeCreateDTO(
            @NotBlank(message = "标题不能为空")
            String title,

            @NotBlank(message = "内容不能为空")
            String content,

            @NotBlank(message = "等级不能为空")
            String level,

            @NotBlank(message = "目标类型不能为空")
            String targetType,

            String targetRoleCode,

            String actionUrl
    ) {}
}