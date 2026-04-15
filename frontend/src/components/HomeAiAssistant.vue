<template>
  <div class="home-ai-assistant">
    <!-- Toggle Button -->
    <div class="ai-toggle" @click="togglePanel" :class="{ 'is-active': showPanel }">
      <el-icon :size="22"><ChatDotRound /></el-icon>
    </div>

    <!-- Chat Panel -->
    <transition name="slide-up">
      <div v-show="showPanel" class="ai-panel glass-card">
        <div class="ai-panel-header">
          <div class="header-title">
            <el-icon :size="18"><ChatDotRound /></el-icon>
            <span>AI 学习助手</span>
          </div>
          <el-button link @click="togglePanel">
            <el-icon :size="18"><Close /></el-icon>
          </el-button>
        </div>

        <!-- Messages -->
        <div class="ai-messages" ref="messagesRef">
          <!-- Welcome message -->
          <div v-if="messages.length === 0" class="ai-welcome">
            <div class="welcome-icon">
              <el-icon :size="36"><Compass /></el-icon>
            </div>
            <p class="welcome-title">你好！我是 AI 学习助手</p>
            <p class="welcome-sub">告诉我你想学什么，我来为你推荐文章、视频和课程</p>
            <div class="quick-actions">
              <el-button
                v-for="q in quickQuestions"
                :key="q"
                size="small"
                class="quick-btn"
                @click="sendMessage(q)"
                :disabled="streaming"
              >{{ q }}</el-button>
            </div>
          </div>

          <!-- Chat messages -->
          <div
            v-for="(msg, index) in messages"
            :key="index"
            class="message-item"
            :class="msg.role"
          >
            <div class="message-avatar">
              <el-icon v-if="msg.role === 'assistant'" :size="16"><ChatDotRound /></el-icon>
              <el-icon v-else :size="16"><User /></el-icon>
            </div>
            <div class="message-content">
              <div
                v-if="msg.role === 'assistant'"
                class="message-text markdown-body"
                v-html="renderMarkdown(msg.content)"
                @click="handleLinkClick"
              />
              <div v-else class="message-text">{{ msg.content }}</div>
            </div>
          </div>
        </div>

        <!-- Input -->
        <div class="ai-input">
          <el-input
            v-model="inputText"
            placeholder="输入你想学习的内容..."
            :disabled="streaming"
            @keyup.enter="sendMessage()"
            size="default"
          />
          <el-button
            type="primary"
            :disabled="!inputText.trim() || streaming"
            @click="sendMessage()"
            :loading="streaming"
            circle
            size="default"
          >
            <el-icon v-if="!streaming"><Promotion /></el-icon>
          </el-button>
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup lang="ts">
import { ref, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ChatDotRound, Close, User, Promotion, Compass } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { renderMarkdown as baseRenderMarkdown } from '@/utils/markdown'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

interface ChatMessage {
  role: 'user' | 'assistant'
  content: string
}

const showPanel = ref(false)
const inputText = ref('')
const messages = ref<ChatMessage[]>([])
const streaming = ref(false)
const messagesRef = ref<HTMLElement>()
const currentAssistantMessage = ref('')

const quickQuestions = [
  '推荐一些 Python 入门资料',
  '有哪些关于机器学习的视频？',
  '帮我找 Java 相关课程',
]

const togglePanel = () => {
  showPanel.value = !showPanel.value
}

/**
 * Fix common Markdown formatting issues from AI models
 */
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
    const fixed = fixMarkdownSyntax(text)
    return baseRenderMarkdown(fixed)
  } catch {
    return text
  }
}

/**
 * 拦截 Markdown 渲染出的内链（/articles/:id 等），用 router.push 跳转避免整页刷新
 */
const handleLinkClick = (e: MouseEvent) => {
  const target = e.target as HTMLElement
  const anchor = target.closest('a') as HTMLAnchorElement | null
  if (!anchor) return
  const href = anchor.getAttribute('href')
  if (href && href.startsWith('/')) {
    e.preventDefault()
    router.push(href)
    showPanel.value = false
  }
}

const scrollToBottom = () => {
  nextTick(() => {
    if (messagesRef.value) {
      messagesRef.value.scrollTop = messagesRef.value.scrollHeight
    }
  })
}

const sendMessage = async (text?: string) => {
  const question = (text || inputText.value).trim()
  if (!question || streaming.value) return

  inputText.value = ''
  messages.value.push({ role: 'user', content: question })
  scrollToBottom()

  const assistantIndex = messages.value.length
  messages.value.push({ role: 'assistant', content: '' })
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
      body: JSON.stringify({ question })
    })

    if (!response.ok) {
      let errMsg = 'AI 服务请求失败'
      try {
        const errData = await response.json()
        errMsg = errData.message || errMsg
      } catch {}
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
            if (data.startsWith(' ')) {
              data = data.slice(1)
            }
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
          messages.value[assistantIndex].content = 'AI 服务暂时不可用，请稍后重试。'
          streaming.value = false
          continue
        }

        currentAssistantMessage.value += eventData
        messages.value[assistantIndex].content = currentAssistantMessage.value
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
          messages.value[assistantIndex].content = currentAssistantMessage.value
        }
      }
    }

    if (!messages.value[assistantIndex].content) {
      messages.value[assistantIndex].content = '暂时没有找到相关资源，请尝试其他关键词。'
    }
  } catch (error: any) {
    const errMsg = error.message || 'AI 服务异常，请稍后重试'
    ElMessage.error(errMsg)
    if (messages.value[assistantIndex]) {
      messages.value[assistantIndex].content = errMsg
    }
  } finally {
    streaming.value = false
    scrollToBottom()
  }
}
</script>

