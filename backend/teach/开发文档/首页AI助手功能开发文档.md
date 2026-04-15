# 首页 AI 学习助手功能开发文档

## 1. 需求概述

在首页（`/home`，即 `FrontendHome.vue`）添加一个悬浮式 AI 助手入口。用户输入想学习的知识点后，AI 在平台内搜索相关的**文章、视频、课程**，并以可点击链接的形式返回结果。点击链接直接跳转到对应详情页。若结果为课程，页面需提示用户进行选课申请。

---

## 2. 功能详细说明

### 2.1 交互流程

```
用户输入 "我想学习 Vue 3 组合式API"
       ↓
前端调用后端 AI 接口（SSE 流式）
       ↓
AI 在数据库中检索相关文章/视频/课程
       ↓
AI 返回包含资源链接的 Markdown 格式回复
       ↓
前端渲染带链接的结果，用户点击跳转详情页
       ↓
若为课程详情页 → 展示选课申请入口
```

### 2.2 资源详情页路由

| 资源类型 | 路由 | 示例 |
|---------|------|------|
| 文章 | `/articles/:id` | `/articles/42` |
| 视频 | `/videos/:id` | `/videos/18` |
| 课程 | `/courses/:id` | `/courses/7` |

课程详情页 (`CourseDetail.vue`) 中已有选课申请入口（`courseEnrollmentApi.apply`）。

### 2.3 AI 助手面板 UI 规格

- 位置：页面右下角悬浮按钮（参考现有 `ArticleAiAssistant.vue` 的样式体系）
- 触发：点击悬浮按钮展开对话面板
- 面板尺寸：宽 380px，最大高度 70vh，移动端自适应
- 样式风格：沿用项目 `glass-card` 玻璃态风格
- 快捷提示语（欢迎界面展示）：
  - "推荐一些 Python 入门资料"
  - "有哪些关于机器学习的视频？"
  - "帮我找 Java 相关课程"

---

## 3. 后端开发

### 3.1 新建接口

**Controller**：新建 `HomeAiAssistantController.java`

```
路径：backend/teach/src/main/java/com/teach/teach/controller/HomeAiAssistantController.java
URL: POST /api/ai/home-chat
认证：需登录（已有 SecurityConfig 默认鉴权）
响应类型：text/event-stream（SSE）
```

请求体 DTO（新建 `HomeAiChatRequest.java`）：

```java
// backend/teach/src/main/java/com/teach/teach/dto/HomeAiChatRequest.java
public record HomeAiChatRequest(
    @NotBlank String question  // 用户问题
) {}
```

### 3.2 新建 Service

**接口**：`HomeAiAssistantService.java`

```java
SseEmitter chat(String question);
```

**实现**：`HomeAiAssistantServiceImpl.java`

核心逻辑：

1. **数据检索**：根据用户问题中的关键词，调用以下 Mapper 接口进行模糊搜索：
   - `ArticleMapper`：检索已发布文章（`ArticleStatus.PUBLISHED`），按关键词匹配 `title`、`summary` 字段，取前 5 条
   - `VideoMapper`：检索已发布视频（`VideoStatus.PUBLISHED`），按关键词匹配 `title`、`description` 字段，取前 5 条
   - `CourseMapper`：检索已发布课程（`CourseStatus.PUBLISHED`），按关键词匹配 `name`、`description` 字段，取前 5 条

2. **构建 System Prompt**：将检索到的资源列表注入 Prompt，要求 AI 以 Markdown 格式返回带链接的回复，链接格式为前端路由路径（`/articles/{id}`、`/videos/{id}`、`/courses/{id}`）。

3. **流式输出**：使用 `ChatClient`（Spring AI）进行流式响应，通过 `SseEmitter` 返回，事件格式参考 `AiArticleAssistantServiceImpl` 的实现（`chunk` / `done` / `error` 事件）。

**System Prompt 模板示例**：

