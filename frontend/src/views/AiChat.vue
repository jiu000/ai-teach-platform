<template>
  <div class="ai-chat-page">
    <!-- Left: History Panel -->
    <aside class="history-panel" :class="{ collapsed: historyCollapsed }">
      <div class="history-header">
        <span v-if="!historyCollapsed" class="history-title">历史会话</span>
        <el-tooltip content="新建对话" placement="right">
          <button class="new-chat-btn" @click="createNewChat">
            <el-icon :size="18"><Plus /></el-icon>
            <span v-if="!historyCollapsed">新建对话</span>
          </button>
        </el-tooltip>
      </div>

      <div v-if="!historyCollapsed" class="history-list">
        <div v-if="conversations.length === 0" class="history-empty">
          <p>暂无历史会话</p>
        </div>
        <template v-else>
          <!-- 按日期分组 -->
          <div v-for="group in groupedConversations" :key="group.label" class="history-group">
            <div class="group-label">{{ group.label }}</div>
            <div
              v-for="conv in group.items"
              :key="conv.id"
              class="history-item"
              :class="{ active: currentConversationId === conv.id }"
              @click="switchConversation(conv.id)"
            >
              <el-icon :size="14"><ChatDotRound /></el-icon>
              <span class="conv-title">{{ conv.title }}</span>
              <button class="conv-delete" @click.stop="deleteConversation(conv.id)">
                <el-icon :size="12"><Delete /></el-icon>
              </button>
            </div>
          </div>
        </template>
      </div>

      <div class="history-footer">
        <button class="toggle-history-btn" @click="historyCollapsed = !historyCollapsed">
          <el-icon :size="14">
            <DArrowLeft v-if="!historyCollapsed" />
            <DArrowRight v-else />
          </el-icon>
        </button>
      </div>
    </aside>

    <!-- Right: Chat Area -->
    <div class="chat-area">
      <!-- Chat Header -->
      <div class="chat-header">
        <div class="chat-header-left">
          <el-icon :size="20" color="#A78BFA"><ChatDotRound /></el-icon>
          <span class="chat-title">{{ currentConversation?.title || 'AI 学习助手' }}</span>
        </div>
        <div class="chat-header-right">
          <el-tooltip content="清空当前对话" placement="bottom">
            <button class="header-btn" @click="clearCurrentChat" :disabled="!currentConversation || currentMessages.length === 0">
              <el-icon :size="16"><Delete /></el-icon>
            </button>
          </el-tooltip>
        </div>
      </div>

      <!-- Chat Messages -->
      <div class="chat-messages" ref="messagesRef">
        <!-- Welcome Screen (no messages) -->
        <div v-if="currentMessages.length === 0" class="welcome-screen">
          <div class="welcome-icon-wrapper">
            <el-icon :size="48"><Compass /></el-icon>
          </div>
          <h2 class="welcome-heading">你好，我是 AI 学习助手</h2>
          <p class="welcome-sub">告诉我你想学什么，我来为你推荐文章、视频和课程</p>
          <div class="quick-actions">
            <button
              v-for="q in quickQuestions"
              :key="q"
              class="quick-btn"
              @click="sendMessage(q)"
              :disabled="streaming"
            >
              <el-icon :size="14"><Promotion /></el-icon>
              <span>{{ q }}</span>
            </button>
          </div>
        </div>

        <!-- Messages -->
        <div v-else class="messages-list">
          <div
            v-for="(msg, index) in currentMessages"
            :key="index"
            class="message-row"
            :class="msg.role"
          >
            <div class="message-avatar">
              <el-icon v-if="msg.role === 'assistant'" :size="18"><ChatDotRound /></el-icon>
              <el-icon v-else :size="18"><User /></el-icon>
            </div>
            <div class="message-body">
              <div class="message-role">{{ msg.role === 'assistant' ? 'AI 助手' : '我' }}</div>
              <div
                v-if="msg.role === 'assistant'"
                class="message-content markdown-body"
                v-html="renderMarkdown(msg.content)"
                @click="handleLinkClick"
              />
              <div v-else class="message-content user-content">{{ msg.content }}</div>
            </div>
          </div>

          <!-- Streaming indicator -->
          <div v-if="streaming && !currentAssistantMessage" class="message-row assistant">
            <div class="message-avatar">
              <el-icon :size="18"><ChatDotRound /></el-icon>
            </div>
            <div class="message-body">
              <div class="message-role">AI 助手</div>
              <div class="message-content typing-dots">
                <span></span><span></span><span></span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Input Area -->
      <div class="chat-input-area">
        <div class="input-wrapper">
          <el-input
            v-model="inputText"
            type="textarea"
            :autosize="{ minRows: 1, maxRows: 4 }"
            placeholder="输入你想学习的内容... (Enter 发送，Shift+Enter 换行)"
            :disabled="streaming"
            @keydown="handleKeydown"
            resize="none"
          />
          <button
            class="send-btn"
            :class="{ active: inputText.trim() && !streaming }"
            :disabled="!inputText.trim() || streaming"
            @click="sendMessage()"
          >
            <el-icon v-if="!streaming" :size="18"><Promotion /></el-icon>
            <el-icon v-else :size="18" class="loading-icon"><Loading /></el-icon>
          </button>
        </div>
        <div class="input-hint">AI 推荐基于平台现有资源，结果仅供参考</div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, nextTick, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import {
  Plus, ChatDotRound, Delete, DArrowLeft, DArrowRight,
  Compass, User, Promotion, Loading
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { renderMarkdown as baseRenderMarkdown } from '@/utils/markdown'
import { useUserStore } from '@/stores/user'
import {
  getConversations,
  createConversation,
  getMessages,
  deleteConversation as deleteConversationApi,
  type AiConversationVO
} from '@/api/aiConversation'

const router = useRouter()
const userStore = useUserStore()

// ===================== Types =====================
interface ChatMessage {
  role: 'user' | 'assistant'
  content: string
}

// ===================== State =====================
const historyCollapsed = ref(false)
const inputText = ref('')
const streaming = ref(false)
const currentAssistantMessage = ref('')
const messagesRef = ref<HTMLElement>()
const conversations = ref<AiConversationVO[]>([])
const currentConversationId = ref<number | null>(null)
const currentMessages = ref<ChatMessage[]>([])

const quickQuestions = [
  '推荐一些 Python 入门资料',
  '有哪些关于机器学习的视频？',
  '帮我找 Java 相关课程',
  '有什么前端开发的学习资源？',
]

// ===================== Computed =====================
const currentConversation = computed(() => {
  return conversations.value.find(c => c.id === currentConversationId.value) || null
})

/** 按日期分组会话 */
const groupedConversations = computed(() => {
  const now = new Date()
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime()
  const yesterday = today - 86400000
  const weekAgo = today - 7 * 86400000

  const groups: { label: string; items: AiConversationVO[] }[] = []
  const todayItems: AiConversationVO[] = []
  const yesterdayItems: AiConversationVO[] = []
  const weekItems: AiConversationVO[] = []
  const olderItems: AiConversationVO[] = []

  // 按更新时间倒序排列
  const sorted = [...conversations.value].sort(
    (a, b) => new Date(b.updatedAt).getTime() - new Date(a.updatedAt).getTime()
  )

  for (const conv of sorted) {
    const t = new Date(conv.updatedAt).getTime()
    if (t >= today) todayItems.push(conv)
    else if (t >= yesterday) yesterdayItems.push(conv)
    else if (t >= weekAgo) weekItems.push(conv)
    else olderItems.push(conv)
  }

  if (todayItems.length) groups.push({ label: '今天', items: todayItems })
  if (yesterdayItems.length) groups.push({ label: '昨天', items: yesterdayItems })
  if (weekItems.length) groups.push({ label: '近7天', items: weekItems })
  if (olderItems.length) groups.push({ label: '更早', items: olderItems })

  return groups
})

// ===================== API Operations =====================
const loadConversationList = async () => {
  try {
    const res = await getConversations()
    conversations.value = res.data || []
  } catch {
    conversations.value = []
  }
}

const loadMessages = async (conversationId: number) => {
  try {
    const res = await getMessages(conversationId)
    const messages = res.data || []
    currentMessages.value = messages.map(m => ({
      role: m.role,
      content: m.content
    }))
  } catch {
    currentMessages.value = []
    ElMessage.error('加载消息失败')
  }
}

// ===================== Conversation Management =====================
const createNewChat = () => {
  // 仅重置状态，不调用后端；首次发送消息时自动创建会话
  currentConversationId.value = null
  currentMessages.value = []
}

const switchConversation = async (id: number) => {
  if (streaming.value) return
  currentConversationId.value = id
  await loadMessages(id)
}

const deleteConversation = async (id: number) => {
  try {
    await ElMessageBox.confirm('确定删除该会话？', '提示', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await deleteConversationApi(id)
    if (currentConversationId.value === id) {
      currentConversationId.value = null
      currentMessages.value = []
    }
    await loadConversationList()
    // 自动选中最近的会话
    if (!currentConversationId.value && conversations.value.length > 0) {
      const sorted = [...conversations.value].sort(
        (a, b) => new Date(b.updatedAt).getTime() - new Date(a.updatedAt).getTime()
      )
      await switchConversation(sorted[0].id)
    }
  } catch {
    // 取消或失败
  }
}

const clearCurrentChat = async () => {
  if (!currentConversation.value) return
  try {
    await ElMessageBox.confirm('确定删除当前对话？删除后不可恢复', '提示', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await deleteConversationApi(currentConversation.value.id)
    currentConversationId.value = null
    currentMessages.value = []
    await loadConversationList()
  } catch {
    // 取消或失败
  }
}

// ===================== Markdown =====================
const fixMarkdownSyntax = (text: string): string => {
  return text
    .replace(/^(#{1,6})([^\s#])/gm, '$1 $2')
    .replace(/^(-|\*|\+)([^\s])/gm, '$1 $2')
    .replace(/^(\d+\.)([^\s])/gm, '$1 $2')
    .replace(/([^\n])(\n---)/g, '$1\n$2')
}

const renderMarkdown = (text: string) => {
  if (!text) return ''
  try {
    return baseRenderMarkdown(fixMarkdownSyntax(text))
  } catch {
    return text.replace(/\n/g, '<br>')
  }
}

const handleLinkClick = (e: MouseEvent) => {
  const target = e.target as HTMLElement
  const anchor = target.closest('a') as HTMLAnchorElement | null
  if (!anchor) return
  const href = anchor.getAttribute('href')
  if (href && href.startsWith('/')) {
    e.preventDefault()
    router.push(href)
  }
}

// ===================== Scroll =====================
const scrollToBottom = () => {
  nextTick(() => {
    if (messagesRef.value) {
      messagesRef.value.scrollTop = messagesRef.value.scrollHeight
    }
  })
}

// ===================== Input =====================
const handleKeydown = (e: KeyboardEvent) => {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    sendMessage()
  }
}

// ===================== Send Message =====================
const sendMessage = async (text?: string) => {
  const question = (text || inputText.value).trim()
  if (!question || streaming.value) return

  // 如果没有当前会话，通过 API 创建
  if (!currentConversationId.value) {
    try {
      const title = question.length > 20 ? question.slice(0, 20) + '...' : question
      const res = await createConversation(title)
      currentConversationId.value = res.data
      await loadConversationList()
    } catch {
      ElMessage.error('创建会话失败')
      return
    }
  }

  const conversationId = currentConversationId.value
  if (!conversationId) return

  inputText.value = ''

  // 添加用户消息（前端乐观展示）
  currentMessages.value.push({ role: 'user', content: question })
  scrollToBottom()

  // 添加空的 AI 消息占位
  const assistantIndex = currentMessages.value.length
  currentMessages.value.push({ role: 'assistant', content: '' })
  currentAssistantMessage.value = ''
  streaming.value = true

  const token = userStore.token

  try {
    const response = await fetch('/api/ai/home-chat', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { 'Authorization': `Bearer ${token}` } : {})
      },
      body: JSON.stringify({ question, conversationId })
    })

    if (!response.ok) {
      let errMsg = 'AI 服务请求失败'
      try {
        const errData = await response.json()
        errMsg = errData.message || errMsg
      } catch { /* ignore */ }
      throw new Error(errMsg)
    }

    const reader = response.body?.getReader()
    if (!reader) throw new Error('无法获取响应流')

    const decoder = new TextDecoder()
    let buffer = ''

    while (true) {
      const { done, value } = await reader.read()
      if (done) break

      buffer += decoder.decode(value, { stream: true })
      const eventBlocks = buffer.split('\n\n')
      buffer = eventBlocks.pop() || ''

      for (const block of eventBlocks) {
        if (!block.trim()) continue

        const lines = block.split('\n')
        let eventName = 'message'
        const dataLines: string[] = []

        for (const line of lines) {
          if (line.startsWith('event:')) {
            eventName = line.slice(6).trim()
          } else if (line.startsWith('data:')) {
            let data = line.slice(5)
            if (data.startsWith(' ')) data = data.slice(1)
            dataLines.push(data)
          }
        }

        if (dataLines.length === 0) continue
        const eventData = dataLines.join('\n')

        if (eventName === 'done' || eventData === '[DONE]') {
          streaming.value = false
          scrollToBottom()
          continue
        }
        if (eventName === 'error') {
          ElMessage.error(eventData || 'AI 服务暂时不可用')
          currentMessages.value[assistantIndex].content = 'AI 服务暂时不可用，请稍后重试。'
          streaming.value = false
          continue
        }

        currentAssistantMessage.value += eventData
        currentMessages.value[assistantIndex].content = currentAssistantMessage.value
        scrollToBottom()
      }
    }

    // Handle remaining buffer
    if (buffer.trim()) {
      const lines = buffer.split('\n')
      const dataLines: string[] = []
      for (const line of lines) {
        if (line.startsWith('data:')) {
          let data = line.slice(5)
          if (data.startsWith(' ')) data = data.slice(1)
          dataLines.push(data)
        }
      }
      if (dataLines.length > 0) {
        const eventData = dataLines.join('\n')
        if (eventData && eventData !== '[DONE]') {
          currentAssistantMessage.value += eventData
          currentMessages.value[assistantIndex].content = currentAssistantMessage.value
        }
      }
    }

    if (!currentMessages.value[assistantIndex].content) {
      currentMessages.value[assistantIndex].content = '暂时没有找到相关资源，请尝试其他关键词。'
    }
  } catch (error: any) {
    const errMsg = error.message || 'AI 服务异常，请稍后重试'
    ElMessage.error(errMsg)
    if (currentMessages.value[assistantIndex]) {
      currentMessages.value[assistantIndex].content = errMsg
    }
  } finally {
    streaming.value = false
    currentAssistantMessage.value = ''
    // 刷新会话列表以更新标题和时间
    await loadConversationList()
    scrollToBottom()
  }
}

// ===================== Lifecycle =====================
onMounted(async () => {
  await loadConversationList()
  // 默认选中最近一条会话
  if (conversations.value.length > 0) {
    const sorted = [...conversations.value].sort(
      (a, b) => new Date(b.updatedAt).getTime() - new Date(a.updatedAt).getTime()
    )
    await switchConversation(sorted[0].id)
  }
})

watch(currentMessages, () => {
  scrollToBottom()
})
</script>

<style scoped>
.ai-chat-page {
  display: flex;
  height: 100%;
  background: transparent;
  position: relative;
  z-index: 1;
}

/* ======================== History Panel ======================== */
.history-panel {
  width: 260px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: rgba(30, 30, 50, 0.6);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  border-right: 1px solid rgba(255, 255, 255, 0.06);
  transition: width 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  overflow: hidden;
}

.history-panel.collapsed {
  width: 56px;
}

.history-header {
  padding: 16px 12px 12px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  flex-shrink: 0;
}

.history-title {
  font-size: 13px;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.5);
  letter-spacing: 1px;
  padding: 0 4px;
}

