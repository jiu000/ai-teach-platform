package com.teach.teach.dto.VideoDTO;

import com.teach.teach.dto.VideoDTO.VideoUploadDTO;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class VideoUpdateDTO extends VideoUploadDTO {
        @NotNull(message = "视频ID不能为空")
        private Long id;
}