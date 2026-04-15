package com.teach.teach.dto.VideoDTO;

import com.teach.teach.enums.VideoStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

public record VideoCreateDTO(
        @NotBlank(message = "视频标题不能为空")
        @Size(max = 255, message = "标题长度不能超过255个字符")
        String title,

        @Size(max = 1000, message = "描述长度不能超过1000个字符")
        String description,

        @NotBlank(message = "视频URL不能为空")
        String videoUrl,

        String coverUrl,

        @NotNull(message = "所属学科不能为空")
        Long subjectId,

        Integer duration,

        @NotNull(message = "状态不能为空")
        VideoStatus status
) implements Serializable {}
