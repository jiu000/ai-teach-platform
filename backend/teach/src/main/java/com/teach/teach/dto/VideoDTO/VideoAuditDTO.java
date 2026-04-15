package com.teach.teach.dto.VideoDTO;

import jakarta.validation.constraints.NotNull;

public record VideoAuditDTO(
    @NotNull(message = "视频ID不能为空") 
    Long videoId,
    
    @NotNull(message = "审核结果不能为空") 
    Boolean pass, // true通过, false拒绝
    
    String reason // 拒绝原因
) {}
