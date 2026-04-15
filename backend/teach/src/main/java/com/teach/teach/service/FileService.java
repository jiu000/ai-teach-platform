package com.teach.teach.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.teach.teach.entity.FileRecord;
import com.teach.teach.enums.FileModule;
import org.springframework.web.multipart.MultipartFile;

public interface FileService extends IService<FileRecord> {

    /**
     * 上传文件
     * @param file 文件
     * @param module 模块
     * @param moduleId 模块ID
     * @param uploaderId 上传者ID
     * @return 文件记录
     */
    FileRecord uploadFile(MultipartFile file, FileModule module, Long moduleId, Long uploaderId);

    /**
     * 上传用户头像
     * @param file 头像文件
     * @param userId 用户ID
     * @return 文件URL
     */
    String uploadAvatar(MultipartFile file, Long userId);

    /**
     * 上传文章封面
     * @param file 封面文件
     * @param articleId 文章ID
     * @param userId 用户ID
     * @return 文件URL
     */
    String uploadArticleCover(MultipartFile file, Long articleId, Long userId);

    /**
     * 上传视频文件
     * @param file 视频文件
     * @param videoId 视频ID
     * @param userId 用户ID
     * @return 文件URL
     */
    String uploadVideoFile(MultipartFile file, Long videoId, Long userId);

    /**
     * 删除文件记录和COS文件
     * @param fileId 文件记录ID
     */
    void deleteFile(Long fileId);
}