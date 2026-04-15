package com.teach.teach.service;

import org.springframework.web.multipart.MultipartFile;

public interface StorageService {
    /**
     * 上传文件并返回访问URL
     * @param file 文件对象
     * @param path 存储路径（如 "article/covers/"）
     * @return 文件的公网访问URL
     */
    String uploadFile(MultipartFile file, String path);

    /**
     * 删除文件
     * @param fileUrl 文件的全路径URL
     */
    void deleteFile(String fileUrl);
}