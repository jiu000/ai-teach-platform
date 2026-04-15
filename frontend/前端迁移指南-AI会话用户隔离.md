# 前端迁移指南 - AI 会话用户隔离

> 本文档说明如何将前端 AI 会话从 `localStorage` 迁移到后端 API，实现真正的用户隔离

---

## 问题说明

**当前问题**：所有用户在同一台电脑上共享 AI 会话历史记录（因为使用 `localStorage` 存储）

**解决方案**：将会话数据存储到后端数据库，每个用户只能看到自己的会话

---

## 后端 API 已就绪

后端已经实现了完整的会话管理 API，支持：

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/ai/conversations` | GET | 获取当前用户的会话列表 |
| `/api/ai/conversations` | POST | 创建新会话 |
| `/api/ai/conversations/{id}/messages` | GET | 获取会话的消息列表 |
| `/api/ai/conversations/{id}` | DELETE | 删除会话 |
| `/api/ai/conversations/{id}/title` | PUT | 修改会话标题 |
| `/api/ai/home-chat` | POST | AI 对话（支持 conversationId 参数） |

---

## 前端修改步骤

### 步骤 1：创建 API 接口文件

创建 `frontend/src/api/aiConversation.ts`：

```typescript
import request from '@/utils/request'

export interface AiConversationVO {
  id: number
  title: string
  createdAt: string
  updatedAt: string
}

export interface AiMessageVO {
  id: number
  role: 'user' | 'assistant'
  content: string
  createdAt: string
}

// 获取会话列表
export const getConversations = () => {
  return request<AiConversationVO[]>({
    url: '/api/ai/conversations',
    method: 'get'
  })
}

// 创建新会话
export const createConversation = (title?: string) => {
  return request<number>({
    url: '/api/ai/conversations',
    method: 'post',
    data: { title }
  })
}

// 获取会话消息列表
export const getMessages = (conversationId: number) => {
  return request<AiMessageVO[]>({
    url: `/api/ai/conversations/${conversationId}/messages`,
    method: 'get'
  })
}

// 删除会话
export const deleteConversation = (conversationId: number) => {
  return request<string>({
    url: `/api/ai/conversations/${conversationId}`,
    method: 'delete'
  })
}

// 修改会话标题
export const updateConversationTitle = (conversationId: number, title: string) => {
  return request<string>({
    url: `/api/ai/conversations/${conversationId}/title`,
    method: 'put',
    data: { title }
  })
}
```

### 步骤 2：修改 AI 聊天组件

假设你的 AI 聊天组件是 `AiChat.vue`，需要做以下修改：

```vue
<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getConversations,
  createConversation,
  getMessages,
  deleteConversation,
  type AiConversationVO,
  type AiMessageVO
} from '@/api/aiConversation'

// 会话列表
const conversations = ref<AiConversationVO[]>([])
// 当前会话ID
const currentConversationId = ref<number | null>(null)
// 当前会话的消息列表
const messages = ref<AiMessageVO[]>([])
// 用户输入
const userInput = ref('')
// 加载状态
const loading = ref(false)

// 组件挂载时加载会话列表
onMounted(async () => {
  await loadConversations()
})

// 加载会话列表
const loadConversations = async () => {
  try {
    const data = await getConversations()
    conversations.value = data

    // 如果有会话，默认选中第一个
    if (conversations.value.length > 0) {
      await switchConversation(conversations.value[0].id)
    }
  } catch (error) {
    ElMessage.error('加载会话列表失败')
  }
}

// 创建新会话
const createNewConversation = async () => {
  try {
    const conversationId = await createConversation('新对话')
    currentConversationId.value = conversationId
    messages.value = []

    // 重新加载会话列表
    await loadConversations()

    ElMessage.success('新会话创建成功')
  } catch (error) {
    ElMessage.error('创建会话失败')
  }
}

// 切换会话
const switchConversation = async (conversationId: number) => {
  try {
    loading.value = true
    currentConversationId.value = conversationId

    // 加载该会话的历史消息
    const data = await getMessages(conversationId)
    messages.value = data
  } catch (error) {
    ElMessage.error('加载会话消息失败')
  } finally {
    loading.value = false
  }
}

// 删除会话
const handleDeleteConversation = async (conversationId: number) => {
  try {
    await deleteConversation(conversationId)

    // 如果删除的是当前会话，清空消息
    if (currentConversationId.value === conversationId) {
      currentConversationId.value = null
      messages.value = []
    }

    // 重新加载会话列表
    await loadConversations()

    ElMessage.success('会话删除成功')
  } catch (error) {
    ElMessage.error('删除会话失败')
  }
}

