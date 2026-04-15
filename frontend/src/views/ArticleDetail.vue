<template>
  <SimpleLayout>
    <div class="article-container">
      <div v-if="loading" class="loading-state">
        <el-skeleton :rows="10" animated />
      </div>

      <div v-else-if="article" class="article-content-wrapper">
        <div class="glass-card article-card">
          <!-- Article Header -->
          <div class="article-header">
            <div class="cover-wrapper" v-if="article.coverUrl">
              <img :src="article.coverUrl" :alt="article.title" class="article-cover" />
            </div>

            <h1 class="article-title">{{ article.title }}</h1>

            <div class="article-meta">
              <div class="meta-item">
                <el-icon><User /></el-icon>
                <span>{{ article.authorName }}</span>
              </div>
              <div class="meta-item">
                <el-icon><Calendar /></el-icon>
                <span>{{ formatDate(article.createdAt) }}</span>
              </div>
              <div class="meta-item">
                <el-icon><View /></el-icon>
                <span>{{ article.viewCount }} 阅读</span>
              </div>
              <div class="meta-item">
                <el-tag size="small" effect="dark" class="glass-tag">{{ article.subjectName }}</el-tag>
              </div>
            </div>

            <!-- Tags -->
            <div class="article-tags" v-if="article.tags && article.tags.length > 0">
              <el-tag
                v-for="tag in article.tags"
                :key="tag"
                size="small"
                effect="plain"
                class="tag-item"
              >{{ tag }}</el-tag>
            </div>
          </div>

          <!-- Article Body -->
          <div class="article-body">
            <div class="article-html" v-html="renderedContent"></div>
          </div>

          <!-- Actions -->
          <div class="article-actions">
            <el-button
              :type="hasLiked ? 'primary' : 'default'"
              class="action-btn glass-button"
              :class="{ 'is-active': hasLiked }"
              circle
              @click="toggleLike"
            >
              <el-icon><component :is="hasLiked ? 'StarFilled' : 'Star'" /></el-icon>
            </el-button>
            <span class="action-count">{{ likeCount }}</span>
          </div>
        </div>

        <!-- Comments Section (Placeholder) -->
        <div class="glass-card comments-card">
          <h3>评论区</h3>
          <el-empty description="暂无评论" />
        </div>

        <!-- AI Article Assistant -->
        <ArticleAiAssistant
          :article-id="article.id"
          :article-title="article.title"
        />
      </div>

      <div v-else class="error-state">
        <el-empty description="文章不存在或已被删除">
          <el-button type="primary" @click="$router.push('/articles')">返回列表</el-button>
        </el-empty>
      </div>
    </div>
  </SimpleLayout>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { User, Calendar, View, Star, StarFilled } from '@element-plus/icons-vue'
import { articleApi } from '@/api/article'
import type { ArticleDetail as ArticleDetailType } from '@/types'
import { formatDate } from '@/utils/date'
import { ElMessage } from 'element-plus'
import SimpleLayout from '@/components/SimpleLayout.vue'
import ArticleAiAssistant from '@/components/ArticleAiAssistant.vue'
import { renderMarkdown } from '@/utils/markdown'

const route = useRoute()
const loading = ref(true)
const article = ref<ArticleDetailType | null>(null)
const hasLiked = ref(false)
const likeCount = ref(0)

// Render content: try markdown first, fall back to raw HTML
const renderedContent = computed(() => {
  if (!article.value?.content) return ''
  const content = article.value.content
  // If content looks like HTML (starts with < tag), render as-is
  if (content.trimStart().startsWith('<')) {
    return content
  }
  // Otherwise parse as Markdown (with LaTeX math support)
  return renderMarkdown(content)
})

const fetchArticle = async () => {
  const id = Number(route.params.id)
  if (!id) return

  try {
    const res = await articleApi.getArticleDetail(id)
    if (res.code === 200) {
      // 前端防御：如果文章不是已发布状态，不展示内容
      if (res.data.status && res.data.status !== 'PUBLISHED') {
        article.value = null
      } else {
        article.value = res.data
        likeCount.value = res.data.likeCount || 0
      }
    }
  } catch (error) {
    console.error('Failed to fetch article', error)
  } finally {
    loading.value = false
  }
}

const toggleLike = async () => {
  hasLiked.value = !hasLiked.value
  likeCount.value += hasLiked.value ? 1 : -1
  ElMessage.success(hasLiked.value ? '已点赞' : '取消点赞')
}

onMounted(() => {
  fetchArticle()
})
</script>

<style scoped>
.article-container {
  max-width: 960px;
  margin: 0 auto;
  width: 100%;
}

.article-card {
  padding: 48px 56px;
  margin-bottom: 24px;
  background: var(--color-bg-glass);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-lg);
  transition: all 0.3s ease;
}

/* Light Theme Article Card */
:root.light .article-card {
  background: rgba(255, 255, 255, 0.8);
  border: 1px solid rgba(99, 102, 241, 0.1);
  box-shadow: 0 4px 16px rgba(99, 102, 241, 0.1);
}

/* Dark Theme Article Card */
:root.dark .article-card {
  background: rgba(30, 30, 50, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.1);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);
}

.article-header {
  margin-bottom: 32px;
  text-align: center;
}

