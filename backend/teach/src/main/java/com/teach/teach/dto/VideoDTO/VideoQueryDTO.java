package com.teach.teach.dto.VideoDTO;

import com.teach.teach.enums.VideoStatus;

public record VideoQueryDTO(
        Integer page,
        Integer size,
        String keyword,
        Long subjectId,
        Long uploaderId,
        VideoStatus status
) {}
