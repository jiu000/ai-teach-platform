package com.teach.teach.dto.ArticleDTO;

import com.teach.teach.enums.ArticleStatus;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;

/**
 * 文章更新请求 DTO
 */
public record ArticleUpdateDTO(
        @Size(max = 255, message = "标题长度不能超过255个字符")
        String title,

        String content,

        @Size(max = 500, message = "摘要长度不能超过500个字符")
        String summary,

        String coverUrl,

        Long subjectId,

        List<String> tags,

        ArticleStatus status
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
