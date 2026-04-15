# 腾讯云 COS 对象存储集成指南

## 1. 概述
为了支持视频资源中心（Video Center）和文章封面（Article Cover）的多媒体存储需求，系统集成腾讯云 COS（Cloud Object Storage）。该方案提供高可用、低成本的云端存储能力。

## 2. 环境准备

### 2.1 依赖配置 (pom.xml)
在 `pom.xml` 中添加腾讯云 COS SDK 依赖：

```xml
<dependency>
    <groupId>com.qcloud</groupId>
    <artifactId>cos_api</artifactId>
    <version>5.6.155</version>
</dependency>
```

### 2.2 配置信息 (application-dev.yml)
在配置文件中添加腾讯云相关参数：

```yaml
tencent:
  cos:
    secret-id: ${COS_SECRET_ID}    # 腾讯云控制台获取
    secret-key: ${COS_SECRET_KEY}  # 腾讯云控制台获取
    region: ap-shanghai            # 存储桶地域，如 ap-shanghai, ap-guangzhou
    bucket-name: ai-teach-123456   # 存储桶名称（格式：name-appid）
    base-url: https://ai-teach-123456.cos.ap-shanghai.myqcloud.com # 访问域名
```

---

## 3. 核心代码实现

### 3.1 配置类 (CosConfig.java)
负责初始化 `COSClient` 实例。

```java
package com.teach.teach.config;

import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.qcloud.cos.region.Region;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CosConfig {

    @Value("${tencent.cos.secret-id}")
    private String secretId;

    @Value("${tencent.cos.secret-key}")
    private String secretKey;

    @Value("${tencent.cos.region}")
    private String regionName;

    @Bean
    public COSClient cosClient() {
        COSCredentials cred = new BasicCOSCredentials(secretId, secretKey);
        ClientConfig clientConfig = new ClientConfig(new Region(regionName));
        return new COSClient(cred, clientConfig);
    }
}
```

### 3.2 服务层 (StorageService & CosServiceImpl)
定义统一的存储接口，方便后续扩展（如更换为 MinIO 或 OSS）。

#### 接口定义:
```java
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
```

#### 实现类:
```java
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

    @Override
    public String uploadFile(MultipartFile file, String path) {
        // 1. 生成唯一文件名
        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        String fileName = path + UUID.randomUUID().toString().replace("-", "") + extension;

        try (InputStream inputStream = file.getInputStream()) {
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentLength(file.getSize());
            metadata.setContentType(file.getContentType());

            // 2. 构造上传请求
            PutObjectRequest putObjectRequest = new PutObjectRequest(bucketName, fileName, inputStream, metadata);
            
            // 3. 执行上传
            cosClient.putObject(putObjectRequest);
            
            log.info("文件上传成功: {}", fileName);
            return baseUrl + "/" + fileName;
        } catch (Exception e) {
            log.error("腾讯云 COS 上传失败", e);
            throw new BusinessException(RC.FILE_UPLOAD_ERROR, "云存储服务异常");
        }
    }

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
```

---

## 4. 业务应用示例 (Article封面上传)

在 `ArticleController` 中使用：

```java
@PostMapping("/upload/cover")
public R<String> uploadCover(@RequestParam("file") MultipartFile file) {
    // 调用通用存储服务，指定路径为 article/covers/
    String url = storageService.uploadFile(file, "article/covers/");
    return R.success(url);
}
```

## 5. TODOLIST (对象存储)
- [ ] 在 `pom.xml` 中添加 `cos_api` 依赖。
- [ ] 在环境变量或 `application-dev.yml` 中配置 `SecretId` 和 `SecretKey`。
- [ ] 创建 `CosConfig` 配置类。
- [ ] 实现 `StorageService` 接口，确保多媒体模块可直接调用。
- [ ] **安全建议**: 生产环境建议使用 STS 临时密钥授权，避免永久密钥泄露。