.new-chat-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  width: 100%;
  padding: 10px 12px;
  background: rgba(167, 139, 250, 0.15);
  border: 1px dashed rgba(167, 139, 250, 0.35);
  border-radius: 8px;
  color: #A78BFA;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  white-space: nowrap;
}

.new-chat-btn:hover {
  background: rgba(167, 139, 250, 0.25);
  border-color: rgba(167, 139, 250, 0.5);
}

.history-panel.collapsed .new-chat-btn {
  padding: 10px;
  gap: 0;
}

.history-panel.collapsed .new-chat-btn span {
  display: none;
}

/* History List */
.history-list {
  flex: 1;
  overflow-y: auto;
  padding: 0 8px;
}

.history-list::-webkit-scrollbar {
  width: 3px;
}
.history-list::-webkit-scrollbar-thumb {
  background: rgba(167, 139, 250, 0.2);
  border-radius: 3px;
}

.history-empty {
  padding: 24px 8px;
  text-align: center;
  color: rgba(255, 255, 255, 0.3);
  font-size: 13px;
}

.history-group {
  margin-bottom: 8px;
}

.group-label {
  font-size: 11px;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.3);
  padding: 8px 8px 4px;
  letter-spacing: 0.5px;
}

.history-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 9px 10px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.15s;
  color: rgba(255, 255, 255, 0.6);
  font-size: 13px;
  position: relative;
}