<style scoped>
.home-ai-assistant {
  position: fixed;
  bottom: 24px;
  right: 24px;
  z-index: 1000;
}

/* Toggle button */
.ai-toggle {
  width: 52px;
  height: 52px;
  border-radius: 50%;
  background: var(--color-primary);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: #fff;
  box-shadow: 0 4px 16px rgba(99, 102, 241, 0.45);
  transition: transform 0.2s, box-shadow 0.2s;
  margin-left: auto;
}

.ai-toggle:hover {
  transform: scale(1.08);
  box-shadow: 0 6px 24px rgba(99, 102, 241, 0.6);
}

.ai-toggle.is-active {
  background: var(--color-primary-dark, #4f46e5);
}

/* Panel */
.ai-panel {
  position: absolute;
  bottom: 64px;
  right: 0;
  width: 380px;
  max-height: 70vh;
  display: flex;
  flex-direction: column;
  background: var(--color-bg-glass-solid);
  backdrop-filter: blur(var(--blur-lg));
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-xl);
  overflow: hidden;
}

:root.light .ai-panel {
  background: rgba(255, 255, 255, 0.95);
  border: 1px solid rgba(99, 102, 241, 0.15);
  box-shadow: 0 8px 40px rgba(0, 0, 0, 0.12);
}

/* Header */
.ai-panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  border-bottom: 1px solid var(--color-border);
  flex-shrink: 0;
}

.header-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  font-size: 15px;
  color: var(--color-text-primary);
}

.header-title .el-icon {
  color: var(--color-primary);
}

/* Messages area */
.ai-messages {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  min-height: 300px;
  max-height: calc(70vh - 130px);
  display: flex;
  flex-direction: column;
  gap: 12px;
}

/* Welcome */
.ai-welcome {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  padding: 16px 0;
  color: var(--color-text-secondary);
  text-align: center;
}

.welcome-icon {
  color: var(--color-primary);
  margin-bottom: 4px;
}

.welcome-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
}

.welcome-sub {
  font-size: 13px;
  color: var(--color-text-secondary);
  margin: 0;
}

.quick-actions {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
  margin-top: 8px;
}

.quick-btn {
  width: 100%;
  justify-content: flex-start;
  border-radius: 20px !important;
  border-color: var(--color-border) !important;
  color: var(--color-text-secondary) !important;
  font-size: 13px !important;
  padding: 6px 14px !important;
  background: var(--color-bg-glass) !important;
  transition: background 0.2s, border-color 0.2s;
}

.quick-btn:hover {
  border-color: var(--color-primary) !important;
  color: var(--color-primary) !important;
  background: rgba(99, 102, 241, 0.06) !important;
}

/* Message items */
.message-item {
  display: flex;
  gap: 8px;
  align-items: flex-start;
}

.message-item.user {
  flex-direction: row-reverse;
}

.message-avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: var(--color-bg-glass);
  border: 1px solid var(--color-border);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  color: var(--color-primary);
}

.message-item.user .message-avatar {
  background: var(--color-primary);
  color: #fff;
  border-color: var(--color-primary);
}

.message-content {
  flex: 1;
  min-width: 0;
}

.message-text {
  padding: 10px 14px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.6;
  word-break: break-word;
  background: var(--color-bg-glass);
  border: 1px solid var(--color-border);
  color: var(--color-text-primary);
}

.message-item.user .message-text {
  background: var(--color-primary);
  color: #fff;
  border-color: var(--color-primary);
  border-bottom-right-radius: 4px;
}

.message-item.assistant .message-text {
  border-bottom-left-radius: 4px;
}

/* Markdown styles inside AI bubble */
.markdown-body :deep(a) {
  color: var(--color-primary);
  text-decoration: underline;
  cursor: pointer;
}

.markdown-body :deep(p) {
  margin: 4px 0;
}

.markdown-body :deep(ul),
.markdown-body :deep(ol) {
  padding-left: 18px;
  margin: 4px 0;
}

.markdown-body :deep(li) {
  margin: 2px 0;
}

.markdown-body :deep(strong) {
  font-weight: 600;
}

.markdown-body :deep(code) {
  background: rgba(99, 102, 241, 0.1);
  padding: 1px 4px;
  border-radius: 4px;
  font-size: 13px;
}

/* Input area */
.ai-input {
  display: flex;
  gap: 8px;
  padding: 12px 16px;
  border-top: 1px solid var(--color-border);
  flex-shrink: 0;
}

.ai-input .el-input {
  flex: 1;
}

.ai-input :deep(.el-input__wrapper) {
  border-radius: 20px;
  background: var(--color-bg-glass);
  border: 1px solid var(--color-border);
  box-shadow: none;
}

:root.light .ai-input :deep(.el-input__wrapper) {
  background: rgba(243, 244, 246, 0.8);
}

/* Slide transition */
.slide-up-enter-active,
.slide-up-leave-active {
  transition: all 0.3s ease;
}

.slide-up-enter-from,
.slide-up-leave-to {
  opacity: 0;
  transform: translateY(16px) scale(0.96);
}

/* Responsive */
@media (max-width: 480px) {
  .home-ai-assistant {
    bottom: 16px;
    right: 16px;
  }

  .ai-panel {
    width: calc(100vw - 32px);
    right: 0;
    bottom: 60px;
    max-height: 70vh;
  }
}
</style>
