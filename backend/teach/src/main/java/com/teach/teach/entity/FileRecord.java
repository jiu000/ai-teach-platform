package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("file_record")
public class FileRecord {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String fileName;           // 原始文件名
    private String fileKey;            // COS存储key
    private String fileUrl;            // 访问URL
    private String fileType;           // 文件类型(image/video/document)
    private String mimeType;           // MIME类型
    private Long fileSize;             // 文件大小(字节)
    private String md5Hash;            // MD5哈希值

    private Long uploaderId;           // 上传者ID
    private String module;             // 所属模块(user/article/video)
    private Long moduleId;             // 模块ID

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @TableLogic(value = "null", delval = "NOW()")
    private LocalDateTime deletedAt;
}