package com.teach.teach.dto.VO;

import com.teach.teach.enums.VideoStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class VideoVO implements Serializable {
    private Long id;
    private String title;
    private String description;
    private String videoUrl;
    private String coverUrl;
    private String uploaderName;
    private String subjectName;
    private Long viewCount;
    private Integer duration;
    private VideoStatus status;
    private LocalDateTime createdAt;
}
