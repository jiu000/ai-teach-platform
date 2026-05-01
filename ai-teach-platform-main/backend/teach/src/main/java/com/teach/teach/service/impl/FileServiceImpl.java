package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.entity.FileRecord;
import com.teach.teach.enums.FileModule;
import com.teach.teach.enums.FileType;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.mapper.FileRecordMapper;
import com.teach.teach.service.FileService;
import com.teach.teach.utils.CosUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.List;

import com.teach.teach.service.UserService;
import com.teach.teach.entity.User;
import org.springframework.beans.factory.annotation.Autowired;

@Service
@Slf4j
@RequiredArgsConstructor
public class FileServiceImpl extends ServiceImpl<FileRecordMapper, FileRecord> implements FileService {

    private final CosUtil cosUtil;
    
    private final UserService userService;

    // 支持的文件类型配置
    private static final List<String> ALLOWED_IMAGE_TYPES = Arrays.asList(
            "image/jpeg", "image/png", "image/gif", "image/webp"
    );

    private static final List<String> ALLOWED_VIDEO_TYPES = Arrays.asList(
            "video/mp4", "video/avi", "video/quicktime", "video/x-ms-wmv", "video/x-flv"
    );

    private static final List<String> ALLOWED_DOCUMENT_TYPES = Arrays.asList(
            "application/pdf", "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "text/plain"
    );

    private final String LOG_PREFIX = "【fileServiceImpl】";

    // 文件大小限制(字节)
    private static final long MAX_IMAGE_SIZE = 5 * 1024 * 1024; // 5MB
    private static final long MAX_VIDEO_SIZE = 100 * 1024 * 1024; // 100MB
    private static final long MAX_DOCUMENT_SIZE = 10 * 1024 * 1024; // 10MB

    /**
     * 上传文件
     *
     * @param file       文件
     * @param module     模块
     * @param moduleId   模块ID
     * @param uploaderId 上传者ID
     * @return 文件记录
     */
    @Override
    public FileRecord uploadFile(MultipartFile file, FileModule module, Long moduleId, Long uploaderId) {
        // 1. 文件校验
        validateFile(file, module);

        // 2. 确定文件夹路径
        String folder = getFolderByModule(module);

        // 3. 上传到COS
        String fileUrl = cosUtil.uploadFile(file, folder);
        String fileKey = getFileKeyFromUrl(fileUrl);

        // 4. 创建文件记录
        FileRecord fileRecord = new FileRecord();
        fileRecord.setFileName(file.getOriginalFilename());
        fileRecord.setFileKey(fileKey);
        fileRecord.setFileUrl(fileUrl);
        fileRecord.setFileType(determineFileType(file.getContentType()).getCode());
        fileRecord.setMimeType(file.getContentType());
        fileRecord.setFileSize(file.getSize());
        fileRecord.setMd5Hash(calculateMD5(file));
        fileRecord.setUploaderId(uploaderId);
        fileRecord.setModule(module.getCode());
        fileRecord.setModuleId(moduleId);


        // 5. 保存记录
        this.save(fileRecord);

        log.info("{}文件上传完成: {}, URL: {}",LOG_PREFIX,file.getOriginalFilename(), fileUrl);
        return fileRecord;
    }

    /**
     * 上传用户头像
     *
     * @param file   头像文件
     * @param userId 用户ID
     * @return 文件URL
     */
    @Override
    public String uploadAvatar(MultipartFile file, Long userId) {
        FileRecord record = uploadFile(file, FileModule.USER_AVATAR, userId, userId);
        String fileUrl = record.getFileUrl();
        
        // 更新用户头像URL
        User user = userService.getById(userId);
        if (user != null) {
            user.setAvatarUrl(fileUrl);
            userService.updateById(user);
        }
        
        return fileUrl;
    }

    /**
     * 上传文章封面
     *
     * @param file      封面文件
     * @param articleId 文章ID
     * @param userId    用户ID
     * @return 文件URL
     */
    @Override
    public String uploadArticleCover(MultipartFile file, Long articleId, Long userId) {
        FileRecord record = uploadFile(file, FileModule.ARTICLE_COVER, articleId != null ? articleId : 0L, userId);
        return record.getFileUrl();
    }

