<template>
  <div class="ai-assistant">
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
            <span>AI 文章助手</span>
          </div>
          <el-button link @click="togglePanel">
            <el-icon :size="18"><Close /></el-icon>
          </el-button>
        </div>

        <!-- Messages -->
        <div class="ai-messages" ref="messagesRef">
          <!-- Welcome message -->
          <div v-if="messages.length === 0" class="ai-welcome">
            <p>你好！我是这篇文章的 AI 助手。</p>
            <p>你可以问我关于文章内容的任何问题，例如：</p>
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
              <div v-if="msg.role === 'assistant'" class="markdown-body" v-html="renderMarkdown(msg.content)"></div>
              <div v-else>{{ msg.content }}</div>
            </div>
          </div>

          <!-- Streaming indicator -->
          <div v-if="streaming && !currentAssistantMessage" class="message-item assistant">
            <div class="message-avatar">
              <el-icon :size="16"><ChatDotRound /></el-icon>
            </div>
            <div class="message-content typing-indicator">
              <span></span><span></span><span></span>
            </div>
          </div>
        </div>

        <!-- Input -->
        <div class="ai-input">
          <el-input
            v-model="inputText"
            placeholder="输入你的问题..."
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
import { ref, nextTick, watch } from 'vue'
import { ChatDotRound, Close, User, Promotion } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { renderMarkdown as baseRenderMarkdown } from '@/utils/markdown'
import { useUserStore } from '@/stores/user'

const props = defineProps<{
  articleId: number
  articleTitle: string
}>()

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
  '帮我总结这篇文章',
  '提炼文章要点',
  '解释核心概念'
]

const togglePanel = () => {
  showPanel.value = !showPanel.value
}

/**
 * Fix common Markdown formatting issues from AI models (especially Chinese LLMs)
 * Many models output Markdown syntax without required spaces, e.g.:
 *   ###标题  → ### 标题
 *   -列表项  → - 列表项
 *   1.内容   → 1. 内容
 */