.history-item:hover {
  background: rgba(255, 255, 255, 0.06);
  color: rgba(255, 255, 255, 0.9);
}

.history-item.active {
  background: rgba(167, 139, 250, 0.15);
  color: #A78BFA;
}

.conv-title {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.conv-delete {
  opacity: 0;
  background: none;
  border: none;
  color: rgba(255, 255, 255, 0.4);
  cursor: pointer;
  padding: 2px;
  border-radius: 4px;
  transition: all 0.15s;
  display: flex;
  align-items: center;
}

.history-item:hover .conv-delete {
  opacity: 1;
}

.conv-delete:hover {
  color: #EF4444;
  background: rgba(239, 68, 68, 0.1);
}

.history-footer {
  padding: 8px;
  flex-shrink: 0;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
  display: flex;
  justify-content: center;
}

.toggle-history-btn {
  background: none;
  border: none;
  color: rgba(255, 255, 255, 0.35);
  cursor: pointer;
  padding: 6px 10px;
  border-radius: 6px;
  transition: all 0.2s;
  display: flex;
  align-items: center;
}

.toggle-history-btn:hover {
  background: rgba(255, 255, 255, 0.06);
  color: rgba(255, 255, 255, 0.7);
}

/* ======================== Chat Area ======================== */
.chat-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

/* Chat Header */
.chat-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 24px;
  background: rgba(30, 30, 50, 0.5);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
  flex-shrink: 0;
}

