package com.teach.teach.dto.VO;

import lombok.Data;

@Data
public class CourseEpisodeVO {
    private Long id;
    private Long courseId;
    private Long videoId;
    private Integer episodeNumber;
    private String episodeTitle;
    private Integer sortOrder;
    private Boolean isFree;

    // 来自 Video 表的冗余信息
    private String videoTitle;
    private String videoUrl;
    private String coverUrl;
    private Integer duration;
    private Long viewCount;
}