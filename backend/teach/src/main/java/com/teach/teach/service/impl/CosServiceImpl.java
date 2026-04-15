package com.teach.teach.service.impl;

import com.qcloud.cos.COSClient;
import com.qcloud.cos.model.ObjectMetadata;
import com.qcloud.cos.model.PutObjectRequest;
import com.teach.teach.common.RC;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.service.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class CosServiceImpl implements StorageService {
    private final COSClient cosClient;


    @Value("${tencent.cos.bucket-name}")
    private String bucketName;

    @Value("${tencent.cos.base-url}")
    private String baseUrl;

    /**
     * 上传文件并返回访问URL
     *
     * @param file 文件对象
     * @param path 存储路径（如 "article/covers/"）
     * @return 文件的公网访问URL
     */
    @Override
    public String uploadFile(MultipartFile file, String path) {
        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename.substring(originalFilename.indexOf("."));
        String fileName = path + UUID.randomUUID().toString().replace("-", "") + extension;
        try(InputStream inputStream = file.getInputStream()){
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentLength(file.getSize());
            metadata.setContentType(file.getContentType());

            //构造上传请求
            PutObjectRequest putObjectRequest = new PutObjectRequest(bucketName, fileName, inputStream, metadata);

            //执行上传
            cosClient.putObject(putObjectRequest);
            log.info("文件上传成功:{}",fileName);
            return baseUrl+"/"+fileName;
        }catch (Exception e){
            log.error("腾讯云 COS 上传失败", e);
            throw new BusinessException(RC.FILE_UPLOAD_ERROR.getCode(), "云存储服务异常");
        }
    }

    /**
     * 删除文件
     *
     * @param fileUrl 文件的全路径URL
     */
    @Override
    public void deleteFile(String fileUrl) {
        try {
            // 从 URL 中解析出 Key
            String key = fileUrl.replace(baseUrl + "/", "");
            cosClient.deleteObject(bucketName, key);
            log.info("文件删除成功: {}", key);
        } catch (Exception e) {
            log.error("腾讯云 COS 删除失败: {}", fileUrl, e);
        }
    }
}