.chat-header-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.chat-title {
  font-size: 16px;
  font-weight: 600;
  color: #F5F3FF;
}

.chat-header-right {
  display: flex;
  gap: 6px;
}

.header-btn {
  background: none;
  border: none;
  color: rgba(255, 255, 255, 0.45);
  cursor: pointer;
  padding: 8px;
  border-radius: 8px;
  transition: all 0.2s;
  display: flex;
  align-items: center;
}

.header-btn:hover:not(:disabled) {
  background: rgba(255, 255, 255, 0.06);
  color: rgba(255, 255, 255, 0.8);
}

.header-btn:disabled {
  cursor: not-allowed;
  opacity: 0.4;
}

/* Chat Messages */
.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 0;
}

.chat-messages::-webkit-scrollbar {
  width: 5px;
}
.chat-messages::-webkit-scrollbar-thumb {
  background: rgba(167, 139, 250, 0.2);
  border-radius: 5px;
}

/* Welcome Screen */
.welcome-screen {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  padding: 40px 24px;
  text-align: center;
}

.welcome-icon-wrapper {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  background: rgba(167, 139, 250, 0.12);
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 20px;
  color: #A78BFA;
}

.welcome-heading {
  font-size: 24px;
  font-weight: 700;
  color: #F5F3FF;
  margin: 0 0 8px;
}

