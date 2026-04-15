package com.teach.teach.dto.VO;

import com.teach.teach.enums.CourseStatus;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class CourseVO {
    private Long id;
    private String courseCode;
    private String courseName;
    private String description;
    private String subject;
    private String coverImage;
    private Integer episodeCount;
    private Integer totalDuration;
    private Long teacherId;
    private String teacherName;
    private CourseStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean accessGranted;
    /** 集数列表（详情接口返回） */
    private List<CourseEpisodeVO> episodes;
}