.cover-wrapper {
  width: 100%;
  max-height: 400px;
  border-radius: 16px;
  overflow: hidden;
  margin-bottom: 24px;
  box-shadow: 0 8px 24px rgba(0,0,0,0.15);
}

.article-cover {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.article-title {
  font-size: 32px;
  color: var(--color-text-primary);
  margin-bottom: 16px;
  line-height: 1.4;
  font-weight: 700;
}

.article-meta {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 24px;
  color: var(--color-text-muted);
  font-size: 14px;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 6px;
}

.article-tags {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 16px;
}

.tag-item {
  border-radius: 12px;
}

/* Article Body - Main content area */
.article-body {
  color: var(--color-text-primary);
  line-height: 1.8;
  font-size: 16px;
  margin-bottom: 40px;
}

/* ===== Rich typography for rendered article content ===== */
:deep(.article-html) {
  word-wrap: break-word;
  overflow-wrap: break-word;
}

:deep(.article-html h1) {
  color: var(--color-text-primary);
  font-size: 28px;
  font-weight: 700;
  margin: 36px 0 16px;
  padding-bottom: 8px;
  border-bottom: 2px solid var(--color-border);
}

:deep(.article-html h2) {
  color: var(--color-text-primary);
  font-size: 24px;
  font-weight: 600;
  margin: 32px 0 14px;
  padding-bottom: 6px;
  border-bottom: 1px solid var(--color-border);
}

:deep(.article-html h3) {
  color: var(--color-text-primary);
  font-size: 20px;
  font-weight: 600;
  margin: 28px 0 12px;
}

:deep(.article-html h4),
:deep(.article-html h5),
:deep(.article-html h6) {
  color: var(--color-text-primary);
  font-size: 17px;
  font-weight: 600;
  margin: 24px 0 10px;
}

:deep(.article-html p) {
  margin-bottom: 16px;
  line-height: 1.8;
}

:deep(.article-html img) {
  max-width: 100%;
  border-radius: 8px;
  margin: 16px 0;
  display: block;
}

:deep(.article-html a) {
  color: #6366F1;
  text-decoration: none;
  border-bottom: 1px solid transparent;
  transition: border-color 0.2s;
}

:deep(.article-html a:hover) {
  border-bottom-color: #6366F1;
}

:deep(.article-html blockquote) {
  margin: 16px 0;
  padding: 12px 20px;
  border-left: 4px solid #6366F1;
  background: rgba(99, 102, 241, 0.05);
  border-radius: 0 8px 8px 0;
  color: var(--color-text-secondary);
}

:deep(.article-html pre) {
  background: #1e1e2e;
  color: #cdd6f4;
  padding: 20px 24px;
  border-radius: 12px;
  overflow-x: auto;
  margin: 16px 0;
  font-size: 14px;
  line-height: 1.6;
}

:deep(.article-html code) {
  font-family: 'JetBrains Mono', 'Fira Code', 'Consolas', monospace;
  font-size: 0.9em;
}

:deep(.article-html :not(pre) > code) {
  background: rgba(99, 102, 241, 0.1);
  color: #6366F1;
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 0.85em;
}

:deep(.article-html ul),
:deep(.article-html ol) {
  padding-left: 24px;
  margin-bottom: 16px;
}

:deep(.article-html li) {
  margin-bottom: 6px;
  line-height: 1.7;
}

:deep(.article-html table) {
  width: 100%;
  border-collapse: collapse;
  margin: 16px 0;
  font-size: 15px;
}

:deep(.article-html th),
:deep(.article-html td) {
  border: 1px solid var(--color-border);
  padding: 10px 14px;
  text-align: left;
}

:deep(.article-html th) {
  background: rgba(99, 102, 241, 0.08);
  font-weight: 600;
}

:deep(.article-html hr) {
  border: none;
  border-top: 1px solid var(--color-border);
  margin: 32px 0;
}

/* KaTeX Math Formula Styles */
:deep(.article-html .katex-display) {
  overflow-x: auto;
  overflow-y: hidden;
  padding: 8px 0;
  margin: 16px 0;
}

:deep(.article-html .katex) {
  font-size: 1.1em;
}

:deep(.article-html p > .katex) {
  font-size: 1em;
}

/* Actions */
.article-actions {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 12px;
  padding-top: 24px;
  border-top: 1px solid var(--color-border);
}

.action-count {
  color: var(--color-text-primary);
  font-size: 16px;
}

/* Comments Card */
.comments-card {
  padding: 24px;
  background: var(--color-bg-glass);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-lg);
  transition: all 0.3s ease;
}

/* Light Theme Comments Card */
:root.light .comments-card {
  background: rgba(255, 255, 255, 0.8);
  border: 1px solid rgba(99, 102, 241, 0.1);
}

/* Dark Theme Comments Card */
:root.dark .comments-card {
  background: rgba(30, 30, 50, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.1);
}

.comments-card h3 {
  color: var(--color-text-primary);
  margin-bottom: 20px;
}

.is-active {
  color: #F59E0B !important;
  border-color: #F59E0B !important;
  background: rgba(245, 158, 11, 0.2) !important;
}

.loading-state,
.error-state {
  padding: 60px 0;
}

/* Responsive */
@media (max-width: 768px) {
  .article-card {
    padding: 24px 20px;
  }

  .article-title {
    font-size: 24px;
  }

  .article-meta {
    gap: 12px;
  }
}
</style>