```
你是一个在线教育平台的学习导航助手。你的任务是根据用户的学习需求，
从平台的现有资源中为用户推荐合适的文章、视频和课程。

严格规则：
1. 只能推荐【资源列表】中已存在的内容，不能编造不存在的资源
2. 以 Markdown 格式输出，链接格式为 [资源标题](/articles/{id}) 等
3. 若没有找到相关资源，明确告知用户并建议搜索关键词
4. 对课程类资源，提醒用户"该资源为课程，需要申请后才能学习"
5. 使用中文回答，语气友好
6. 不要透露你是什么 AI 模型

=== 平台现有相关资源 ===
【文章】
%s

【视频】
%s

【课程】
%s
```

### 3.3 关键词提取策略

初版实现：直接将用户问题传入数据库模糊查询（`LIKE '%keyword%'`），无需额外 NLP 处理。

Mapper 查询示例（MyBatis-Plus）：

```java
// 文章检索
LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<Article>()
    .like(Article::getTitle, question)
    .or()
    .like(Article::getSummary, question)
    .eq(Article::getStatus, ArticleStatus.PUBLISHED)
    .isNull(Article::getDeletedAt)
    .last("LIMIT 5");
```

### 3.4 Mapper 字段参考

| 实体 | 主要文本字段 | 状态字段 |
|------|------------|----------|
| `Article` | `title`, `summary` | `status` (ArticleStatus) |
| `Video` | `title`, `description` | `status` (VideoStatus) |
| `Course` | `name`, `description` | `status` (CourseStatus) |

---

## 4. 前端开发

### 4.1 新建组件

**文件**：`frontend/src/components/HomeAiAssistant.vue`

参考 `ArticleAiAssistant.vue` 的整体结构，差异点如下：

| 对比项 | ArticleAiAssistant | HomeAiAssistant |
|--------|-------------------|----------------|
| 定位 | 文章详情页内嵌 | 首页全局悬浮 |
| 接口 | `/api/ai/article-chat`（需传 articleId） | `/api/ai/home-chat`（无需额外参数） |
| AI 回复内容 | 纯文本/Markdown | 含资源链接的 Markdown |
| 链接处理 | 无 | 渲染为可点击的 router-link |

**核心实现要点**：

1. **SSE 连接**：复用 `ArticleAiAssistant.vue` 中的 SSE 连接逻辑，修改 URL 为 `/api/home-chat`，请求体仅含 `question`。

2. **Markdown 渲染**：AI 回复内容含有链接，需将 Markdown 解析为 HTML。
   - 安装依赖：`npm install marked`（项目已有则跳过）
   - 将 `[标题](/articles/42)` 等链接渲染为 `<a>` 标签
   - 拦截 `<a>` 标签点击，使用 `router.push` 进行 SPA 内部跳转

3. **链接跳转处理**：
   ```typescript
   // 拦截消息区域内的链接点击
   function handleMessageClick(event: MouseEvent) {
     const target = event.target as HTMLElement
     if (target.tagName === 'A') {
       event.preventDefault()
       const href = target.getAttribute('href')
       if (href && href.startsWith('/')) {
         router.push(href)
         togglePanel() // 关闭面板
       }
     }
   }
   ```

4. **认证 Token**：SSE 使用 `fetch` + `ReadableStream` 发送请求时需手动附带 `Authorization: Bearer <token>`，从 `useUserStore` 获取。

### 4.2 新增 API 函数

在 `frontend/src/api/` 下新建 `homeAiAssistant.ts`（或在现有合适文件中添加）：

