package com.teach.teach.dto.VideoDTO;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;
@Data
public class VideoUploadDTO {
        @NotBlank(message = "标题不能为空")
        @Size(max = 255, message = "标题长度不能超过255个字符")
        private String title;

        @Size(max = 1000, message = "描述长度不能超过1000个字符")
        private String description;

        @NotBlank(message = "视频URL不能为空")
        private String videoUrl;

        private String coverUrl;

        @NotNull(message = "所属学科不能为空")
        private Long subjectId;

        private Integer duration; // 秒

        private List<String> tags;
}
