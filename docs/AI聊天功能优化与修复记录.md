# AI 聊天功能优化与修复记录

> 修改日期：2026-04-14
> 涉及模块：前端（Vue 3）、后端（Spring Boot）

---

## 一、需求概述

本次修改包含三项关联任务：

1. **UI 重构**：将 AI 聊天界面从独立页面迁移至首页侧边栏右侧内容区域，与文章、视频、课程保持一致的导航体验
2. **多轮对话记忆**：实现 AI 助手的多轮对话上下文记忆功能，支持历史消息回溯
3. **会话持久化修复**：修复历史会话无法查看、刷新浏览器后消失的严重缺陷

---

## 二、修改清单

### 2.1 前端文件修改

| 文件路径 | 修改类型 |
|----------|----------|
| `frontend/src/components/FrontendLayout.vue` | 修改 |
| `frontend/src/views/FrontendHome.vue` | 修改 |
| `frontend/src/views/AiChat.vue` | 修改 |
| `frontend/src/router/index.ts` | 修改 |

### 2.2 后端文件修改

| 文件路径 | 修改类型 |
|----------|----------|
| `backend/teach/src/main/java/com/teach/teach/entity/AiConversation.java` | 修改 |
| `backend/teach/src/main/java/com/teach/teach/service/impl/HomeAiAssistantServiceImpl.java` | 修改 |
| `backend/teach/src/main/resources/application.yml` | 修改 |

---

## 三、详细修改说明

### 3.1 AI 聊天界面迁移至首页内嵌

#### 3.1.1 `FrontendLayout.vue` — 侧边栏布局组件

**改动要点**：将 AI 聊天从路由跳转改为首页内嵌 Tab 切换。

- `activeTab` 类型扩展，新增 `'ai-chat'` 选项：

```typescript
// 修改前
const activeTab = ref<'articles' | 'videos' | 'courses'>(savedTab as any || 'courses')

// 修改后
const activeTab = ref<'articles' | 'videos' | 'courses' | 'ai-chat'>(savedTab as any || 'courses')
```

- `goToAiChat` 方法从路由跳转改为 Tab 切换：

```typescript
// 修改前
const goToAiChat = () => {
  router.push('/ai-chat')
}

// 修改后
const goToAiChat = () => {
  if (router.currentRoute.value.path !== '/home') {
    router.push('/home')
  }
  activeTab.value = 'ai-chat'
}
```

- AI 导航按钮添加 `active` 激活样式类
- 学科筛选栏在 AI 聊天 Tab 下自动隐藏：

```html
<div v-if="activeTab !== 'ai-chat'" class="subject-filter">...</div>
```

- 主内容区在 AI 聊天模式下去除内边距：

```css
.frontend-main.no-padding {
  padding: 0;
  max-width: none;
}
```

#### 3.1.2 `FrontendHome.vue` — 首页内容组件

**改动要点**：嵌入 AiChat 组件，使用 `v-show` 保持组件状态。

- 导入 AiChat 组件：

```typescript
import AiChat from '@/views/AiChat.vue'
```

- 新增 AI 聊天区域（使用 `v-show` 而非 `v-if`，避免 Tab 切换时组件被销毁，丢失聊天状态）：

```html
<!-- AI Chat Section (v-show 保持组件状态，不随 tab 切换销毁) -->
<section v-show="activeTab === 'ai-chat'" class="ai-chat-section">
  <AiChat />
</section>
```

- 新增对应样式：

```css
.ai-chat-section {
  height: calc(100vh - 57px);
  overflow: hidden;
}
```

- 课程区域从 `v-else-if` 改为 `v-if`（因 `v-show` 打断了条件链）。

#### 3.1.3 `AiChat.vue` — AI 聊天组件

**改动要点**：适配内嵌模式。

- 容器高度从 `100vh`（独立全屏）改为 `100%`（适配父容器）：

