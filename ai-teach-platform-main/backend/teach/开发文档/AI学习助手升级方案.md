# AI 学习助手升级 — 后端修改方案

> 本文档描述 AI 学习助手升级为支持「历史会话」功能所需的后端修改。
> 当前前端已使用 `localStorage` 实现本地会话持久化，以下方案为**服务端持久化**，可实现跨设备同步和数据安全。

---

## 一、数据库变更

### 1.1 新增表：`ai_conversation`（AI 会话表）

```sql
CREATE TABLE `ai_conversation` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '会话ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
  `title` VARCHAR(100) NOT NULL DEFAULT '新对话' COMMENT '会话标题（取首条用户消息前20字）',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新时间',
  `deleted_at` DATETIME DEFAULT NULL COMMENT '软删除时间',
  `deleted_by` BIGINT UNSIGNED DEFAULT NULL COMMENT '执行软删除的用户ID',
  PRIMARY KEY (`id`),
  INDEX `idx_user_id` (`user_id`),
  INDEX `idx_updated_at` (`updated_at` DESC),
  INDEX `idx_deleted_at` (`deleted_at`),
  CONSTRAINT `fk_ai_conversation_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 助手会话表';
```

### 1.2 新增表：`ai_message`（AI 消息表）

```sql
CREATE TABLE `ai_message` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '消息ID',
  `conversation_id` BIGINT UNSIGNED NOT NULL COMMENT '所属会话ID',
  `role` ENUM('user', 'assistant') NOT NULL COMMENT '消息角色：user=用户, assistant=AI',
  `content` TEXT NOT NULL COMMENT '消息内容（Markdown 格式）',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  INDEX `idx_conversation_id` (`conversation_id`),
  CONSTRAINT `fk_ai_message_conversation` FOREIGN KEY (`conversation_id`) REFERENCES `ai_conversation` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 助手消息表';
```

---

## 二、后端代码变更

### 2.1 新增 Entity

#### `AiConversation.java`

```java
package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("ai_conversation")
public class AiConversation {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String title;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private LocalDateTime deletedAt;

    private Long deletedBy;
}
```

#### `AiMessage.java`

```java
package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("ai_message")
public class AiMessage {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long conversationId;

    /** user / assistant */
    private String role;

