package com.teach.teach.dto.VO;

import java.io.Serializable;

public record ArticleStatsVO(
        Long subjectId,
        String subjectName,
        Long articleCount,
        Long totalViews
) implements Serializable {}