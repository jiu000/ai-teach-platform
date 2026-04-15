# 学科层（Subject Layer）Service 设计与实现指南

## 1. 概述
本文档详细描述了 AI 综合学习平台中“学科（Subject）”层的业务逻辑实现逻辑。学科作为 V2 版本的核心实体，关联了视频、文章、题目等多个模块。本设计旨在提供高性能（Redis 缓存）、高可靠（异常处理）及解耦（RabbitMQ）的服务层实现方案。

## 2. 核心 DTO 定义
在实现 Service 之前，需确保 DTO 结构对齐业务需求。

### 2.1 SubjectDTO (Record)
```java
package com.teach.teach.dto;

import java.io.Serializable;

/**
 * 学科数据传输对象（主要用于请求参数）
 * 不包含 id 字段，因为 id 为自增主键，不可由外部指定或更新
 */
public record SubjectDTO(
    String subjectName,
    String subjectCode,
    String description
) implements Serializable {}
```

---

## 3. 服务接口设计 (SubjectService)

```java
package com.teach.teach.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.teach.teach.dto.SubjectDTO.SubjectDTO;
import com.teach.teach.entity.Subject;

import java.util.List;

public interface SubjectService extends IService<Subject> {

    /**
     * 创建新学科
     * @param dto 学科信息
     * @return 新建学科ID
     */
    Long createSubject(SubjectDTO dto);

    /**
     * 更新学科信息
     * @param id 学科ID
     * @param dto 更新内容
     */
    void updateSubject(Long id, SubjectDTO dto);

    /**
     * 逻辑删除学科
     * @param id 学科ID
     */
    void deleteSubject(Long id);

    /**
     * 根据Code获取学科（高性能查询）
     * @param code 学科代码
     * @return SubjectDTO
     */
    SubjectDTO getSubjectByCode(String code);

    /**
     * 获取所有活跃学科（带 Redis 缓存）
     * @return 学科列表
     */
    List<SubjectDTO> listActiveSubjectsWithCache();

    /**
     * 清除学科相关缓存
     */
    void clearSubjectCache();
}
```

---

## 4. 业务逻辑实现 (SubjectServiceImpl)

### 4.1 核心依赖注入
```java
@Service
@Slf4j
public class SubjectServiceImpl extends ServiceImpl<SubjectMapper, Subject> implements SubjectService {

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private RedissonClient redissonClient;

    private static final String SUBJECT_CACHE_PREFIX = "cache:subject:";
    private static final String SUBJECT_LIST_KEY = SUBJECT_CACHE_PREFIX + "list:active";
    private static final String SUBJECT_TOPIC_EXCHANGE = "subject.topic.exchange";
}
```

### 4.2 创建学科逻辑
1. **输入处理**: 接收 `SubjectDTO`。由于 `Subject` 表的 `id` 字段为 **AUTO_INCREMENT**（自增主键），在创建操作中无需手动设置 ID，MyBatis-Plus 会在插入成功后自动回填 ID。
2. **业务唯一性校验**: 检查 **学科代码 (subject_code)** 是否重复。虽然主键不会重复，但业务上要求学科代码（如 `MATH`）必须唯一。
3. **数据持久化**: 调用 `mapper.insert()` 将学科信息存入数据库。
4. **缓存同步**: 插入成功后，必须调用 `clearSubjectCache()` 清除 Redis 缓存，确保后续查询能获取最新列表。
5. **异常处理**:
   - 若 `subject_code` 已存在，抛出 `new BusinessException(RC.SUBJECT_CODE_DUPLICATE)`。

---

## 5. SubjectServiceImpl 完整实现代码

以下是 `SubjectServiceImpl` 的完整业务逻辑实现参考：