```css
/* 修改前 */
.ai-chat-page {
  height: 100vh;
}

/* 修改后 */
.ai-chat-page {
  height: 100%;
}
```

- 移除"返回首页"按钮（已内嵌于首页，无需返回）
- 移除未使用的 `HomeFilled` 图标导入

#### 3.1.4 `router/index.ts` — 路由配置

**改动要点**：将 `/ai-chat` 路由从独立页面改为重定向至首页并激活对应 Tab。

```typescript
// 修改前
{
  path: '/ai-chat',
  name: 'AiChat',
  component: () => import('@/views/AiChat.vue'),
  meta: { title: 'AI 学习助手', requiresAuth: true }
}

// 修改后
{
  path: '/ai-chat',
  name: 'AiChat',
  redirect: () => {
    sessionStorage.setItem('activeTab', 'ai-chat')
    return '/home'
  },
  meta: { title: 'AI 学习助手', requiresAuth: true }
}
```

> 通过 `sessionStorage` 传递 Tab 状态，确保从其他页面跳转过来时能正确激活 AI 聊天 Tab。

---

### 3.2 多轮对话上下文记忆

#### 3.2.1 `HomeAiAssistantServiceImpl.java` — AI 聊天服务实现

**改动要点**：加载会话历史消息，注入 AI 提示词中实现多轮对话记忆。

- 新增依赖注入：

```java
private final AiMessageMapper aiMessageMapper;
```

- 新增常量：

```java
/** 多轮对话最多携带的历史消息条数（用户+助手各算一条） */
private static final int MAX_HISTORY_MESSAGES = 20;
```

- 在 `chat()` 方法中，加载历史消息并构建完整消息列表：

```java
// 加载会话历史消息，实现多轮对话记忆
List<AiMessage> historyMessages = aiMessageMapper.selectList(
    new LambdaQueryWrapper<AiMessage>()
        .eq(AiMessage::getConversationId, finalConversationId)
        .orderByDesc(AiMessage::getCreatedAt)
        .last("LIMIT " + MAX_HISTORY_MESSAGES)
);
// 倒序查询后反转为时间正序
Collections.reverse(historyMessages);

// 构建完整的消息列表：系统提示 + 历史对话 + 当前问题
List<Message> allMessages = new ArrayList<>();
allMessages.add(new SystemMessage(systemPrompt));
for (AiMessage msg : historyMessages) {
    if ("user".equals(msg.getRole())) {
        allMessages.add(new UserMessage(msg.getContent()));
    } else if ("assistant".equals(msg.getRole())) {
        allMessages.add(new AssistantMessage(msg.getContent()));
    }
}
allMessages.add(new UserMessage(question));
```

- 调用 AI 时传入完整消息列表：

```java
// 修改前：仅传递当前问题
Flux<String> flux = chatClient.prompt()
    .system(systemPrompt)
    .user(question)
    .stream()
    .content();

// 修改后：传递完整上下文
Flux<String> flux = chatClient.prompt(new Prompt(allMessages))
    .stream()
    .content();
```

---

### 3.3 Jackson 日期序列化修复

#### 3.3.1 `application.yml` — 公共配置

**改动要点**：解决 `LocalDateTime` 被序列化为数组而非 ISO 字符串的问题。

```yaml
spring:
  jackson:
    serialization:
      write-dates-as-timestamps: false  # LocalDateTime 序列化为 ISO 字符串而非数组
```

**问题表现**：

```json
// 修改前（数组格式，前端无法正确解析为日期）
{ "createdAt": [2026, 4, 14, 10, 30, 0] }

// 修改后（ISO 字符串，前端 new Date() 可直接解析）
{ "createdAt": "2026-04-14T10:30:00" }
```

---

### 3.4 会话持久化缺陷修复（核心修复）

#### 3.4.1 `AiConversation.java` — 会话实体类

**改动要点**：修复 `@TableLogic` 注解配置缺失，导致所有会话查询返回空结果。

