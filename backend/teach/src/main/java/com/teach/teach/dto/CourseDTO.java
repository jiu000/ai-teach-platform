package com.teach.teach.dto;

import com.teach.teach.enums.CourseStatus;
import jakarta.validation.constraints.*;

public class CourseDTO {

    /**
     * 课程创建请求
     */
    public record CourseCreateDTO(
            @NotBlank(message = "课程代码不能为空")
            @Size(max = 50)
            String courseCode,

            @NotBlank(message = "课程名称不能为空")
            @Size(max = 200)
            String courseName,

            String description,

            @NotBlank(message = "科目不能为空")
            String subject,

            String coverImage
    ) {}

    /**
     * 课程更新请求
     */
    public record CourseUpdateDTO(
            @Size(max = 200)
            String courseName,
            String description,
            String subject,
            String coverImage,
            CourseStatus status
    ) {}

    /**
     * 课程查询条件
     */
    public record CourseQueryDTO(
            String keyword,
            String subject,
            CourseStatus status,
            Long teacherId,
            @Min(1) Integer pageNum,
            @Min(1) @Max(100) Integer pageSize
    ) {}

    /**
     * 添加集数请求（同时创建视频）
     */
    public record EpisodeAddDTO(
            @NotBlank(message = "视频标题不能为空")
            @Size(max = 200)
            String title,

            @NotBlank(message = "视频地址不能为空")
            String videoUrl,

            String coverUrl,

            String description,

            Integer duration,

            @NotNull(message = "集数不能为空")
            @Min(value = 1, message = "集数从1开始")
            Integer episodeNumber,

            String episodeTitle,

            Boolean isFree
    ) {}

    /**
     * 更新集数请求
     */
    public record EpisodeUpdateDTO(
            String episodeTitle,
            Integer episodeNumber,
            Boolean isFree
    ) {}

    /**
     * 批量排序请求
     */
    public record EpisodeSortDTO(
            @NotNull Long episodeId,
            @NotNull Integer sortOrder
    ) {}
}