    /**
     * 上传视频文件
     *
     * @param file    视频文件
     * @param videoId 视频ID
     * @param userId  用户ID
     * @return 文件URL
     */
    @Override
    public String uploadVideoFile(MultipartFile file, Long videoId, Long userId) {
        FileRecord record = uploadFile(file, FileModule.VIDEO_FILE, videoId != null ? videoId : 0L, userId);
        return record.getFileUrl();
    }

    @Override
    public String uploadArticleContentImage(MultipartFile file, Long userId) {
        FileRecord record = uploadFile(file, FileModule.ARTICLE_CONTENT, 0L, userId);
        return record.getFileUrl();
    }

    /**
     * 删除文件记录和COS文件
     *
     * @param fileId 文件记录ID
     */
    @Override
    @Transactional
    public void deleteFile(Long fileId) {
        FileRecord fileRecord = this.getById(fileId);
        if (fileRecord == null) {
            throw new BusinessException("文件记录不存在");
        }

        // 删除COS文件
        cosUtil.deleteFile(fileRecord.getFileKey());

        // 删除记录
        this.removeById(fileId);

        log.info("文件删除成功: {}", fileRecord.getFileName());
    }

    /**
     * 文件校验
     */
    private void validateFile(MultipartFile file, FileModule module) {
        if (file.isEmpty()) {
            throw new BusinessException("文件不能为空");
        }

        String contentType = file.getContentType();
        long fileSize = file.getSize();

        // 根据模块确定文件类型和大小限制
        switch (module) {
            case USER_AVATAR:
            case ARTICLE_COVER:
            case ARTICLE_CONTENT:
                if (!ALLOWED_IMAGE_TYPES.contains(contentType)) {
                    throw new BusinessException("不支持的图片格式");
                }
                if (fileSize > MAX_IMAGE_SIZE) {
                    throw new BusinessException("图片大小不能超过5MB");
                }
                break;

            case VIDEO_FILE:
                if (!ALLOWED_VIDEO_TYPES.contains(contentType)) {
                    throw new BusinessException("不支持的视频格式");
                }
                if (fileSize > MAX_VIDEO_SIZE) {
                    throw new BusinessException("视频大小不能超过100MB");
                }
                break;

            default:
                if (!ALLOWED_DOCUMENT_TYPES.contains(contentType)) {
                    throw new BusinessException("不支持的文档格式");
                }
                if (fileSize > MAX_DOCUMENT_SIZE) {
                    throw new BusinessException("文档大小不能超过10MB");
                }
                break;
        }
    }

    /**
     * 根据模块确定文件夹路径
     */
    private String getFolderByModule(FileModule module) {
        switch (module) {
            case USER_AVATAR: return "avatar/";
            case ARTICLE_COVER: return "article/cover/";
            case ARTICLE_CONTENT: return "article/content/";
            case VIDEO_FILE: return "video/";
            case COURSE_MATERIAL: return "course/material/";
            case ASSIGNMENT_ATTACHMENT: return "assignment/";
            default: return "other/";
        }
    }

    /**
     * 确定文件类型
     */
    private FileType determineFileType(String contentType) {
        if (contentType.startsWith("image/")) {
            return FileType.IMAGE;
        } else if (contentType.startsWith("video/")) {
            return FileType.VIDEO;
        } else {
            return FileType.DOCUMENT;
        }
    }

    /**
     * 从URL提取文件key
     */
    private String getFileKeyFromUrl(String url) {
        // 从baseUrl之后的部分就是fileKey
        String baseUrl = "https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/";
        return url.replace(baseUrl, "");
    }
    /**
     * 计算文件MD5
     */
    private String calculateMD5(MultipartFile file) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(file.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException | IOException e) {
            log.warn("计算MD5失败: {}", e.getMessage());
            return null;
        }
    }

}