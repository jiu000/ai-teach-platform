package com.teach.teach.controller;

import com.teach.teach.common.R;
import com.teach.teach.common.RC;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.security.SecurityUser;
import com.teach.teach.enums.FileModule;
import com.teach.teach.service.FileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/file")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "File", description = "文件上传管理接口")
public class FileController {

    private final FileService fileService;

    private Long getCurrentUserId(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof SecurityUser) {
            SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();
            return securityUser.getUser().getId();
        }
        return null;
    }

    @PostMapping("/upload/avatar")
    @Operation(summary = "上传用户头像")
    public R<String> uploadAvatar(@RequestParam("file") MultipartFile file,
                                  Authentication authentication) {
        try {
            Long userId = getCurrentUserId(authentication);
            if (userId == null) {
                return R.error("用户未登录");
            }
            String fileUrl = fileService.uploadAvatar(file, userId);
            return R.success(fileUrl);
        } catch (Exception e) {
            log.error("头像上传失败", e);
            return R.error(e.getMessage());
        }
    }

    @PostMapping("/upload/article-cover")
    @Operation(summary = "上传文章封面")
    public R<String> uploadArticleCover(@RequestParam("file") MultipartFile file,
                                        @RequestParam(value = "articleId", required = false) Long articleId,
                                        Authentication authentication) {
        try {
            Long userId = getCurrentUserId(authentication);
            if (userId == null) {
                throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
            }
            String fileUrl = fileService.uploadArticleCover(file, articleId, userId);
            return R.success(fileUrl);
        } catch (Exception e) {
            log.error("文章封面上传失败", e);
            throw new BusinessException(e.getMessage());
        }
    }

    @PostMapping("/upload/video")
    @Operation(summary = "上传视频文件")
    public R<String> uploadVideo(@RequestParam("file") MultipartFile file,
                                 @RequestParam(value = "videoId", required = false) Long videoId,
                                 Authentication authentication) {
        try {
            Long userId = getCurrentUserId(authentication);
            if (userId == null) {
                throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
            }
            String fileUrl = fileService.uploadVideoFile(file, videoId, userId);
            return R.success(fileUrl);
        } catch (Exception e) {
            log.error("视频上传失败", e);
            throw new BusinessException(e.getMessage());
        }
    }

    @DeleteMapping("/{fileId}")
    @Operation(summary = "删除文件")
    public R<Void> deleteFile(@PathVariable Long fileId,
                              Authentication authentication) {
        try {
            fileService.deleteFile(fileId);
            return R.success();
        } catch (Exception e) {
            log.error("文件删除失败", e);
            return R.error(e.getMessage());
        }
    }
}