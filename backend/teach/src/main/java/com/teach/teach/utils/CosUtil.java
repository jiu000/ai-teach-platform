package com.teach.teach.utils;

import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.qcloud.cos.model.PutObjectRequest;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.region.Region;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.qcloud.cos.model.ObjectMetadata;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.UUID;

@Component
@Slf4j
public class CosUtil {

    @Value("${tencent.cos.secret-id}")
    private String secretId;

    @Value("${tencent.cos.secret-key}")
    private String secretKey;

    @Value("${tencent.cos.region}")
    private String region;

    @Value("${tencent.cos.bucket-name}")
    private String bucketName;

    @Value("${tencent.cos.base-url}")
    private String baseUrl;

    private COSClient cosClient;

    @PostConstruct
    public void init() {
        COSCredentials cred = new BasicCOSCredentials(secretId, secretKey);
        ClientConfig clientConfig = new ClientConfig(new Region(region));
        cosClient = new COSClient(cred, clientConfig);
        log.info("COS客户端初始化完成");
    }

    /**
     * 上传文件到cos
     */
    public String uploadFile(MultipartFile file,String folder){
        try {
            String originalFilename = file.getOriginalFilename();
            String extension = getFileExtension(originalFilename);
            String key = folder + UUID.randomUUID().toString() + "." + extension;

            InputStream inputStream = file.getInputStream();
            PutObjectRequest putObjectRequest = new PutObjectRequest(bucketName, key, inputStream, null);
            PutObjectResult putObjectResult = cosClient.putObject(putObjectRequest);

            log.info("文件上传成功: {}", key);
            return baseUrl + "/" + key;

        } catch (Exception e) {
            log.error("文件上传失败", e);
            throw new RuntimeException("文件上传失败: " + e.getMessage());
        }
    }

    /**
     * 上传字节数组到COS
     * @param data 文件字节数组
     * @param folder 存储文件夹路径
     * @param extension 文件扩展名（如 jpg, png）
     * @return 文件访问URL
     */
    public String uploadBytes(byte[] data, String folder, String extension) {
        try {
            String key = folder + UUID.randomUUID().toString() + "." + extension;
            ByteArrayInputStream inputStream = new ByteArrayInputStream(data);
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentLength(data.length);
            metadata.setContentType("image/" + extension);
            PutObjectRequest putObjectRequest = new PutObjectRequest(bucketName, key, inputStream, metadata);
            cosClient.putObject(putObjectRequest);
            log.info("字节数组上传成功: {}", key);
            return baseUrl + "/" + key;
        } catch (Exception e) {
            log.error("字节数组上传失败", e);
            throw new RuntimeException("字节数组上传失败: " + e.getMessage());
        }
    }

    /**
     * 删除COS文件
     * @param fileKey 文件key
     */
    public void deleteFile(String fileKey) {
        try {
            cosClient.deleteObject(bucketName, fileKey);
            log.info("文件删除成功: {}", fileKey);
        } catch (Exception e) {
            log.error("文件删除失败: {}", fileKey, e);
        }
    }

    /**
     * 获取文件扩展名
     */
    private String getFileExtension(String filename) {
        if (filename == null || filename.lastIndexOf(".") == -1) {
            return "";
        }
        return filename.substring(filename.lastIndexOf(".") + 1).toLowerCase();
    }

    /**
     * 销毁客户端
     */
    public void destroy() {
        if (cosClient != null) {
            cosClient.shutdown();
        }
    }
}
