package com.teach.teach.dto.VO;

import com.teach.teach.enums.ArticleStatus;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章展示对象 (View Object)
 */
public record ArticleVO(
        Long id,
        String title,
        String content,
        String summary,
        String coverUrl,
        String authorName,
        Long authorId,
        Long subjectId,
        String subjectName,
        Long viewCount,
        Long likeCount,
        List<String> tags,
        ArticleStatus status,
        String reviewReason,
        LocalDateTime createdAt
) implements Serializable {
    private static final long serialVersionUID = 1L;
}