```java
package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.common.RC;
import com.teach.teach.dto.SubjectDTO.SubjectDTO;
import com.teach.teach.entity.Subject;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.mapper.SubjectMapper;
import com.teach.teach.service.SubjectService;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@Slf4j
public class SubjectServiceImpl extends ServiceImpl<SubjectMapper, Subject> implements SubjectService {

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private RedissonClient redissonClient;

    private static final String SUBJECT_CACHE_KEY = "cache:subject:list:active";
    private static final String SUBJECT_LOCK_KEY = "lock:subject:operation";

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createSubject(SubjectDTO dto) {
        // 1. 业务唯一性校验 (subject_code)
        long count = this.count(new LambdaQueryWrapper<Subject>()
                .eq(Subject::getSubjectCode, dto.subjectCode()));
        if (count > 0) {
            throw new BusinessException(RC.SUBJECT_CODE_DUPLICATE);
        }

        // 2. 转换为实体 (ID由数据库自增生成)
        Subject subject = Subject.builder()
                .subjectName(dto.subjectName())
                .subjectCode(dto.subjectCode())
                .description(dto.description())
                .build();

        // 3. 持久化
        this.save(subject);

        // 4. 清除缓存
        clearSubjectCache();

        log.info("成功创建学科: {}, ID: {}", subject.getSubjectCode(), subject.getId());
        return subject.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSubject(Long id, SubjectDTO dto) {
        Subject existing = this.getById(id);
        if (existing == null) {
            throw new BusinessException(RC.DATA_NOT_FOUND, "学科不存在");
        }

        // 校验更新后的 Code 是否与他人冲突
        if (!existing.getSubjectCode().equals(dto.subjectCode())) {
            long count = this.count(new LambdaQueryWrapper<Subject>()
                    .eq(Subject::getSubjectCode, dto.subjectCode())
                    .ne(Subject::getId, id));
            if (count > 0) {
                throw new BusinessException(RC.SUBJECT_CODE_DUPLICATE);
            }
        }

        existing.setSubjectName(dto.subjectName());
        existing.setSubjectCode(dto.subjectCode());
        existing.setDescription(dto.description());

        this.updateById(existing);
        clearSubjectCache();
    }

    @Override
    public List<SubjectDTO> listActiveSubjectsWithCache() {
        // 1. 尝试从缓存获取
        String cacheData = redisTemplate.opsForValue().get(SUBJECT_CACHE_KEY);
        if (cacheData != null) {
            return JSONUtils.parseList(cacheData, SubjectDTO.class);
        }

        // 2. 缓存击穿保护
        RLock lock = redissonClient.getLock(SUBJECT_LOCK_KEY);
        try {
            if (lock.tryLock(10, 5, TimeUnit.SECONDS)) {
                // 3. 双重检查
                cacheData = redisTemplate.opsForValue().get(SUBJECT_CACHE_KEY);
                if (cacheData != null) {
                    return JSONUtils.parseList(cacheData, SubjectDTO.class);
                }

                // 4. 查询数据库
                List<SubjectDTO> list = this.list().stream()
                        .map(s -> new SubjectDTO(s.getSubjectName(), s.getSubjectCode(), s.getDescription()))
                        .collect(Collectors.toList());

                // 5. 写入缓存 (12小时过期)
                redisTemplate.opsForValue().set(SUBJECT_CACHE_KEY, JSONUtils.toJSONString(list), 12, TimeUnit.HOURS);
                return list;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
        return List.of();
    }

    @Override
    public void deleteSubject(Long id) {
        // 检查关联性逻辑 (此处需结合 Video/Article Service 检查，暂略)
        // boolean hasContent = videoService.hasContent(id) || articleService.hasContent(id);
        // if (hasContent) throw new BusinessException(RC.SUBJECT_IN_USE);

        this.removeById(id);
        clearSubjectCache();
    }

    @Override
    public void clearSubjectCache() {
        redisTemplate.delete(SUBJECT_CACHE_KEY);
    }

    @Override
    public SubjectDTO getSubjectByCode(String code) {
        Subject subject = this.getOne(new LambdaQueryWrapper<Subject>().eq(Subject::getSubjectCode, code));
        if (subject == null) {
            throw new BusinessException(RC.DATA_NOT_FOUND);
        }
        return new SubjectDTO(subject.getSubjectName(), subject.getSubjectCode(), subject.getDescription());
    }
}
```

---

## 6. 缓存与异步设计规范

### 5.1 Redis Key 设计
- 学科列表: `cache:subject:list:active` (Type: String/JSON)
- 单个学科详情: `cache:subject:detail:{code}` (Type: String/JSON)

### 5.2 RabbitMQ 消息定义
- **学科更新消息**:
  - Exchange: `subject.topic.exchange`
  - RoutingKey: `subject.event.updated`
  - Payload: `{"subjectId": 123, "type": "UPDATE", "timestamp": 1672531200000}`

---

## 6. 异常处理矩阵 (BusinessException + RC)

在 `RC.java` 中建议补充以下枚举项：

| 枚举名称 | 错误码 | 消息 | 说明 |
| :--- | :--- | :--- | :--- |
| `SUBJECT_NOT_FOUND` | 4041 | 学科不存在 | 查询 ID 或 Code 不存在时抛出 |
| `SUBJECT_CODE_DUPLICATE` | 4001 | 学科代码已存在 | 创建或更新 Code 冲突时抛出 |
| `SUBJECT_IN_USE` | 4002 | 学科正在使用中 | 存在关联视频/文章时禁止删除 |

## 8. 辅助工具类：JSONUtils 实现

为了支持 Redis 缓存中 Java 对象（及 Record 类型）的无缝转换，系统提供了 `JSONUtils` 工具类。

```java
package com.teach.teach.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * JSON 工具类 - 基于 Jackson 实现
 * 职责：提供对象与 JSON 字符串的相互转换，支持 Java 8 时间类型及泛型集合转换
 */
@Slf4j
public class JSONUtils {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    static {
        // 注册 JavaTimeModule 以支持 LocalDateTime 等 JSR310 类型
        objectMapper.registerModule(new JavaTimeModule());
        // 禁止将日期序列化为时间戳
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        // 忽略未知属性
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public static String toJSONString(Object obj) {
        if (obj == null) return null;
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            log.error("JSON 序列化失败", e);
            return null;
        }
    }

    public static <T> T parseObject(String json, Class<T> clazz) {
        if (json == null || json.isEmpty()) return null;
        try {
            return objectMapper.readValue(json, clazz);
        } catch (JsonProcessingException e) {
            log.error("JSON 反序列化失败", e);
            return null;
        }
    }

    public static <T> List<T> parseList(String json, Class<T> clazz) {
        if (json == null || json.isEmpty()) return null;
        try {
            JavaType type = objectMapper.getTypeFactory().constructCollectionType(List.class, clazz);
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            log.error("JSON 反序列化 List 失败", e);
            return null;
        }
    }
}
```
