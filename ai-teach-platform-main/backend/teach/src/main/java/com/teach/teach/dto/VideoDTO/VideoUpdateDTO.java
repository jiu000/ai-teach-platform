package com.teach.teach.dto.VideoDTO;

import com.teach.teach.enums.VideoStatus;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 视频更新请求 DTO
 * 所有字段均为可选，只更新传入的字段
 */
@Data
public class VideoUpdateDTO {
        private Long id;

        @Size(max = 255, message = "标题长度不能超过255个字符")
        private String title;

        @Size(max = 1000, message = "描述长度不能超过1000个字符")
        private String description;

        private String videoUrl;

        private String coverUrl;

        private Long subjectId;

        private Integer duration;

        private List<String> tags;

        private VideoStatus status;
}