```java
// 修改前（缺少 value/delval 配置）
@TableLogic
private LocalDateTime deletedAt;

// 修改后（与项目中其他 18 个实体保持一致）
@TableField(updateStrategy = FieldStrategy.ALWAYS)
@TableLogic(value = "null", delval = "NOW()")
private LocalDateTime deletedAt;
```

#### 根因分析

MyBatis-Plus 的 `@TableLogic` 注解在未指定 `value` 和 `delval` 时，使用全局默认值：

- `logicNotDeleteValue = "0"`（未删除标记）
- `logicDeleteValue = "1"`（已删除标记）

对于 `LocalDateTime` 类型字段，这会导致生成错误的 SQL：

```sql
-- 错误 SQL（修复前）
SELECT * FROM ai_conversation
WHERE user_id = 1 AND deleted_at = '0'    -- ❌ 永远不匹配 NULL

-- 正确 SQL（修复后）
SELECT * FROM ai_conversation
WHERE user_id = 1 AND deleted_at IS NULL  -- ✅ 正确匹配未删除记录
```

同样，软删除操作的 SQL 也被修正：

```sql
-- 错误 SQL（修复前）
UPDATE ai_conversation SET deleted_at = '1' WHERE id = ?    -- ❌ 无意义的值

-- 正确 SQL（修复后）
UPDATE ai_conversation SET deleted_at = NOW() WHERE id = ?  -- ✅ 记录删除时间戳
```

#### 影响范围

| 受影响的操作 | 修复前行为 | 修复后行为 |
|-------------|-----------|-----------|
| 获取会话列表 | 始终返回空列表 | 正确返回用户的所有未删除会话 |
| 通过 ID 查询会话 | 返回 null | 正确返回未删除的会话 |
| 软删除会话 | `deleted_at` 被设为无效值 `'1'` | `deleted_at` 被设为当前时间戳 |
| 刷新浏览器后加载 | 所有会话"消失" | 正常加载历史会话 |

#### 为何其他实体未受影响

项目中其他 18 个实体（Article、Video、Course、User 等）的 `@TableLogic` 均已正确配置 `value = "null"` 和 `delval = "NOW()"`。`AiConversation` 是唯一遗漏配置的实体，属于新增实体时的配置疏忽。

---

## 四、修改前后对比总结

| 功能点 | 修改前 | 修改后 |
|--------|--------|--------|
| AI 聊天入口 | 跳转独立页面 `/ai-chat` | 首页内嵌 Tab，与文章/视频/课程同级 |
| Tab 切换保持状态 | N/A | 使用 `v-show` 保持组件状态不销毁 |
| 学科筛选栏 | AI 聊天时仍显示 | AI 聊天 Tab 下自动隐藏 |
| 多轮对话记忆 | 每次对话独立，无上下文 | 携带最近 20 条历史消息作为上下文 |
| 日期序列化 | `[2026,4,14,...]` 数组格式 | `"2026-04-14T10:30:00"` ISO 字符串 |
| 历史会话查看 | 查询始终返回空（SQL 错误） | 正确查询并展示历史会话 |
| 会话持久化 | 刷新浏览器后消失 | 正常持久化，刷新后可恢复 |
| 会话软删除 | `deleted_at = '1'`（无效） | `deleted_at = NOW()`（正确时间戳） |

---

## 五、验证方法

1. **重启后端服务**（必须，实体注解修改需要重新加载）
2. 登录前端，点击侧边栏 AI 聊天按钮，确认在首页右侧内容区打开
3. 发送一条消息，确认 AI 正常回复
4. 刷新浏览器（F5），确认左侧历史面板中仍显示刚才的会话
5. 点击历史会话，确认能加载完整的对话消息
6. 在同一会话中继续提问，确认 AI 记忆之前的对话内容
7. 切换到文章/视频/课程 Tab 后再切回 AI 聊天，确认聊天状态未丢失
8. 删除一个会话，确认列表正确更新