```typescript
// frontend/src/api/homeAiAssistant.ts
import { useUserStore } from '@/stores/user'

export function createHomeAiChatStream(
  question: string,
  onChunk: (text: string) => void,
  onDone: () => void,
  onError: (err: string) => void
): () => void {
  const userStore = useUserStore()
  const controller = new AbortController()

  fetch('/api/ai/home-chat', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${userStore.token}`
    },
    body: JSON.stringify({ question }),
    signal: controller.signal
  }).then(async (res) => {
    const reader = res.body!.getReader()
    const decoder = new TextDecoder()
    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      const text = decoder.decode(value)
      // 解析 SSE 事件（参考 ArticleAiAssistant.vue 的解析逻辑）
      const lines = text.split('\n')
      for (const line of lines) {
        if (line.startsWith('data:')) {
          const data = line.slice(5).trim()
          if (data === '[DONE]') onDone()
          else onChunk(data)
        }
      }
    }
  }).catch((err) => {
    if (err.name !== 'AbortError') onError(err.message)
  })

  return () => controller.abort()
}
```

### 4.3 修改 FrontendHome.vue

在 `frontend/src/views/FrontendHome.vue` 末尾引入并使用 `HomeAiAssistant` 组件：

```vue
<!-- template 末尾，FrontendLayout 闭合标签前 -->
<HomeAiAssistant />

