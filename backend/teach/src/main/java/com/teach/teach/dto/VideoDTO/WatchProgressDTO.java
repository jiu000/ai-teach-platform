package com.teach.teach.dto.VideoDTO;

import jakarta.validation.constraints.NotNull;

public record WatchProgressDTO(
    @NotNull(message = "视频ID不能为空") 
    Long videoId,
    
    @NotNull(message = "观看进度不能为空") 
    Integer progressSeconds // 当前播放秒数
) {}
