package com.teach.teach.dto.VideoDTO;

import com.teach.teach.enums.InteractionType;
import jakarta.validation.constraints.NotNull;

public record VideoInteractionDTO(
    @NotNull(message = "视频ID不能为空") 
    Long videoId ,

    @NotNull
    InteractionType type

) {}
