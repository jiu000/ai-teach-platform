package com.teach.teach.dto.VO;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class VideoStatisticsVO {
    private Long videoId;
    private Long viewCount;
    private Long likeCount;
    private Long collectCount;
    private Long commentCount;
}