.welcome-sub {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.5);
  margin: 0 0 32px;
}

.quick-actions {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
  max-width: 480px;
  width: 100%;
}

.quick-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 14px 16px;
  background: rgba(30, 30, 50, 0.5);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 12px;
  color: rgba(255, 255, 255, 0.7);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
  text-align: left;
}

.quick-btn:hover:not(:disabled) {
  border-color: rgba(167, 139, 250, 0.4);
  background: rgba(167, 139, 250, 0.08);
  color: #A78BFA;
}

.quick-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* Messages List */
.messages-list {
  padding: 24px 0;
}

.message-row {
  display: flex;
  gap: 14px;
  padding: 16px 24px;
  animation: msgFadeIn 0.25s ease-out;
}

.message-row.user {
  flex-direction: row-reverse;
}

.message-row.assistant {
  background: rgba(167, 139, 250, 0.03);
}

@keyframes msgFadeIn {
  from { opacity: 0; transform: translateY(6px); }
  to { opacity: 1; transform: translateY(0); }
}

.message-avatar {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.message-row.assistant .message-avatar {
  background: linear-gradient(135deg, #6366F1, #8B5CF6);
  color: #fff;
}

.message-row.user .message-avatar {
  background: linear-gradient(135deg, #3B82F6, #2563EB);
  border: none;
  color: #fff;
}

.message-body {
  flex: 1;
  min-width: 0;
}

.message-row.user .message-body {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
}

.message-role {
  font-size: 12px;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.5);
  margin-bottom: 6px;
}

.message-content {
  font-size: 14px;
  line-height: 1.7;
  color: #F5F3FF;
  word-break: break-word;
}

.message-content.user-content {
  white-space: pre-wrap;
  background: rgba(59, 130, 246, 0.15);
  border: 1px solid rgba(59, 130, 246, 0.25);
  border-radius: 16px 4px 16px 16px;
  padding: 10px 16px;
  max-width: 75%;
  text-align: left;
}

/* Typing dots */
.typing-dots {
  display: flex;
  gap: 4px;
  padding: 4px 0;
}

.typing-dots span {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: rgba(167, 139, 250, 0.5);
  animation: dotBounce 1.4s infinite ease-in-out both;
}

.typing-dots span:nth-child(1) { animation-delay: -0.32s; }
.typing-dots span:nth-child(2) { animation-delay: -0.16s; }
.typing-dots span:nth-child(3) { animation-delay: 0s; }

@keyframes dotBounce {
  0%, 80%, 100% { transform: scale(0.4); opacity: 0.4; }
  40% { transform: scale(1); opacity: 1; }
}

/* Markdown Styles */
.markdown-body :deep(a) {
  color: #818CF8;
  text-decoration: none;
  border-bottom: 1px solid rgba(129, 140, 248, 0.3);
  transition: all 0.15s;
}
.markdown-body :deep(a:hover) {
  color: #A78BFA;
  border-bottom-color: #A78BFA;
}
.markdown-body :deep(p) { margin: 6px 0; }
.markdown-body :deep(p:first-child) { margin-top: 0; }
.markdown-body :deep(p:last-child) { margin-bottom: 0; }
.markdown-body :deep(ul), .markdown-body :deep(ol) { padding-left: 20px; margin: 6px 0; }
.markdown-body :deep(li) { margin: 3px 0; }
.markdown-body :deep(li p) { margin: 0; }
.markdown-body :deep(strong) { font-weight: 600; color: #F5F3FF; }
.markdown-body :deep(code) {
  background: rgba(99, 102, 241, 0.12);
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 13px;
  font-family: 'Fira Code', 'Consolas', monospace;
}
.markdown-body :deep(pre) {
  background: rgba(15, 15, 35, 0.8);
  padding: 12px 16px;
  border-radius: 10px;
  overflow-x: auto;
  margin: 8px 0;
  border: 1px solid rgba(255, 255, 255, 0.06);
}
.markdown-body :deep(pre code) {
  background: none;
  padding: 0;
}
.markdown-body :deep(h1), .markdown-body :deep(h2), .markdown-body :deep(h3) {
  margin: 12px 0 6px;
  font-weight: 600;
  color: #F5F3FF;
}
.markdown-body :deep(blockquote) {
  border-left: 3px solid #6366F1;
  padding-left: 12px;
  margin: 8px 0;
  color: rgba(255, 255, 255, 0.6);
}
.markdown-body :deep(hr) {
  border: none;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
  margin: 12px 0;
}

/* ======================== Input Area ======================== */
.chat-input-area {
  padding: 16px 24px 20px;
  flex-shrink: 0;
  background: rgba(30, 30, 50, 0.3);
  border-top: 1px solid rgba(255, 255, 255, 0.05);
}

.input-wrapper {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  max-width: 800px;
  margin: 0 auto;
  background: rgba(30, 30, 50, 0.6);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 14px;
  padding: 8px 8px 8px 16px;
  transition: border-color 0.2s;
}

.input-wrapper:focus-within {
  border-color: rgba(167, 139, 250, 0.4);
}

.input-wrapper :deep(.el-textarea__inner) {
  background: transparent !important;
  border: none !important;
  box-shadow: none !important;
  color: #F5F3FF !important;
  font-size: 14px;
  padding: 4px 0;
  line-height: 1.5;
  resize: none;
}

.input-wrapper :deep(.el-textarea__inner::placeholder) {
  color: rgba(255, 255, 255, 0.3);
}

.send-btn {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  border: none;
  background: rgba(255, 255, 255, 0.06);
  color: rgba(255, 255, 255, 0.3);
  cursor: not-allowed;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  transition: all 0.2s;
}

.send-btn.active {
  background: #6366F1;
  color: #fff;
  cursor: pointer;
}

.send-btn.active:hover {
  background: #4F46E5;
}

.loading-icon {
  animation: spin 1s linear infinite;
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.input-hint {
  text-align: center;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.25);
  margin-top: 8px;
}

/* ======================== Responsive ======================== */
@media (max-width: 768px) {
  .history-panel {
    display: none;
  }

  .chat-header {
    padding: 12px 16px;
  }

  .message-row {
    padding: 12px 16px;
  }

  .chat-input-area {
    padding: 12px 16px 16px;
  }

  .quick-actions {
    grid-template-columns: 1fr;
  }
}

/* ======================== ElMessageBox dark override ======================== */
:deep(.el-message-box) {
  background: rgba(30, 30, 50, 0.95) !important;
  border: 1px solid rgba(255, 255, 255, 0.1) !important;
}
</style>