// 发送消息
const sendMessage = async () => {
  if (!userInput.value.trim()) {
    ElMessage.warning('请输入问题')
    return
  }

  const question = userInput.value.trim()
  userInput.value = ''
  loading.value = true

  try {
    // 添加用户消息到界面（乐观更新）
    messages.value.push({
      id: Date.now(),
      role: 'user',
      content: question,
      createdAt: new Date().toISOString()
    })

    // 准备 AI 回复的占位消息
    const aiMessageIndex = messages.value.length
    messages.value.push({
      id: Date.now() + 1,
      role: 'assistant',
      content: '',
      createdAt: new Date().toISOString()
    })

    // 发送请求（SSE 流式）
    const response = await fetch('/api/ai/home-chat', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${localStorage.getItem('token')}`
      },
      body: JSON.stringify({
        question,
        conversationId: currentConversationId.value // 传递当前会话ID
      })
    })

    const reader = response.body?.getReader()
    const decoder = new TextDecoder()

    if (reader) {
      while (true) {
        const { done, value } = await reader.read()
        if (done) break

        const chunk = decoder.decode(value)
        const lines = chunk.split('\n')

        for (const line of lines) {
          if (line.startsWith('data:')) {
            const data = line.substring(5).trim()

            if (data === '[DONE]') {
              // 流结束，重新加载会话列表（可能创建了新会话）
              if (!currentConversationId.value) {
                await loadConversations()
              }
              break
            }

            // 拼接 AI 回复
            messages.value[aiMessageIndex].content += data
          }
        }
      }
    }
  } catch (error) {
    ElMessage.error('发送消息失败')
    console.error(error)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="ai-chat-container">
    <!-- 左侧：会话列表 -->
    <div class="conversation-list">
      <el-button type="primary" @click="createNewConversation">
        新建对话
      </el-button>

      <div class="conversations">
        <div
          v-for="conv in conversations"
          :key="conv.id"
          :class="['conversation-item', { active: currentConversationId === conv.id }]"
          @click="switchConversation(conv.id)"
        >
          <span class="title">{{ conv.title }}</span>
          <el-button
            type="danger"
            size="small"
            @click.stop="handleDeleteConversation(conv.id)"
          >
            删除
          </el-button>
        </div>
      </div>
    </div>

    <!-- 右侧：聊天区域 -->
    <div class="chat-area">
      <div class="messages" v-loading="loading">
        <div
          v-for="msg in messages"
          :key="msg.id"
          :class="['message', msg.role]"
        >
          <div class="content" v-html="msg.content"></div>
        </div>
      </div>

      <div class="input-area">
        <el-input
          v-model="userInput"
          type="textarea"
          placeholder="输入你的问题..."
          @keydown.enter.prevent="sendMessage"
        />
        <el-button type="primary" @click="sendMessage" :loading="loading">
          发送
        </el-button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.ai-chat-container {
  display: flex;
  height: 100%;
}

.conversation-list {
  width: 250px;
  border-right: 1px solid #ddd;
  padding: 16px;
}

.conversations {
  margin-top: 16px;
}

.conversation-item {
  padding: 12px;
  cursor: pointer;
  border-radius: 4px;
  margin-bottom: 8px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.conversation-item:hover {
  background-color: #f5f5f5;
}

.conversation-item.active {
  background-color: #e6f7ff;
}

.chat-area {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.messages {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
}

.message {
  margin-bottom: 16px;
}

.message.user {
  text-align: right;
}

.message.assistant {
  text-align: left;
}

.input-area {
  padding: 16px;
  border-top: 1px solid #ddd;
  display: flex;
  gap: 8px;
}
</style>
```

### 步骤 3：清理 localStorage 逻辑

**删除所有与 localStorage 相关的代码**：

```typescript
// ❌ 删除这些代码
localStorage.setItem('ai_conversations', JSON.stringify(conversations))
localStorage.getItem('ai_conversations')
localStorage.removeItem('ai_conversations')
```

### 步骤 4：用户退出时清理

在用户退出登录时，清空前端会话状态：

```typescript
// 在 logout 函数中添加
const logout = () => {
  // 清空会话状态
  conversations.value = []
  currentConversationId.value = null
  messages.value = []

  // 清除 token
  localStorage.removeItem('token')

  // 跳转到登录页
  router.push('/login')
}
```

---

## 迁移检查清单

- [ ] 创建 `api/aiConversation.ts` 文件
- [ ] 修改 AI 聊天组件，使用后端 API
- [ ] 删除所有 `localStorage` 相关代码
- [ ] 在用户登录后加载会话列表
- [ ] 在用户退出时清空会话状态
- [ ] 测试多用户登录同一台电脑，确认会话隔离

---

## 测试步骤

1. **用户 A 登录**：创建几个会话，发送消息
2. **用户 A 退出登录**
3. **用户 B 登录**：应该看不到用户 A 的会话，只能看到自己的会话
4. **用户 B 创建会话**：发送消息
5. **用户 B 退出，用户 A 重新登录**：应该能看到之前的会话记录

---

## 优势

✅ **用户隔离**：每个用户只能看到自己的会话
✅ **跨设备同步**：用户在不同设备登录可以看到相同的会话历史
✅ **数据安全**：会话数据存储在服务器，不会泄露
✅ **自动持久化**：对话结束后自动保存到数据库

---

## 注意事项

1. **首次对话可以不传 conversationId**：后端会自动创建新会话
2. **SSE 流结束后重新加载会话列表**：确保新创建的会话显示在列表中
3. **错误处理**：网络错误时给用户友好提示
4. **加载状态**：显示 loading 状态，提升用户体验