    private String content;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
```

### 2.2 新增 Mapper

#### `AiConversationMapper.java`

```java
package com.teach.teach.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.teach.teach.entity.AiConversation;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AiConversationMapper extends BaseMapper<AiConversation> {
}
```

#### `AiMessageMapper.java`

```java
package com.teach.teach.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.teach.teach.entity.AiMessage;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AiMessageMapper extends BaseMapper<AiMessage> {
}
```

### 2.3 新增 DTO

#### `AiConversationVO.java`（返回给前端的会话列表项）

```java
package com.teach.teach.vo;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AiConversationVO {
    private Long id;
    private String title;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

#### `AiMessageVO.java`（返回给前端的消息）

```java
package com.teach.teach.vo;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AiMessageVO {
    private Long id;
    private String role;
    private String content;
    private LocalDateTime createdAt;
}
```

#### `CreateConversationRequest.java`

```java
package com.teach.teach.dto;

public record CreateConversationRequest(
    String title
) {}
```

#### `AiChatRequest.java`（升级后的请求体，含 conversationId）

```java
package com.teach.teach.dto;

import jakarta.validation.constraints.NotBlank;

public record AiChatRequest(
    Long conversationId,  // 可选，为空则自动创建新会话
    @NotBlank String question
) {}
```

### 2.4 新增 Service

#### `AiConversationService.java`

```java
package com.teach.teach.service;

import com.teach.teach.entity.AiConversation;
import com.teach.teach.vo.AiConversationVO;
import com.teach.teach.vo.AiMessageVO;
import java.util.List;

public interface AiConversationService {

    /** 获取当前用户的会话列表（按更新时间倒序） */
    List<AiConversationVO> listConversations(Long userId);

    /** 创建新会话，返回会话ID */
    Long createConversation(Long userId, String title);

    /** 获取会话下的所有消息 */
    List<AiMessageVO> getMessages(Long userId, Long conversationId);

    /** 删除会话（软删除） */
    void deleteConversation(Long userId, Long conversationId);

    /** 更新会话标题 */
    void updateTitle(Long userId, Long conversationId, String title);

    /** 保存一条消息到会话中 */
    void saveMessage(Long conversationId, String role, String content);

    /** 更新会话的 updatedAt */
    void touchConversation(Long conversationId);
}
```

#### `AiConversationServiceImpl.java`

```java
package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.teach.teach.common.RC;
import com.teach.teach.entity.AiConversation;
import com.teach.teach.entity.AiMessage;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.mapper.AiConversationMapper;
import com.teach.teach.mapper.AiMessageMapper;
import com.teach.teach.service.AiConversationService;
import com.teach.teach.vo.AiConversationVO;
import com.teach.teach.vo.AiMessageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AiConversationServiceImpl implements AiConversationService {

    private final AiConversationMapper conversationMapper;
    private final AiMessageMapper messageMapper;

    @Override
    public List<AiConversationVO> listConversations(Long userId) {
        List<AiConversation> list = conversationMapper.selectList(
            new LambdaQueryWrapper<AiConversation>()
                .eq(AiConversation::getUserId, userId)
                .orderByDesc(AiConversation::getUpdatedAt)
        );
        return list.stream().map(c -> {
            AiConversationVO vo = new AiConversationVO();
            BeanUtils.copyProperties(c, vo);
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public Long createConversation(Long userId, String title) {
        AiConversation conv = new AiConversation();
        conv.setUserId(userId);
        conv.setTitle(title != null ? title : "新对话");
        conversationMapper.insert(conv);
        return conv.getId();
    }

    @Override
    public List<AiMessageVO> getMessages(Long userId, Long conversationId) {
        // 校验会话归属
        AiConversation conv = conversationMapper.selectById(conversationId);
        if (conv == null || conv.getDeletedAt() != null) {
            throw new BusinessException(RC.AI_CONVERSATION_NOT_FOUND);
        }
        if (!conv.getUserId().equals(userId)) {
            throw new BusinessException(RC.AI_CONVERSATION_ACCESS_DENIED);
        }

        List<AiMessage> messages = messageMapper.selectList(
            new LambdaQueryWrapper<AiMessage>()
                .eq(AiMessage::getConversationId, conversationId)
                .orderByAsc(AiMessage::getCreatedAt)
        );
        return messages.stream().map(m -> {
            AiMessageVO vo = new AiMessageVO();
            BeanUtils.copyProperties(m, vo);
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteConversation(Long userId, Long conversationId) {
        AiConversation conv = conversationMapper.selectById(conversationId);
        if (conv == null || conv.getDeletedAt() != null) {
            throw new BusinessException(RC.AI_CONVERSATION_NOT_FOUND);
        }
        if (!conv.getUserId().equals(userId)) {
            throw new BusinessException(RC.AI_CONVERSATION_ACCESS_DENIED);
        }
        conversationMapper.deleteById(conversationId); // MyBatis-Plus @TableLogic 软删除
    }

    @Override
    @Transactional
    public void updateTitle(Long userId, Long conversationId, String title) {
        if (title == null || title.trim().isEmpty()) {
            throw new BusinessException(RC.AI_CONVERSATION_TITLE_INVALID);
        }

        AiConversation conv = conversationMapper.selectById(conversationId);
        if (conv == null || conv.getDeletedAt() != null) {
            throw new BusinessException(RC.AI_CONVERSATION_NOT_FOUND);
        }
        if (!conv.getUserId().equals(userId)) {
            throw new BusinessException(RC.AI_CONVERSATION_ACCESS_DENIED);
        }

        conv.setTitle(title);
        conversationMapper.updateById(conv);
    }

    @Override
    @Transactional
    public void saveMessage(Long conversationId, String role, String content) {
        AiMessage msg = new AiMessage();
        msg.setConversationId(conversationId);
        msg.setRole(role);
        msg.setContent(content);
        messageMapper.insert(msg);
    }

    @Override
    public void touchConversation(Long conversationId) {
        AiConversation conv = conversationMapper.selectById(conversationId);
        if (conv != null) {
            conv.setUpdatedAt(LocalDateTime.now());
            conversationMapper.updateById(conv);
        }
    }
}
```

### 2.5 新增/修改 Controller

#### `AiConversationController.java`（新增）

```java
package com.teach.teach.controller;

import com.teach.teach.common.R;
import com.teach.teach.common.RC;
import com.teach.teach.dto.CreateConversationRequest;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.security.SecurityUser;
import com.teach.teach.service.AiConversationService;
import com.teach.teach.vo.AiConversationVO;
import com.teach.teach.vo.AiMessageVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ai/conversations")
@RequiredArgsConstructor
@Slf4j
public class AiConversationController {

    private final AiConversationService conversationService;
    private static final String LOG_PREFIX = "[AiConversationController]";

    /**
     * 获取当前登录用户ID
     */
    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof SecurityUser) {
            SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();
            return securityUser.getUser().getId();
        }
        throw new BusinessException(RC.USER_NOT_LOGIN);
    }

    /** 获取当前用户的会话列表 */
    @GetMapping
    public R<List<AiConversationVO>> listConversations() {
        Long userId = getCurrentUserId();
        log.info("{} 用户 {} 获取会话列表", LOG_PREFIX, userId);
        return R.success(conversationService.listConversations(userId));
    }

    /** 创建新会话 */
    @PostMapping
    public R<Long> createConversation(@RequestBody(required = false) CreateConversationRequest request) {
        Long userId = getCurrentUserId();
        String title = request != null ? request.title() : null;
        log.info("{} 用户 {} 创建新会话，标题: {}", LOG_PREFIX, userId, title);
        return R.success(conversationService.createConversation(userId, title));
    }

    /** 获取会话的消息列表 */
    @GetMapping("/{conversationId}/messages")
    public R<List<AiMessageVO>> getMessages(@PathVariable Long conversationId) {
        Long userId = getCurrentUserId();
        log.info("{} 用户 {} 获取会话 {} 的消息列表", LOG_PREFIX, userId, conversationId);
        return R.success(conversationService.getMessages(userId, conversationId));
    }

    /** 删除会话 */
    @DeleteMapping("/{conversationId}")
    public R<String> deleteConversation(@PathVariable Long conversationId) {
        Long userId = getCurrentUserId();
        log.info("{} 用户 {} 删除会话 {}", LOG_PREFIX, userId, conversationId);
        conversationService.deleteConversation(userId, conversationId);
        return R.success("会话删除成功");
    }

    /** 重命名会话 */
    @PutMapping("/{conversationId}/title")
    public R<String> updateTitle(
        @PathVariable Long conversationId,
        @RequestBody CreateConversationRequest request
    ) {
        Long userId = getCurrentUserId();
        log.info("{} 用户 {} 修改会话 {} 标题为: {}", LOG_PREFIX, userId, conversationId, request.title());
        conversationService.updateTitle(userId, conversationId, request.title());
        return R.success("会话标题修改成功");
    }
}
```

### 2.6 修改 `HomeAiAssistantController.java` 和 `HomeAiAssistantServiceImpl.java`

#### 修改 `HomeAiChatRequest.java`（添加 conversationId 参数）

```java
package com.teach.teach.dto;

import jakarta.validation.constraints.NotBlank;

public record HomeAiChatRequest(
        @NotBlank(message = "问题不能为空")
        String question,
        Long conversationId  // 可选，为空则自动创建新会话
) {
}
```

#### 修改 `HomeAiAssistantController.java`

```java
package com.teach.teach.controller;

import com.teach.teach.common.RC;
import com.teach.teach.dto.HomeAiChatRequest;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.security.SecurityUser;
import com.teach.teach.service.HomeAiAssistantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/ai")
@Slf4j
@RequiredArgsConstructor
@Tag(name = "Home AI Assistant", description = "首页 AI 学习助手接口")
public class HomeAiAssistantController {
    private final HomeAiAssistantService homeAiAssistantService;

    /**
     * 获取当前登录用户ID
     */
    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof SecurityUser) {
            SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();
            return securityUser.getUser().getId();
        }
        throw new BusinessException(RC.USER_NOT_LOGIN);
    }

    @PostMapping(value = "/home-chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "首页 AI 助手对话", description = "根据用户问题推荐平台相关文章/视频/课程")
    public SseEmitter chat(@Valid @RequestBody HomeAiChatRequest request) {
        Long userId = getCurrentUserId();
        log.info("[HomeAiAssistant] 用户 {} 发起对话，question: {}, conversationId: {}",
                userId, request.question(), request.conversationId());
        return homeAiAssistantService.chat(userId, request.question(), request.conversationId());
    }
}
```

#### 修改 `HomeAiAssistantService.java` 接口

```java
package com.teach.teach.service;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface HomeAiAssistantService {
    /**
     * 根据用户问题检索平台资源并流式返回 AI 推荐
     *
     * @param userId 用户ID
     * @param question 用户问题
     * @param conversationId 会话ID（可选，为空则自动创建新会话）
     * @return SseEmitter 流式响应
     */
    SseEmitter chat(Long userId, String question, Long conversationId);
}
```

#### 修改 `HomeAiAssistantServiceImpl.java`（添加会话持久化）

在 Service 实现类中注入 `AiConversationService`，并在流式对话结束时自动持久化消息：

```java
@Service
@Slf4j
@RequiredArgsConstructor
public class HomeAiAssistantServiceImpl implements HomeAiAssistantService {
    private final ChatClient.Builder chatClientBuilder;
    private final ArticleMapper articleMapper;
    private final VideoMapper videoMapper;
    private final CourseMapper courseMapper;
    private final AiConversationService conversationService;  // 新增注入

    @Override
    public SseEmitter chat(Long userId, String question, Long conversationId) {
        // 如果没有传入 conversationId，自动创建新会话
        Long finalConversationId = conversationId;
        if (finalConversationId == null) {
            // 使用问题前20个字符作为标题
            String title = question.length() > 20 ? question.substring(0, 20) + "..." : question;
            finalConversationId = conversationService.createConversation(userId, title);
            log.info("[HomeAiAssistant] 自动创建新会话，conversationId: {}", finalConversationId);
        }

        // ... 查询资源代码保持不变 ...

        SseEmitter emitter = new SseEmitter(120_000L);
        ChatClient chatClient = chatClientBuilder.build();

        // 用于拼接完整的 AI 响应
        StringBuilder fullResponse = new StringBuilder();
        Long conversationIdForCallback = finalConversationId;

        try {
            Flux<String> flux = chatClient.prompt()
                    .system(systemPrompt)
                    .user(question)
                    .stream()
                    .content();

            flux.subscribe(
                    // onNext: 每收到一段文本，发送 SSE 事件并拼接响应
                    token -> {
                        try {
                            fullResponse.append(token);  // 拼接完整响应
                            emitter.send(SseEmitter.event().data(token));
                        } catch (IOException e) {
                            log.warn("[HomeAiAssistant] SSE 发送失败: {}", e.getMessage());
                            emitter.completeWithError(e);
                        }
                    },
                    // onError: AI 调用出错
                    error -> {
                        log.error("[HomeAiAssistant] AI 调用异常: {}", error.getMessage(), error);
                        try {
                            emitter.send(SseEmitter.event()
                                    .name("error")
                                    .data("AI 服务暂时不可用，请稍后重试"));
                        } catch (IOException e) {
                            log.warn("[HomeAiAssistant] 错误事件发送失败");
                        }
                        emitter.complete();
                    },
                    // onComplete: 流结束，持久化消息到数据库
                    () -> {
                        try {
                            // 持久化用户消息
                            conversationService.saveMessage(conversationIdForCallback, "user", question);
                            // 持久化 AI 回复（完整响应）
                            conversationService.saveMessage(conversationIdForCallback, "assistant", fullResponse.toString());
                            // 更新会话的最后更新时间
                            conversationService.touchConversation(conversationIdForCallback);

                            log.info("[HomeAiAssistant] 会话 {} 消息已持久化", conversationIdForCallback);

                            emitter.send(SseEmitter.event()
                                    .name("done")
                                    .data("[DONE]"));
                        } catch (IOException e) {
                            log.warn("[HomeAiAssistant] 完成事件发送失败");
                        } catch (Exception e) {
                            log.error("[HomeAiAssistant] 消息持久化失败: {}", e.getMessage(), e);
                        }
                        emitter.complete();
                    }
            );
        } catch (Exception e) {
            log.error("[HomeAiAssistant] 创建流式请求失败: {}", e.getMessage(), e);
            emitter.completeWithError(e);
        }
        return emitter;
    }
}
```

**关键改动说明：**

1. **自动创建会话**：如果前端未传 `conversationId`，后端自动创建新会话
2. **拼接完整响应**：使用 `StringBuilder fullResponse` 在流式传输过程中拼接完整的 AI 回复
3. **持久化时机**：在 `onComplete` 回调中，流结束后立即持久化用户消息和 AI 回复
4. **异常处理**：持久化失败不影响 SSE 流的正常完成，只记录错误日志

### 2.7 安全配置

在 `SecurityConfig.java` 中确保 `/api/ai/conversations/**` 路径需要认证：

```java
// 该路径已被默认的 authenticated() 规则覆盖
// 如果有特殊白名单配置，确保不要将其加入白名单
```

---

## 三、API 接口总览

| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| `GET` | `/api/ai/conversations` | 获取当前用户的会话列表 | 需要 |
| `POST` | `/api/ai/conversations` | 创建新会话 | 需要 |
| `GET` | `/api/ai/conversations/{id}/messages` | 获取会话的消息列表 | 需要 |
| `DELETE` | `/api/ai/conversations/{id}` | 删除会话（软删除） | 需要 |
| `PUT` | `/api/ai/conversations/{id}/title` | 修改会话标题 | 需要 |
| `POST` | `/api/ai/home-chat` | AI 流式对话（SSE，已有） | 需要 |

---

## 四、前端对接说明（已完成部分）

当前前端 `AiChat.vue` 已使用 `localStorage` 实现本地会话管理。若后端实现上述接口后，前端需做以下调整：

1. **初始化时**：调用 `GET /api/ai/conversations` 加载会话列表，替代 `localStorage` 读取
2. **新建对话**：调用 `POST /api/ai/conversations` 获取服务端 `conversationId`
3. **切换会话**：调用 `GET /api/ai/conversations/{id}/messages` 加载历史消息
4. **删除会话**：调用 `DELETE /api/ai/conversations/{id}`
5. **发送消息后**：将 `conversationId` 传入 `/api/ai/home-chat` 请求体，由后端自动持久化
6. **移除** `localStorage` 相关逻辑

---

## 五、实施步骤建议

1. **第一阶段（当前已完成）**：前端使用 `localStorage` 实现本地会话管理，无需后端改动
2. **第二阶段**：执行 SQL 建表 → 创建 Entity/Mapper → 实现 Service → 实现 Controller
3. **第三阶段**：修改 `HomeAiAssistantServiceImpl`，在流式对话结束后自动持久化消息
4. **第四阶段**：前端对接服务端 API，移除 `localStorage` 逻辑
