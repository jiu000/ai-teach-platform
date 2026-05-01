package com.teach.teach.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "学科展示对象")
public class SubjectVO {
    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "学科名称")
    private String subjectName;

    @Schema(description = "学科代码")
    private String subjectCode;

    @Schema(description = "描述")
    private String description;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
    
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}