const fixMarkdownSyntax = (text: string): string => {
  return text
    // Fix headings: ###标题 → ### 标题 (1-6 # signs followed by non-space, non-# char)
    .replace(/^(#{1,6})([^\s#])/gm, '$1 $2')
    // Fix unordered list: -内容 → - 内容 (line starts with - followed by non-space)
    .replace(/^(-|\*|\+)([^\s])/gm, '$1 $2')
    // Fix ordered list: 1.内容 → 1. 内容
    .replace(/^(\d+\.)([^\s])/gm, '$1 $2')
    // Fix bold/italic not rendering when stuck to Chinese chars: **文字** is fine, but ensure spacing around ---
    // Fix horizontal rules stuck to content: 内容--- → 内容\n---
    .replace(/([^\n])(\n---)/g, '$1\n$2')
}

const renderMarkdown = (text: string) => {
  if (!text) return ''
  try {
    const fixed = fixMarkdownSyntax(text)
    return baseRenderMarkdown(fixed)
  } catch {
    // Fallback: if markdown parsing fails during streaming, show as plain text with <br>
    return text.replace(/\n/g, '<br>')
  }
}

const scrollToBottom = async () => {
  await nextTick()
  if (messagesRef.value) {
    messagesRef.value.scrollTop = messagesRef.value.scrollHeight
  }
}

// Watch for streaming content updates to auto-scroll
watch(currentAssistantMessage, () => {
  scrollToBottom()
})

const sendMessage = async (text?: string) => {
  const question = (text || inputText.value).trim()
  if (!question || streaming.value) return

  inputText.value = ''

  // Add user message
  messages.value.push({ role: 'user', content: question })

  // Add empty assistant message that will be filled by streaming
  messages.value.push({ role: 'assistant', content: '' })
  const assistantIndex = messages.value.length - 1

  streaming.value = true
  currentAssistantMessage.value = ''

  await scrollToBottom()

  try {
    const token = userStore.token
    const response = await fetch('/api/ai/article-chat', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { 'Authorization': `Bearer ${token}` } : {})
      },
      body: JSON.stringify({
        articleId: props.articleId,
        question
      })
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

      // SSE spec: events are separated by blank lines (\n\n)
      // Each event can have multiple "data:" lines, joined by \n
      const eventBlocks = buffer.split('\n\n')
      // Last element may be incomplete, keep it in buffer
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
            // SSE spec: single leading space after colon is stripped
            if (data.startsWith(' ')) {
              data = data.slice(1)
            }
            dataLines.push(data)
          }
          // Skip comment lines (starting with :) and other fields
        }

        if (dataLines.length === 0) continue

        // SSE spec: multiple data lines are joined with \n
        const eventData = dataLines.join('\n')

        // Skip done/error events
        if (eventName === 'done' || eventData === '[DONE]') {
          continue
        }
        if (eventName === 'error') {
          continue
        }

        currentAssistantMessage.value += eventData
        messages.value[assistantIndex].content = currentAssistantMessage.value
      }
    }

    // Handle any remaining buffer (last incomplete event)
    if (buffer.trim()) {
      const lines = buffer.split('\n')
      const dataLines: string[] = []
      for (const line of lines) {
        if (line.startsWith('data:')) {
          let data = line.slice(5)
          if (data.startsWith(' ')) {
            data = data.slice(1)
          }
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

    // If no content was received
    if (!messages.value[assistantIndex].content) {
      messages.value[assistantIndex].content = 'AI 未能生成回答，请重试。'
    }

  } catch (error: any) {
    const errMsg = error?.message || 'AI 服务暂时不可用'
    messages.value[messages.value.length - 1].content = errMsg
    ElMessage.error(errMsg)
  } finally {
    streaming.value = false
    currentAssistantMessage.value = ''
    await scrollToBottom()
  }
}
</script>

<style scoped>
.ai-assistant {
  position: fixed;
  bottom: 32px;
  right: 32px;
  z-index: 1000;
}

/* Toggle button */
.ai-toggle {
  width: 52px;
  height: 52px;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--color-primary), var(--color-primary-dark));
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 0 4px 20px rgba(99, 102, 241, 0.4);
  transition: all 0.3s ease;
}

.ai-toggle:hover {
  transform: scale(1.08);
  box-shadow: 0 6px 28px rgba(99, 102, 241, 0.5);
}

.ai-toggle.is-active {
  background: linear-gradient(135deg, #EF4444, #DC2626);
  box-shadow: 0 4px 20px rgba(239, 68, 68, 0.4);
}

/* Panel */
.ai-panel {
  position: absolute;
  bottom: 64px;
  right: 0;
  width: 400px;
  max-height: 560px;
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
  max-height: 400px;
}

.ai-messages::-webkit-scrollbar {
  width: 4px;
}

.ai-messages::-webkit-scrollbar-thumb {
  background: var(--color-border);
  border-radius: 2px;
}

/* Welcome */
.ai-welcome {
  text-align: center;
  color: var(--color-text-secondary);
  font-size: 14px;
  padding: 20px 0;
}

.ai-welcome p {
  margin-bottom: 8px;
}

.quick-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: center;
  margin-top: 16px;
}

.quick-btn {
  border-radius: 16px !important;
  font-size: 12px !important;
  border-color: var(--color-border) !important;
  color: var(--color-text-secondary) !important;
  background: transparent !important;
}

.quick-btn:hover {
  border-color: var(--color-primary) !important;
  color: var(--color-primary) !important;
}

/* Message items */
.message-item {
  display: flex;
  gap: 10px;
  margin-bottom: 16px;
  animation: fadeIn 0.2s ease-out;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(4px); }
  to { opacity: 1; transform: translateY(0); }
}

.message-item.user {
  flex-direction: row-reverse;
}

.message-avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.message-item.assistant .message-avatar {
  background: linear-gradient(135deg, var(--color-primary), var(--color-primary-dark));
  color: #fff;
}

