package com.teach.teach.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

@Getter
public enum FileModule {
    USER_AVATAR("USER_AVATAR", "用户头像"),
    ARTICLE_COVER("ARTICLE_COVER", "文章封面"),
    VIDEO_FILE("VIDEO_FILE", "视频文件"),
    COURSE_MATERIAL("COURSE_MATERIAL", "课程资料"),
    ASSIGNMENT_ATTACHMENT("ASSIGNMENT_ATTACHMENT", "作业附件");

    @EnumValue
    private final String code;
    @JsonValue
    private final String description;

    FileModule(String code, String description) {
        this.code = code;
        this.description = description;
    }
}