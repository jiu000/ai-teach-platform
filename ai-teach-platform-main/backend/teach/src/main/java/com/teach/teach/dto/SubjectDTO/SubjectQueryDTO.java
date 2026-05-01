package com.teach.teach.dto.SubjectDTO;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "学科查询参数")
public class SubjectQueryDTO {

    @Schema(description = "页码", example = "1")
    private Integer page = 1;

    @Schema(description = "每页数量", example = "10")
    private Integer size = 10;

    @Schema(description = "搜索关键词(名称/代码/描述)")
    private String keyword;
}