.message-item.user .message-avatar {
  background: rgba(99, 102, 241, 0.15);
  color: var(--color-primary);
}

.message-content {
  max-width: 85%;
  padding: 10px 14px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.6;
  word-break: break-word;
}

.message-item.assistant .message-content {
  background: var(--color-bg-glass);
  color: var(--color-text-primary);
  border: 1px solid var(--color-border);
  border-top-left-radius: 4px;
}

:root.light .message-item.assistant .message-content {
  background: rgba(243, 244, 246, 0.8);
  border-color: rgba(99, 102, 241, 0.08);
}

.message-item.user .message-content {
  background: linear-gradient(135deg, var(--color-primary), var(--color-primary-dark));
  color: #fff;
  border-top-right-radius: 4px;
}

/* Markdown inside assistant messages */
.message-content :deep(.markdown-body) {
  font-size: 14px;
  line-height: 1.6;
}

.message-content :deep(p) {
  margin: 0 0 8px;
}

.message-content :deep(p:last-child) {
  margin-bottom: 0;
}

.message-content :deep(h1),
.message-content :deep(h2),
.message-content :deep(h3),
.message-content :deep(h4) {
  margin: 10px 0 6px;
  font-weight: 600;
  line-height: 1.4;
}

.message-content :deep(h1) { font-size: 1.2em; }
.message-content :deep(h2) { font-size: 1.1em; }
.message-content :deep(h3) { font-size: 1.05em; }
.message-content :deep(h4) { font-size: 1em; }

.message-content :deep(ul),
.message-content :deep(ol) {
  padding-left: 18px;
  margin: 4px 0;
}

.message-content :deep(li) {
  margin-bottom: 2px;
}

.message-content :deep(li p) {
  margin: 0;
}

.message-content :deep(code) {
  background: rgba(99, 102, 241, 0.1);
  padding: 1px 4px;
  border-radius: 3px;
  font-size: 0.9em;
  font-family: 'Fira Code', 'Consolas', monospace;
}

.message-content :deep(pre) {
  background: #1e1e2e;
  color: #cdd6f4;
  padding: 10px 12px;
  border-radius: 8px;
  overflow-x: auto;
  margin: 6px 0;
  font-size: 12px;
}

.message-content :deep(pre code) {
  background: none;
  padding: 0;
  color: inherit;
}

.message-content :deep(strong) {
  font-weight: 600;
}

.message-content :deep(em) {
  font-style: italic;
}

.message-content :deep(blockquote) {
  border-left: 3px solid var(--color-primary);
  padding-left: 10px;
  margin: 6px 0;
  color: var(--color-text-secondary);
}

.message-content :deep(hr) {
  border: none;
  border-top: 1px solid var(--color-border);
  margin: 8px 0;
}

.message-content :deep(table) {
  border-collapse: collapse;
  width: 100%;
  margin: 6px 0;
  font-size: 13px;
}

.message-content :deep(th),
.message-content :deep(td) {
  border: 1px solid var(--color-border);
  padding: 4px 8px;
  text-align: left;
}

.message-content :deep(th) {
  background: var(--color-bg-glass);
  font-weight: 600;
}

.message-content :deep(a) {
  color: var(--color-primary-light);
  text-decoration: none;
}

.message-content :deep(a:hover) {
  text-decoration: underline;
}

/* Typing indicator */
.typing-indicator {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 12px 16px !important;
}

.typing-indicator span {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--color-text-muted);
  animation: bounce 1.4s infinite ease-in-out both;
}

.typing-indicator span:nth-child(1) { animation-delay: -0.32s; }
.typing-indicator span:nth-child(2) { animation-delay: -0.16s; }
.typing-indicator span:nth-child(3) { animation-delay: 0s; }

@keyframes bounce {
  0%, 80%, 100% { transform: scale(0); }
  40% { transform: scale(1); }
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
  .ai-assistant {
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
