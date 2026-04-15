<template>
  <div class="home-container">
    <!-- Navbar -->
    <nav class="navbar glass-card">
      <div class="nav-brand">
        <el-icon :size="32" color="#6366F1"><Reading /></el-icon>
        <span class="brand-text">AI教学平台</span>
      </div>
      
      <div class="nav-search">
        <el-input
          v-model="searchQuery"
          placeholder="搜索文章..."
          prefix-icon="Search"
          class="search-input"
          @keyup.enter="handleSearch"
          clearable
          @clear="handleSearch"
        />
      </div>

      <div class="nav-user">
        <el-dropdown trigger="click" @command="handleCommand">
          <div class="user-profile">
            <el-avatar :size="36" :src="userStore.userInfo?.avatarUrl || defaultAvatar" />
            <span class="username">{{ userStore.userInfo?.username || userStore.userInfo?.username }}</span>
            <el-icon><CaretBottom /></el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人中心</el-dropdown-item>
              <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </nav>

    <div class="main-content">
      <!-- Sidebar - Subjects -->
      <aside class="sidebar glass-card">
        <h3 class="sidebar-title">
          <el-icon><Collection /></el-icon>
          <span>课程分类</span>
        </h3>
        
        <div class="subject-list">
          <div 
            class="subject-item" 
            :class="{ active: !currentSubjectId }"
            @click="handleSubjectSelect(null)"
          >
            <span class="subject-name">全部推荐</span>
            <el-icon><ArrowRight /></el-icon>
          </div>
          
          <div 
            v-for="subject in subjects" 
            :key="subject.id"
            class="subject-item"
            :class="{ active: currentSubjectId === subject.id }"
            @click="handleSubjectSelect(subject.id)"
          >
            <span class="subject-name">{{ subject.name }}</span>
            <el-icon><ArrowRight /></el-icon>
          </div>
        </div>
      </aside>

      <!-- Main Feed - Articles -->
      <main class="feed-section">
        <div class="feed-header">
          <h2>{{ currentSubjectName }}</h2>
          <div class="feed-filters">
            <el-radio-group v-model="sortBy" size="small" @change="handleSortChange">
              <el-radio-button label="latest">最新</el-radio-button>
              <el-radio-button label="hot">最热</el-radio-button>
            </el-radio-group>
          </div>
        </div>

        <div v-if="loading" class="loading-state">
          <el-skeleton :rows="3" animated />
          <el-skeleton :rows="3" animated style="margin-top: 20px" />
        </div>

        <div v-else-if="articles.length > 0" class="article-grid">
          <div 
            v-for="article in articles" 
            :key="article.id" 
            class="article-card glass-card glass-card-hover"
            @click="router.push(`/article/${article.id}`)"
          >
            <div class="article-cover" v-if="article.cover">
              <img :src="article.cover" :alt="article.title" />
            </div>
            <div class="article-content">
              <div class="article-meta">
                <el-tag size="small" effect="plain">{{ article.subjectName || '未分类' }}</el-tag>
                <span class="date">{{ formatDate(article.createdAt) }}</span>
              </div>
              <h3 class="article-title">{{ article.title }}</h3>
              <p class="article-summary">{{ article.summary || '暂无简介' }}</p>
              <div class="article-footer">
                <div class="author">
                  <el-avatar :size="24" :src="article.authorAvatar || defaultAvatar" />
                  <span>{{ article.authorName }}</span>
                </div>
                <div class="stats">
                  <span><el-icon><View /></el-icon> {{ article.viewCount || 0 }}</span>
                  <span><el-icon><Star /></el-icon> {{ article.likeCount || 0 }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div v-else class="empty-state">
          <el-empty description="暂无相关文章" />
        </div>
        
        <div class="pagination-container" v-if="total > pageSize">
          <el-pagination
            background
            layout="prev, pager, next"
            :total="total"
            :page-size="pageSize"
            v-model:current-page="currentPage"
            @current-change="handlePageChange"
          />
        </div>
      </main>

      <!-- Right Sidebar - Hot & Recommended -->
      <aside class="right-sidebar">
        <div class="glass-card widget">
          <h3 class="widget-title">🔥 热门文章</h3>
          <ul class="hot-list">
            <li 
              v-for="(article, index) in hotArticles" 
              :key="article.id"
              class="hot-item"
              @click="router.push(`/article/${article.id}`)"
            >
              <span class="rank" :class="`rank-${index + 1}`">{{ index + 1 }}</span>
              <span class="hot-title">{{ article.title }}</span>
            </li>
          </ul>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { articleApi, subjectApi } from '@/api'
import type { Article, Subject } from '@/types'
import { 
  Reading, Search, CaretBottom, Collection, ArrowRight, 
  View, Star
} from '@element-plus/icons-vue'
import dayjs from 'dayjs'

const router = useRouter()
const userStore = useUserStore()
const defaultAvatar = 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'

// State
const searchQuery = ref('')
const subjects = ref<Subject[]>([])
const currentSubjectId = ref<number | null>(null)
const articles = ref<Article[]>([])
const hotArticles = ref<Article[]>([])
const loading = ref(false)
const sortBy = ref('latest')

// Pagination
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

// Computed
const currentSubjectName = computed(() => {
  if (!currentSubjectId.value) return '全部推荐'
  const subject = subjects.value.find(s => s.id === currentSubjectId.value)
  return subject ? subject.name : '未知分类'
})

// Methods
const formatDate = (date: string) => {
  return dayjs(date).format('YYYY-MM-DD')
}

const loadSubjects = async () => {
  try {
    const res = await subjectApi.getActiveSubjects()
    if (res.code === 200) {
      subjects.value = res.data
    }
  } catch (error) {
    console.error('Failed to load subjects', error)
  }
}

const loadArticles = async () => {
  loading.value = true
  try {
    const query = {
      subjectId: currentSubjectId.value || undefined,
      keyword: searchQuery.value || undefined,
      // Backend handles sorting logic if needed, or we just rely on default
    }
    const res = await articleApi.getArticles(currentPage.value, pageSize.value, query)
    if (res.code === 200) {
      articles.value = res.data.records
      total.value = res.data.total
    }
  } catch (error) {
    console.error('Failed to load articles', error)
  } finally {
    loading.value = false
  }
}

const loadHotArticles = async () => {
  try {
    const res = await articleApi.getHotArticles(5)
    if (res.code === 200) {
      hotArticles.value = res.data
    }
  } catch (error) {
    console.error('Failed to load hot articles', error)
  }
}

const handleSubjectSelect = (id: number | null) => {
  currentSubjectId.value = id
  currentPage.value = 1
  loadArticles()
}

const handleSearch = () => {
  currentPage.value = 1
  loadArticles()
}

const handleSortChange = () => {
  // Logic to sort articles (if backend supported sort param)
  // For now just reload
  loadArticles()
}

const handlePageChange = (page: number) => {
  currentPage.value = page
  loadArticles()
}

const handleCommand = (command: string) => {
  if (command === 'logout') {
    userStore.logout()
    router.push('/login')
  } else if (command === 'profile') {
    router.push('/profile')
  }
}

// Lifecycle
onMounted(() => {
  loadSubjects()
  loadArticles()
  loadHotArticles()
})
</script>

<style scoped>
.home-container {
  max-width: 1440px;
  margin: 0 auto;
  padding: 20px;
  min-height: 100vh;
}

/* Navbar */
.navbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 32px;
  margin-bottom: 24px;
  height: 72px;
  position: sticky;
  top: 20px;
  z-index: 100;
  background: var(--color-bg-glass);
  backdrop-filter: blur(var(--blur-lg));
  -webkit-backdrop-filter: blur(var(--blur-lg));
  border: 1px solid var(--color-border);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-lg);
  transition: all 0.3s ease;
}

