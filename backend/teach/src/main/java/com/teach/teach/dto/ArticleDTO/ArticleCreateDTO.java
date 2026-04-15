package com.teach.teach.dto.ArticleDTO;

import com.teach.teach.enums.ArticleStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.util.List;

public record ArticleCreateDTO(
        @NotBlank(message = "文章标题不能为空")
        @Size(max = 255, message = "标题长度不能超过255个字符")
        String title,

        @NotBlank(message = "文章内容不能为空")
        String content,

        @Size(max = 500, message = "摘要长度不能超过500个字符")
        String summary,

        String coverUrl,

        @NotNull(message = "所属学科不能为空")
        Long subjectId,

        List<String> tags,

        @NotNull(message = "发布状态不能为空")
        ArticleStatus status
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
