package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

@Getter
public enum FileType {
    IMAGE("IMAGE", "图片"),
    VIDEO("VIDEO", "视频"),
    DOCUMENT("DOCUMENT", "文档");

    @EnumValue
    private final String code;
    @JsonValue
    private final String description;

    FileType(String code, String description) {
        this.code = code;
        this.description = description;
    }
}