/* Dark Theme Navbar */
:root.dark .navbar {
  background: rgba(30, 30, 50, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.1);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);
}

.nav-brand {
  display: flex;
  align-items: center;
  gap: 12px;
}

.brand-text {
  font-size: 20px;
  font-weight: 700;
  background: linear-gradient(135deg, var(--color-primary) 0%, var(--color-secondary) 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.nav-search {
  flex: 1;
  max-width: 400px;
  margin: 0 40px;
}

.user-profile {
  display: flex;
  align-items: center;
  gap: 12px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 20px;
  transition: background 0.2s;
}

.user-profile:hover {
  background: var(--color-bg-glass-dark);
}

/* Dark Theme User Profile Hover */
:root.dark .user-profile:hover {
  background: rgba(255, 255, 255, 0.1);
}

.username {
  font-weight: 600;
  color: var(--color-text-primary);
}

/* Layout */
.main-content {
  display: grid;
  grid-template-columns: 260px 1fr 300px;
  gap: 24px;
  align-items: start;
}

/* Sidebar */
.sidebar {
  padding: 20px;
  position: sticky;
  top: 116px;
}

.sidebar-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 20px;
  color: var(--color-text-primary);
  font-size: 18px;
}

.subject-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.subject-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.2s;
  color: var(--color-text-secondary);
}

