package com.teach.teach.dto.ArticleDTO;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.teach.teach.enums.ArticleStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 文章查询请求DTO
 */
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "文章查询请求")
public class ArticleQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "当前页码", example = "1")
    private Integer current = 1;

    @Schema(description = "每页数量", example = "10")
    private Integer size = 10;

    @Schema(description = "搜索关键词", example = "Spring")
    private String keyword;

    @Schema(description = "学科ID", example = "1")
    private Long subjectId;

    @Schema(description = "文章状态", example = "PUBLISHED")
    private ArticleStatus status;

    @Schema(description = "作者ID", example = "1")
    private Long authorId;

    @Schema(description = "创建时间起始", example = "2026-01-01T00:00:00")
    private LocalDateTime startTime;

    @Schema(description = "创建时间结束", example = "2026-12-31T23:59:59")
    private LocalDateTime endTime;
}