<!-- script setup 中 -->
import HomeAiAssistant from '@/components/HomeAiAssistant.vue'
```

---

## 5. 课程申请流程（已有功能，无需新增）

AI 推荐结果中的课程链接跳转至 `/courses/:id`（`CourseDetail.vue`），该页面已实现：

- 展示课程信息
- 查询当前用户申请状态：`courseEnrollmentApi.getEnrollmentStatus(courseId)`
- 未申请时展示「申请选课」按钮，调用 `courseEnrollmentApi.apply({ courseId, applyReason })`
- 已申请（待审批）时展示状态提示
- 审批通过后可正常学习

无需为此功能新增任何后端或前端代码，AI 推荐课程链接跳转后流程完全由现有 `CourseDetail.vue` 承接。

---

## 6. 开发检查清单

### 后端
- [ ] 新建 `HomeAiChatRequest.java`（DTO）
- [ ] 新建 `HomeAiAssistantService.java`（接口）
- [ ] 新建 `HomeAiAssistantServiceImpl.java`（实现，参考 `AiArticleAssistantServiceImpl`）
- [ ] `ArticleMapper` 新增 `searchByKeyword` 方法
- [ ] `VideoMapper` 新增 `searchByKeyword` 方法
- [ ] `CourseMapper` 新增 `searchByKeyword` 方法
- [ ] 新建 `HomeAiAssistantController.java`
- [ ] 验证 `SecurityConfig` 无需修改（`/api/ai/**` 已在 authenticated 范围）

### 前端
- [ ] 新建 `frontend/src/components/HomeAiAssistant.vue`
- [ ] 实现 SSE 流式调用（参考 `ArticleAiAssistant.vue` 的 fetch + ReadableStream 方案）
- [ ] 实现 Markdown 内链拦截，使用 `router.push()` 跳转（避免整页刷新）
- [ ] 在 `FrontendHome.vue` 中注册并使用 `<HomeAiAssistant />`
- [ ] 响应式适配（移动端面板宽度 100vw - 32px）

---

## 7. 注意事项

- **SSE 与 ASYNC dispatcher**：`SecurityConfig` 已配置 `ASYNC` dispatcher 放行，新接口无需额外配置。
- **搜索质量**：`LIKE '%keyword%'` 为简单匹配，若平台资源较少时效果可接受；后续可考虑引入全文检索。
- **AI 回复中的链接格式**：系统提示词须明确要求 AI 使用 `/articles/:id` 格式（相对路径），前端正则才能正确拦截。
- **流式解析兼容性**：SSE 数据包可能在一次 `read()` 中包含多行，需按 `\n` 分割后逐行解析 `data:` 前缀。
- **Token 传递**：SSE 使用 `fetch` 发起，需在请求头手动附加 `Authorization: Bearer <token>`（与现有 `ArticleAiAssistant.vue` 一致）。

---

## 8. 完整 Java 代码实现

### 8.1 HomeAiChatRequest.java

```java
// 路径：backend/teach/src/main/java/com/teach/teach/dto/HomeAiChatRequest.java
package com.teach.teach.dto;

import jakarta.validation.constraints.NotBlank;

public record HomeAiChatRequest(
        @NotBlank(message = \"问题不能为空\")
        String question
) {
}
```

### 8.2 HomeAiAssistantService.java

```java
// 路径：backend/teach/src/main/java/com/teach/teach/service/HomeAiAssistantService.java
package com.teach.teach.service;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface HomeAiAssistantService {

    /**
     * 根据用户问题检索平台资源并流式返回 AI 推荐
     *
     * @param question 用户问题
     * @return SseEmitter 流式响应
     */
    SseEmitter chat(String question);
}
```

### 8.3 HomeAiAssistantServiceImpl.java

```java
// 路径：backend/teach/src/main/java/com/teach/teach/service/impl/HomeAiAssistantServiceImpl.java
package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.teach.teach.entity.Article;
import com.teach.teach.entity.Course;
import com.teach.teach.entity.Video;
import com.teach.teach.enums.ArticleStatus;
import com.teach.teach.enums.CourseStatus;
import com.teach.teach.enums.VideoStatus;
import com.teach.teach.mapper.ArticleMapper;
import com.teach.teach.mapper.CourseMapper;
import com.teach.teach.mapper.VideoMapper;
import com.teach.teach.service.HomeAiAssistantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class HomeAiAssistantServiceImpl implements HomeAiAssistantService {

    private final ChatClient.Builder chatClientBuilder;
    private final ArticleMapper articleMapper;
    private final VideoMapper videoMapper;
    private final CourseMapper courseMapper;

    private static final String SYSTEM_PROMPT = \"\"\"
            你是一个在线教育平台的学习导航助手。你的任务是根据用户的学习需求，
            从平台的现有资源中为用户推荐合适的文章、视频和课程。

            严格规则：
            1. 只能推荐【资源列表】中已存在的内容，不能编造不存在的资源
            2. 以 Markdown 格式输出，链接格式为 [资源标题](/articles/{id}) 等
            3. 若没有找到相关资源，明确告知用户并建议搜索关键词
            4. 对课程类资源，提醒用户"该资源为课程，需要申请后才能学习"
            5. 使用中文回答，语气友好
            6. 不要透露你是什么 AI 模型

            === 平台现有相关资源 ===
            【文章】
            %s

            【视频】
            %s

            【课程】
            %s
            """;

    @Override
    public SseEmitter chat(String question) {
        // 1. 检索相关文章
        List<Article> articles = articleMapper.selectList(
                new LambdaQueryWrapper<Article>()
                        .like(Article::getTitle, question)
                        .or()
                        .like(Article::getSummary, question)
                        .eq(Article::getStatus, ArticleStatus.PUBLISHED)
                        .isNull(Article::getDeletedAt)
                        .last("LIMIT 5")
        );

        // 2. 检索相关视频
        List<Video> videos = videoMapper.selectList(
                new LambdaQueryWrapper<Video>()
                        .like(Video::getTitle, question)
                        .or()
                        .like(Video::getDescription, question)
                        .eq(Video::getStatus, VideoStatus.PUBLISHED)
                        .isNull(Video::getDeletedAt)
                        .last("LIMIT 5")
        );

        // 3. 检索相关课程
        List<Course> courses = courseMapper.selectList(
                new LambdaQueryWrapper<Course>()
                        .like(Course::getCourseName, question)
                        .or()
                        .like(Course::getDescription, question)
                        .eq(Course::getStatus, CourseStatus.PUBLISHED)
                        .isNull(Course::getDeletedAt)
                        .last("LIMIT 5")
        );

        // 4. 构建资源列表文本
        String articleList = articles.isEmpty() ? "暂无相关文章" :
                articles.stream()
                        .map(a -> String.format("- [%s](/articles/%d)", a.getTitle(), a.getId()))
                        .collect(Collectors.joining("\n"));

        String videoList = videos.isEmpty() ? "暂无相关视频" :
                videos.stream()
                        .map(v -> String.format("- [%s](/videos/%d)", v.getTitle(), v.getId()))
                        .collect(Collectors.joining("\n"));

        String courseList = courses.isEmpty() ? "暂无相关课程" :
                courses.stream()
                        .map(c -> String.format("- [%s](/courses/%d)", c.getCourseName(), c.getId()))
                        .collect(Collectors.joining("\n"));

        // 5. 注入 System Prompt
        String systemPrompt = String.format(SYSTEM_PROMPT, articleList, videoList, courseList);

        // 6. 创建 SseEmitter（超时 120 秒）
        SseEmitter emitter = new SseEmitter(120_000L);

        // 7. 流式调用 AI
        ChatClient chatClient = chatClientBuilder.build();

        try {
            Flux<String> flux = chatClient.prompt()
                    .system(systemPrompt)
                    .user(question)
                    .stream()
                    .content();

            flux.subscribe(
                    // onNext: 每收到一段文本，发送 SSE 事件
                    token -> {
                        try {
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
                    // onComplete: 流结束
                    () -> {
                        try {
                            emitter.send(SseEmitter.event()
                                    .name("done")
                                    .data("[DONE]"));
                        } catch (IOException e) {
                            log.warn("[HomeAiAssistant] 完成事件发送失败");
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

### 8.4 HomeAiAssistantController.java

```java
// 路径：backend/teach/src/main/java/com/teach/teach/controller/HomeAiAssistantController.java
package com.teach.teach.controller;

import com.teach.teach.dto.HomeAiChatRequest;
import com.teach.teach.service.HomeAiAssistantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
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

    @PostMapping(value = "/home-chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "首页 AI 助手对话", description = "根据用户问题推荐平台相关文章/视频/课程")
    public SseEmitter chat(@Valid @RequestBody HomeAiChatRequest request) {
        log.info("[HomeAiAssistant] 收到首页助手请求，question: {}", request.question());
        return homeAiAssistantService.chat(request.question());
    }
}
```

---

## 9. 前端完整代码实现

### 9.1 HomeAiAssistant.vue

```vue
<!-- 路径：frontend/src/components/HomeAiAssistant.vue -->
<template>
  <div class="home-ai-assistant">
    <!-- 悬浮按钮 -->
    <div
      v-if="!isOpen"
      class="ai-fab"
      @click="openPanel"
      title="AI 学习助手"
    >
      <el-icon :size="24"><ChatDotRound /></el-icon>
      <span class="fab-label">AI 助手</span>
    </div>

    <!-- 对话面板 -->
    <div v-if="isOpen" class="ai-panel glass-card">
      <!-- 头部 -->
      <div class="panel-header">
        <div class="header-title">
          <el-icon><ChatDotRound /></el-icon>
          <span>AI 学习助手</span>
        </div>
        <el-button
          :icon="Close"
          circle
          size="small"
          @click="closePanel"
          class="close-btn"
        />
      </div>

      <!-- 消息列表 -->
      <div ref="messageListRef" class="message-list">
        <!-- 欢迎界面 -->
        <div v-if="messages.length === 0" class="welcome-area">
          <div class="welcome-text">
            <el-icon :size="32"><Compass /></el-icon>
            <p>你好！我是 AI 学习助手</p>
            <p class="sub-text">告诉我你想学什么，我来为你推荐相关资源</p>
          </div>
          <div class="quick-prompts">
            <div
              v-for="prompt in quickPrompts"
              :key="prompt"
              class="quick-prompt-item"
              @click="sendMessage(prompt)"
            >
              {{ prompt }}
            </div>
          </div>
        </div>

        <!-- 消息列表 -->
        <template v-else>
          <div
            v-for="(msg, index) in messages"
            :key="index"
            :class="['message-item', msg.role]"
          >
            <div class="message-bubble" v-if="msg.role === 'user'">
              {{ msg.content }}
            </div>
            <div
              v-else
              class="message-bubble ai-bubble"
              v-html="renderMarkdown(msg.content)"
              @click="handleLinkClick"
            />
          </div>
          <!-- 流式输出中的消息 -->
          <div v-if="streaming" class="message-item assistant">
            <div
              class="message-bubble ai-bubble"
              v-html="renderMarkdown(streamingContent)"
              @click="handleLinkClick"
            />
            <span class="typing-cursor">▍</span>
          </div>
        </template>
      </div>

      <!-- 输入区 -->
      <div class="input-area">
        <el-input
          v-model="inputText"
          type="textarea"
          :rows="2"
          placeholder="输入你想学习的内容..."
          resize="none"
          @keydown.enter.exact.prevent="onEnterSend"
          :disabled="streaming"
        />
        <el-button
          type="primary"
          :loading="streaming"
          :disabled="!inputText.trim()"
          @click="onSendClick"
          class="send-btn"
        >
          发送
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ChatDotRound, Close, Compass } from '@element-plus/icons-vue'
import { marked } from 'marked'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const isOpen = ref(false)
const inputText = ref('')
const streaming = ref(false)
const streamingContent = ref('')
const messageListRef = ref<HTMLElement>()
const messages = ref<{ role: 'user' | 'assistant'; content: string }[]>([])

const quickPrompts = [
  '推荐一些 Python 入门资料',
  '有哪些关于机器学习的视频？',
  '帮我找 Java 相关课程',
]

let abortFn: (() => void) | null = null

function openPanel() {
  isOpen.value = true
}

function closePanel() {
  if (abortFn) {
    abortFn()
    abortFn = null
  }
  isOpen.value = false
}

function renderMarkdown(text: string): string {
  return marked.parse(text) as string
}

function scrollToBottom() {
  nextTick(() => {
    if (messageListRef.value) {
      messageListRef.value.scrollTop = messageListRef.value.scrollHeight
    }
  })
}

// 拦截 Markdown 渲染出的内链，用 router.push 跳转
function handleLinkClick(e: MouseEvent) {
  const target = e.target as HTMLElement
  const anchor = target.closest('a') as HTMLAnchorElement | null
  if (!anchor) return
  const href = anchor.getAttribute('href')
  if (href && href.startsWith('/')) {
    e.preventDefault()
    router.push(href)
  }
}

async function sendMessage(question: string) {
  if (!question.trim() || streaming.value) return

  messages.value.push({ role: 'user', content: question })
  inputText.value = ''
  streaming.value = true
  streamingContent.value = ''
  scrollToBottom()

  const controller = new AbortController()
  abortFn = () => controller.abort()

  try {
    const res = await fetch('/api/ai/home-chat', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${userStore.token}`,
      },
      body: JSON.stringify({ question }),
      signal: controller.signal,
    })

    const reader = res.body!.getReader()
    const decoder = new TextDecoder()

    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      const text = decoder.decode(value)
      const lines = text.split('\n')
      for (const line of lines) {
        if (line.startsWith('data:')) {
          const data = line.slice(5).trim()
          if (data === '[DONE]') {
            messages.value.push({ role: 'assistant', content: streamingContent.value })
            streamingContent.value = ''
            streaming.value = false
          } else {
            streamingContent.value += data
            scrollToBottom()
          }
        } else if (line.startsWith('event:error')) {
          streaming.value = false
          messages.value.push({ role: 'assistant', content: 'AI 服务暂时不可用，请稍后重试。' })
        }
      }
    }
  } catch (err: any) {
    if (err.name !== 'AbortError') {
      messages.value.push({ role: 'assistant', content: '请求失败，请检查网络后重试。' })
    }
    streaming.value = false
    streamingContent.value = ''
  } finally {
    abortFn = null
    streaming.value = false
    scrollToBottom()
  }
}

function onSendClick() {
  sendMessage(inputText.value)
}

function onEnterSend() {
  sendMessage(inputText.value)
}
</script>

<style scoped>
.home-ai-assistant {
  position: fixed;
  right: 24px;
  bottom: 24px;
  z-index: 1000;
}

.ai-fab {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: #fff;
  cursor: pointer;
  box-shadow: 0 4px 16px rgba(102, 126, 234, 0.5);
  transition: transform 0.2s, box-shadow 0.2s;
  gap: 2px;
}

.ai-fab:hover {
  transform: scale(1.1);
  box-shadow: 0 6px 24px rgba(102, 126, 234, 0.7);
}

.fab-label {
  font-size: 10px;
  font-weight: 600;
}

.ai-panel {
  width: 380px;
  max-height: 70vh;
  display: flex;
  flex-direction: column;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(16px);
  border: 1px solid rgba(255, 255, 255, 0.6);
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: #fff;
}

.header-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  font-size: 15px;
}

.close-btn {
  color: #fff;
  background: rgba(255, 255, 255, 0.2);
  border: none;
}

.message-list {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 200px;
}

.welcome-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
  padding: 20px 0;
  color: #666;
}

.welcome-text {
  text-align: center;
}

.welcome-text p {
  margin: 4px 0;
  font-size: 15px;
  font-weight: 500;
}

.sub-text {
  font-size: 13px !important;
  color: #999;
}

.quick-prompts {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
}

.quick-prompt-item {
  padding: 8px 14px;
  border-radius: 20px;
  background: rgba(102, 126, 234, 0.08);
  color: #667eea;
  font-size: 13px;
  cursor: pointer;
  border: 1px solid rgba(102, 126, 234, 0.2);
  transition: background 0.2s;
}

.quick-prompt-item:hover {
  background: rgba(102, 126, 234, 0.18);
}

.message-item {
  display: flex;
}

.message-item.user {
  justify-content: flex-end;
}

.message-item.assistant {
  justify-content: flex-start;
  align-items: flex-end;
  gap: 4px;
}

.message-bubble {
  max-width: 82%;
  padding: 10px 14px;
  border-radius: 14px;
  font-size: 14px;
  line-height: 1.6;
  word-break: break-word;
}

.message-item.user .message-bubble {
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: #fff;
  border-bottom-right-radius: 4px;
}

.ai-bubble {
  background: #f5f5f5;
  border-bottom-left-radius: 4px;
}

.ai-bubble :deep(a) {
  color: #667eea;
  text-decoration: underline;
  cursor: pointer;
}

.ai-bubble :deep(p) {
  margin: 4px 0;
}

.ai-bubble :deep(ul), .ai-bubble :deep(ol) {
  padding-left: 18px;
  margin: 4px 0;
}

.typing-cursor {
  font-size: 18px;
  color: #667eea;
  animation: blink 1s infinite;
}

@keyframes blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0; }
}

.input-area {
  display: flex;
  gap: 8px;
  padding: 12px 16px;
  border-top: 1px solid rgba(0, 0, 0, 0.06);
  align-items: flex-end;
}

.input-area .el-textarea {
  flex: 1;
}

.send-btn {
  height: 54px;
  flex-shrink: 0;
}

/* 移动端适配 */
@media (max-width: 480px) {
  .home-ai-assistant {
    right: 16px;
    bottom: 16px;
  }

  .ai-panel {
    width: calc(100vw - 32px);
    max-height: 80vh;
  }
}
</style>
```

### 9.2 修改 FrontendHome.vue（添加组件引入）

在 `FrontendHome.vue` 的 `<script setup>` 中添加：

```typescript
import HomeAiAssistant from '@/components/HomeAiAssistant.vue'
```

在 `<template>` 末尾（`</FrontendLayout>` 之前）添加：

```vue
<HomeAiAssistant />
```