.subject-item:hover {
  background: rgba(99, 102, 241, 0.05);
  color: var(--color-primary);
}

.subject-item.active {
  background: linear-gradient(135deg, var(--color-primary) 0%, var(--color-primary-dark) 100%);
  color: white;
  box-shadow: var(--shadow-md);
}

/* Feed Section */
.feed-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.feed-header h2 {
  font-size: 24px;
}

.article-grid {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.article-card {
  padding: 24px;
  cursor: pointer;
  display: flex;
  gap: 24px;
  background: var(--color-bg-glass);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-lg);
  transition: all 0.3s ease;
}

/* Dark Theme Article Card */
:root.dark .article-card {
  background: rgba(30, 30, 50, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.1);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);
}

.article-cover {
  width: 200px;
  height: 140px;
  border-radius: 12px;
  overflow: hidden;
  flex-shrink: 0;
}

.article-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s;
}

.article-card:hover .article-cover img {
  transform: scale(1.05);
}

.article-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-xl);
  border-color: var(--color-border-dark);
}

/* Dark Theme Article Card Hover */
:root.dark .article-card:hover {
  background: rgba(30, 30, 50, 0.85);
  border-color: rgba(99, 102, 241, 0.3);
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.4);
}

.article-content {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.article-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.date {
  font-size: 12px;
  color: var(--color-text-muted);
}

.article-title {
  font-size: 20px;
  margin-bottom: 8px;
  transition: color 0.2s;
  color: var(--color-text-primary);
}

.article-card:hover .article-title {
  color: var(--color-primary);
}

.article-summary {
  color: var(--color-text-secondary);
  font-size: 14px;
  line-height: 1.5;
  margin-bottom: 16px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.article-footer {
  margin-top: auto;
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
  color: var(--color-text-secondary);
}

.author {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--color-text-secondary);
}

.stats {
  display: flex;
  gap: 16px;
  color: var(--color-text-secondary);
}

.stats span {
  display: flex;
  align-items: center;
  gap: 4px;
}

/* Right Sidebar */
.right-sidebar {
  position: sticky;
  top: 116px;
}

.widget {
  padding: 24px;
}

.widget-title {
  margin-bottom: 20px;
  font-size: 18px;
}

.hot-list {
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.hot-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  cursor: pointer;
  transition: transform 0.2s;
}

.hot-item:hover {
  transform: translateX(4px);
}

.rank {
  font-weight: 700;
  font-size: 16px;
  color: var(--color-text-muted);
  width: 20px;
}

.rank-1 { color: #FF4757; }
.rank-2 { color: #FFA502; }
.rank-3 { color: #2ED573; }

.hot-title {
  font-size: 14px;
  color: var(--color-text-primary);
  line-height: 1.4;
  font-weight: 500;
}

.hot-item:hover .hot-title {
  color: var(--color-primary);
}

/* Responsive */
@media (max-width: 1200px) {
  .main-content {
    grid-template-columns: 240px 1fr;
  }
  .right-sidebar {
    display: none;
  }
}

@media (max-width: 900px) {
  .main-content {
    grid-template-columns: 1fr;
  }
  .sidebar {
    display: none;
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