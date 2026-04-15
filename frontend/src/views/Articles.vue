<template>
  <MainLayout>
    <div class="articles-container">
      <!-- Background Elements -->
      <div class="mesh-blob blob-1"></div>
      <div class="mesh-blob blob-2"></div>

      <!-- Filter Section -->
      <div class="glass-card filter-card">
        <div class="filter-header">
          <h2 class="page-title">知识文库</h2>
          <p class="page-subtitle">探索海量优质教学资源</p>
        </div>
        
        <div class="filter-controls">
          <el-input
            v-model="query.keyword"
            placeholder="搜索文章标题或内容..."
            :prefix-icon="Search"
            clearable
            class="search-input"
            @keyup.enter="handleSearch"
            size="large"
          />
          
          <el-select
            v-model="query.subjectId"
            placeholder="选择学科"
            clearable
            class="subject-select"
            size="large"
            @change="handleSearch"
          >
            <el-option
              v-for="item in subjects"
              :key="item.id"
              :label="item.subjectName"
              :value="item.id"
            />
          </el-select>
          
          <el-button type="primary" size="large" @click="handleSearch" class="search-btn">
            <el-icon><Search /></el-icon>
            搜索
          </el-button>
        </div>
      </div>

      <!-- Article List -->
      <div class="article-list" v-loading="loading">
        <template v-if="articles.length > 0">
          <div
            v-for="article in articles"
            :key="article.id"
            class="glass-card article-card"
            @click="viewArticle(article)"
          >
            <div class="article-cover" v-if="article.coverUrl">
              <img :src="article.coverUrl" alt="cover" loading="lazy" />
            </div>
            <div class="article-content">
              <div class="article-header">
                <el-tag v-if="article.subjectName" size="small" effect="dark" class="subject-tag">
                  {{ article.subjectName }}
                </el-tag>
                <span class="publish-date">{{ formatDate(article.createdAt) }}</span>
              </div>
              
              <h3 class="article-title">{{ article.title }}</h3>
              <p class="article-summary">{{ article.summary }}</p>
              
              <div class="article-footer">
                <div class="author-info">
                  <el-avatar :size="24" :src="article.authorAvatar || ''" class="author-avatar">
                    {{ article.authorName?.charAt(0).toUpperCase() || 'A' }}
                  </el-avatar>
                  <span class="author-name">{{ article.authorName }}</span>
                </div>
                
                <div class="article-stats">
                  <span class="stat-item">
                    <el-icon><View /></el-icon>
                    {{ article.viewCount || 0 }}
                  </span>
                </div>
              </div>
            </div>
          </div>
        </template>
        
        <div v-else-if="!loading" class="empty-state">
          <el-empty description="暂无相关文章" />
        </div>
      </div>

      <!-- Pagination -->
      <div class="pagination-container" v-if="total > 0">
        <el-pagination
          v-model:current-page="pagination.current"
          v-model:page-size="pagination.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, prev, pager, next"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
          background
        />
      </div>
    </div>
  </MainLayout>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Search, View } from '@element-plus/icons-vue'
import { dayjs } from 'element-plus'
import MainLayout from '@/components/MainLayout.vue'
import { articleApi, subjectApi } from '@/api'
import type { Article, ArticleQuery, Subject } from '@/types'

const router = useRouter()
const loading = ref(false)
const articles = ref<Article[]>([])
const subjects = ref<Subject[]>([])
const total = ref(0)

const pagination = reactive({
  current: 1,
  size: 10
})

const query = reactive<ArticleQuery>({
  keyword: '',
  subjectId: undefined
})

const formatDate = (date?: string) => {
  return date ? dayjs(date).format('YYYY-MM-DD') : ''
}

const fetchSubjects = async () => {
  try {
    const res = await subjectApi.getActiveSubjects()
    if (res.code === 200) {
      subjects.value = res.data
    }
  } catch (error) {
    console.error(error)
  }
}

const fetchArticles = async () => {
  loading.value = true
  try {
    const res = await articleApi.getArticles({
      ...query,
      current: pagination.current,
      size: pagination.size,
      status: 'PUBLISHED'
    })
    if (res.code === 200) {
      articles.value = res.data.records
      total.value = res.data.total
    }
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.current = 1
  fetchArticles()
}

const handleSizeChange = (val: number) => {
  pagination.size = val
  fetchArticles()
}

const handleCurrentChange = (val: number) => {
  pagination.current = val
  fetchArticles()
}

const viewArticle = (article: Article) => {
  router.push(`/article/${article.id}`)
}

onMounted(() => {
  fetchSubjects()
  fetchArticles()
})
</script>

<style scoped>
.articles-container {
  max-width: 1000px;
  margin: 100px auto 40px;
  padding: 0 20px;
  position: relative;
}

.mesh-blob {
  position: absolute;
  filter: blur(90px);
  opacity: 0.4;
  z-index: -1;
  border-radius: 50%;
}

.blob-1 {
  top: -50px;
  left: -100px;
  width: 400px;
  height: 400px;
  background: radial-gradient(circle, #818CF8, #C7D2FE);
}

.blob-2 {
  bottom: 10%;
  right: -100px;
  width: 300px;
  height: 300px;
  background: radial-gradient(circle, #F472B6, #FECDD3);
}

.filter-card {
  padding: 40px;
  margin-bottom: 30px;
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(20px);
  border-radius: 24px;
  border: 1px solid rgba(255, 255, 255, 0.6);
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.05);
}

.filter-header {
  text-align: center;
  margin-bottom: 30px;
}

.page-title {
  font-size: 32px;
  font-weight: 800;
  color: #1E293B;
  margin: 0 0 8px;
  background: linear-gradient(135deg, #1E293B 0%, #475569 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.page-subtitle {
  color: #64748B;
  font-size: 16px;
}

.filter-controls {
  display: flex;
  gap: 16px;
  max-width: 800px;
  margin: 0 auto;
}

.search-input {
  flex: 2;
}

.subject-select {
  flex: 1;
}

/* Article List */
.article-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.article-card {
  display: flex;
  background: var(--color-bg-glass);
  backdrop-filter: blur(var(--blur-md));
  border: 1px solid var(--color-border);
  border-radius: var(--radius-xl);
  overflow: hidden;
  cursor: pointer;
  transition: all 0.3s ease;
  min-height: 180px;
  box-shadow: var(--shadow-lg);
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

.article-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-xl);
  border-color: var(--color-border-dark);
}

/* Light Theme Hover */
:root.light .article-card:hover {
  box-shadow: 0 12px 40px rgba(99, 102, 241, 0.15);
  border-color: rgba(99, 102, 241, 0.3);
}

/* Dark Theme Hover */
:root.dark .article-card:hover {
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.4);
  border-color: rgba(99, 102, 241, 0.3);
}

.article-cover {
  width: 240px;
  flex-shrink: 0;
  overflow: hidden;
}

.article-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.article-card:hover .article-cover img {
  transform: scale(1.05);
}

.article-content {
  flex: 1;
  padding: 24px;
  display: flex;
  flex-direction: column;
}

.article-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.subject-tag {
  border: none;
  background: linear-gradient(135deg, #6366F1, #8B5CF6);
}

.publish-date {
  font-size: 13px;
  color: var(--color-text-muted);
}

.article-title {
  font-size: 20px;
  font-weight: 700;
  color: var(--color-text-primary);
  margin: 0 0 12px;
  line-height: 1.4;
}

.article-summary {
  font-size: 15px;
  color: var(--color-text-secondary);
  line-height: 1.6;
  flex: 1;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  margin-bottom: 20px;
}

.article-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 16px;
  border-top: 1px solid var(--color-border);
}

.author-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.author-name {
  font-size: 14px;
  color: var(--color-text-secondary);
  font-weight: 500;
}

.article-stats {
  display: flex;
  gap: 16px;
  color: var(--color-text-muted);
  font-size: 13px;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 4px;
}

.pagination-container {
  margin-top: 40px;
  display: flex;
  justify-content: center;
}

.empty-state {
  padding: 60px 0;
  text-align: center;
}

/* Custom Styles for Element UI components */
:deep(.el-input__wrapper),
:deep(.el-select__wrapper) {
  background-color: rgba(255, 255, 255, 0.5);
  box-shadow: none !important;
  border: 1px solid rgba(203, 213, 225, 0.6);
  border-radius: 12px;
  padding: 8px 16px;
  transition: all 0.3s ease;
}

:deep(.el-input__wrapper:hover),
:deep(.el-input__wrapper.is-focus),
:deep(.el-select__wrapper:hover),
:deep(.el-select__wrapper.is-focused) {
  background-color: #fff;
  border-color: #6366F1;
  box-shadow: 0 0 0 4px rgba(99, 102, 241, 0.1) !important;
}

:deep(.el-pagination.is-background .el-pager li:not(.is-disabled).is-active) {
  background-color: #6366F1;
}

@media (max-width: 768px) {
  .filter-controls {
    flex-direction: column;
  }
  
  .article-card {
    flex-direction: column;
  }
  
  .article-cover {
    width: 100%;
    height: 200px;
  }
}
</style>
