<template>
  <FrontendLayout ref="layoutRef">
    <div class="frontend-home-container">
      <!-- Articles Section -->
      <section v-if="activeTab === 'articles'" class="content-section">
        <div class="section-header">
          <h2>{{ selectedSubjectName }}</h2>
          <div class="filter-options">
            <el-radio-group v-model="sortBy" size="small" @change="handleSortChange">
              <el-radio-button label="latest">最新</el-radio-button>
              <el-radio-button label="hot">最热</el-radio-button>
            </el-radio-group>
          </div>
        </div>

        <div v-if="articlesLoading" class="loading-state">
          <el-skeleton :rows="3" animated />
          <el-skeleton :rows="3" animated style="margin-top: 20px" />
        </div>

        <div v-else-if="articles.length > 0" class="grid-container">
          <div 
            v-for="article in articles" 
            :key="article.id" 
            class="grid-item glass-card glass-card-hover"
            @click="handleArticleClick(article.id)"
          >
            <div class="item-cover">
              <img v-if="article.coverUrl" :src="article.coverUrl" :alt="article.title" loading="lazy" />
              <div v-else class="cover-placeholder">
                <el-icon :size="32"><Reading /></el-icon>
              </div>
            </div>
            <div class="item-content">
              <div class="item-meta">
                <el-tag size="small" effect="plain">{{ article.subjectName }}</el-tag>
                <span class="date">{{ formatDate(article.createdAt) }}</span>
              </div>
              <h3 class="item-title">{{ article.title }}</h3>
              <p class="item-summary">{{ article.summary }}</p>
              <div class="item-footer">
                <div class="author">
                  <el-avatar :size="24" :src="defaultAvatar" />
                  <span>{{ article.authorName }}</span>
                </div>
                <div class="stats">
                  <span><el-icon><View /></el-icon>{{ article.viewCount }}</span>
                  <span v-if="article.likeCount"><el-icon><Star /></el-icon>{{ article.likeCount }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div v-else class="empty-state">
          <el-empty description="暂无相关文章" />
        </div>

        <div v-if="articleTotal > pageSize" class="pagination">
          <el-pagination
            background
            layout="prev, pager, next"
            :total="articleTotal"
            :page-size="pageSize"
            v-model:current-page="currentPage"
            @current-change="loadArticles"
          />
        </div>
      </section>

      <!-- Videos Section -->
      <section v-else-if="activeTab === 'videos'" class="content-section">
        <div class="section-header">
          <h2>{{ selectedSubjectName }}</h2>
        </div>

        <div v-if="videosLoading" class="loading-state">
          <el-skeleton :rows="3" animated />
          <el-skeleton :rows="3" animated style="margin-top: 20px" />
        </div>

        <div v-else-if="videos.length > 0" class="grid-container">
          <div 
            v-for="video in videos" 
            :key="video.id" 
            class="grid-item glass-card glass-card-hover video-card"
            @click="handleVideoClick(video.id)"
          >
            <div class="video-cover">
              <img :src="video.coverUrl" :alt="video.title" loading="lazy" />
              <div class="play-button">
                <el-icon><VideoPlay /></el-icon>
              </div>
              <div class="duration">{{ formatDuration(video.duration) }}</div>
            </div>
            <div class="item-content">
              <div class="item-meta">
                <el-tag size="small" effect="plain">{{ video.subjectName }}</el-tag>
              </div>
              <h3 class="item-title">{{ video.title }}</h3>
              <p class="item-summary">{{ video.description }}</p>
              <div class="item-footer">
                <div class="author">
                  <el-avatar :size="24" :src="defaultAvatar" />
                  <span>{{ video.uploaderName }}</span>
                </div>
                <span class="views"><el-icon><View /></el-icon>{{ video.viewCount }}</span>
              </div>
            </div>
          </div>
        </div>

        <div v-else class="empty-state">
          <el-empty description="暂无相关视频" />
        </div>

        <div v-if="videoTotal > pageSize" class="pagination">
          <el-pagination
            background
            layout="prev, pager, next"
            :total="videoTotal"
            :page-size="pageSize"
            v-model:current-page="currentVideoPage"
            @current-change="loadVideos"
          />
        </div>
      </section>

      <!-- AI Chat Section (v-show 保持组件状态，不随 tab 切换销毁) -->
      <section v-show="activeTab === 'ai-chat'" class="ai-chat-section">
        <AiChat />
      </section>

      <!-- Courses Section -->
      <section v-if="activeTab === 'courses'" class="content-section">
        <div class="section-header">
          <h2>{{ selectedSubjectName }}</h2>
        </div>

        <div v-if="coursesLoading" class="loading-state">
          <el-skeleton :rows="3" animated />
          <el-skeleton :rows="3" animated style="margin-top: 20px" />
        </div>

        <div v-else-if="courses.length > 0" class="grid-container">
          <div
            v-for="course in courses"
            :key="course.id"
            class="grid-item glass-card glass-card-hover course-card"
            @click="handleCourseClick(course.id)"
          >
            <div class="video-cover">
              <img v-if="course.coverImage" :src="course.coverImage" :alt="course.courseName" loading="lazy" />
              <div v-else class="cover-placeholder">
                <el-icon :size="32"><Reading /></el-icon>
              </div>
              <div class="duration" v-if="course.episodeCount">{{ course.episodeCount }} 集</div>
            </div>
            <div class="item-content">
              <div class="item-meta">
                <el-tag size="small" effect="plain">{{ course.subject }}</el-tag>
              </div>
              <h3 class="item-title">{{ course.courseName }}</h3>
              <p class="item-summary">{{ course.description || '暂无描述' }}</p>
              <div class="item-footer">
                <div class="author">
                  <el-avatar :size="24" :src="defaultAvatar" />
                  <span>{{ course.teacherName }}</span>
                </div>
                <span class="views" v-if="course.totalDuration">
                  <el-icon><Clock /></el-icon>{{ formatCourseDuration(course.totalDuration) }}
                </span>
              </div>
            </div>
          </div>
        </div>

        <div v-else class="empty-state">
          <el-empty description="暂无相关课程" />
        </div>

        <div v-if="courseTotal > pageSize" class="pagination">
          <el-pagination
            background
            layout="prev, pager, next"
            :total="courseTotal"
            :page-size="pageSize"
            v-model:current-page="currentCoursePage"
            @current-change="loadCourses"
          />
        </div>
      </section>
    </div>
  </FrontendLayout>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import FrontendLayout from '@/components/FrontendLayout.vue'
import AiChat from '@/views/AiChat.vue'
import { articleApi, videoApi, courseApi } from '@/api'
import type { Article, Video, Course } from '@/types'
import { View, Star, VideoPlay, Reading, Clock } from '@element-plus/icons-vue'
import dayjs from 'dayjs'

const router = useRouter()
const layoutRef = ref()
const defaultAvatar = 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'

// State
const articles = ref<Article[]>([])
const videos = ref<Video[]>([])
const courses = ref<Course[]>([])
const articlesLoading = ref(false)
const videosLoading = ref(false)
const coursesLoading = ref(false)
const sortBy = ref('latest')

// Pagination
const currentPage = ref(1)
const currentVideoPage = ref(1)
const currentCoursePage = ref(1)
const pageSize = ref(12)
const articleTotal = ref(0)
const videoTotal = ref(0)
const courseTotal = ref(0)

// Computed
const activeTab = computed(() => layoutRef.value?.activeTab || 'courses')
const selectedSubjectId = computed(() => layoutRef.value?.selectedSubjectId)
const searchQuery = computed(() => layoutRef.value?.searchQuery)
const subjects = computed(() => layoutRef.value?.subjects || [])

const selectedSubjectName = computed(() => {
  if (selectedSubjectId.value === null) return '全部推荐'
  
  // 从FrontendLayout获取的subjects列表中查找当前选中的学科
  const subject = subjects.value.find((s: any) => s.id === selectedSubjectId.value)
  return subject?.subjectName || '已选择学科'
})

// Methods
const formatDate = (date: string) => {
  return dayjs(date).format('YYYY-MM-DD')
}

const formatDuration = (seconds: number) => {
  const mins = Math.floor(seconds / 60)
  const secs = seconds % 60
  return `${mins}:${secs.toString().padStart(2, '0')}`
}

const loadArticles = async () => {
  articlesLoading.value = true
  try {
    const res = await articleApi.getArticles({
      current: currentPage.value,
      size: pageSize.value,
      subjectId: selectedSubjectId.value || undefined,
      keyword: searchQuery.value || undefined,
      status: 'PUBLISHED'
    })
    articles.value = res.data.records
    articleTotal.value = res.data.total
  } catch (error) {
    console.error('Failed to load articles', error)
  } finally {
    articlesLoading.value = false
  }
}

const loadVideos = async () => {
  videosLoading.value = true
  try {
    const res = await videoApi.getVideos({
      current: currentVideoPage.value,
      size: pageSize.value,
      subjectId: selectedSubjectId.value || undefined,
      keyword: searchQuery.value || undefined
    })
    videos.value = res.data.records
    videoTotal.value = res.data.total
  } catch (error) {
    console.error('Failed to load videos', error)
  } finally {
    videosLoading.value = false
  }
}

const handleSortChange = () => {
  currentPage.value = 1
  loadArticles()
}

// 点击文章卡片 - 直接跳转，后端已有Redis缓存加速
const handleArticleClick = (articleId: number) => {
  router.push(`/article/${articleId}`)
}

// 点击视频卡片 - 直接跳转，后端已有Redis缓存加速
const handleVideoClick = (videoId: number) => {
  router.push(`/videos/${videoId}`)
}

const loadCourses = async () => {
  coursesLoading.value = true
  try {
    const selectedSubject = subjects.value.find((s: any) => s.id === selectedSubjectId.value)
    const res = await courseApi.getCourses({
      pageNum: currentCoursePage.value,
      pageSize: pageSize.value,
      subject: selectedSubject?.subjectName || undefined,
      keyword: searchQuery.value || undefined,
      status: 'PUBLISHED' as any
    })
    courses.value = res.data.records
    courseTotal.value = res.data.total
  } catch (error) {
    console.error('Failed to load courses', error)
  } finally {
    coursesLoading.value = false
  }
}

const handleCourseClick = (courseId: number) => {
  router.push(`/course/${courseId}`)
}

const formatCourseDuration = (seconds: number) => {
  const h = Math.floor(seconds / 3600)
  const m = Math.floor((seconds % 3600) / 60)
  return h > 0 ? `${h}小时${m}分钟` : `${m}分钟`
}

// Watchers
watch(activeTab, () => {
  if (activeTab.value === 'articles') {
    loadArticles()
  } else if (activeTab.value === 'videos') {
    loadVideos()
  } else if (activeTab.value === 'courses') {
    loadCourses()
  }
})

watch([selectedSubjectId, searchQuery], () => {
  currentPage.value = 1
  currentVideoPage.value = 1
  currentCoursePage.value = 1
  if (activeTab.value === 'articles') {
    loadArticles()
  } else if (activeTab.value === 'videos') {
    loadVideos()
  } else if (activeTab.value === 'courses') {
    loadCourses()
  }
})

// Lifecycle
onMounted(() => {
  if (activeTab.value === 'articles') {
    loadArticles()
  } else if (activeTab.value === 'videos') {
    loadVideos()
  } else {
    loadCourses()
  }
})
</script>

<style scoped>
.frontend-home-container {
  width: 100%;
}

.ai-chat-section {
  height: calc(100vh - 57px);
  overflow: hidden;
}

.content-section {
  animation: fadeIn 0.3s;
}

@keyframes fadeIn {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 28px;
}

.section-header h2 {
  font-size: 28px;
  color: var(--color-text-primary);
  margin: 0;
}

.filter-options {
  flex-shrink: 0;
}

/* Grid Container */
.grid-container {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 20px;
  margin-bottom: 32px;
}

.grid-item {
  display: flex;
  flex-direction: column;
  background: var(--color-bg-glass);
  backdrop-filter: blur(var(--blur-lg));
  -webkit-backdrop-filter: blur(var(--blur-lg));
  border: 1px solid var(--color-border);
  border-radius: var(--radius-xl);
  overflow: hidden;
  cursor: pointer;
  transition: all 0.3s ease;
  height: 100%;
  box-shadow: var(--shadow-lg);
}

/* Light Theme Grid Item */
:root.light .grid-item {
  background: rgba(255, 255, 255, 0.8);
  border: 1px solid rgba(99, 102, 241, 0.1);
  box-shadow: 0 4px 16px rgba(99, 102, 241, 0.1);
}

/* Dark Theme Grid Item */
:root.dark .grid-item {
  background: rgba(30, 30, 50, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.1);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);
}

.grid-item:hover {
  border-color: var(--color-border-dark);
  background: var(--color-bg-glass-dark);
  transform: translateY(-4px);
  box-shadow: var(--shadow-xl);
}

/* Light Theme Grid Item Hover */
:root.light .grid-item:hover {
  border-color: rgba(99, 102, 241, 0.3);
  background: rgba(255, 255, 255, 0.9);
  box-shadow: 0 12px 40px rgba(99, 102, 241, 0.15);
}

/* Dark Theme Grid Item Hover */
:root.dark .grid-item:hover {
  border-color: rgba(99, 102, 241, 0.3);
  background: rgba(30, 30, 50, 0.85);
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.4);
}

/* Item Cover */
.item-cover,
.video-cover {
  width: 100%;
  height: 200px;
  overflow: hidden;
  background: rgba(0, 0, 0, 0.5);
  position: relative;
}

.item-cover img,
.video-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s;
}

.grid-item:hover .item-cover img,
.grid-item:hover .video-cover img {
  transform: scale(1.05);
}

.cover-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #6366F1 0%, #8B5CF6 100%);
  color: rgba(255, 255, 255, 0.5);
}

/* Video specific styles */
.play-button {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 60px;
  height: 60px;
  background: rgba(255, 255, 255, 0.9);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  opacity: 0;
  transition: opacity 0.3s;
}

.video-card:hover .play-button {
  opacity: 1;
}

.duration {
  position: absolute;
  bottom: 8px;
  right: 8px;
  background: rgba(0, 0, 0, 0.7);
  color: #FFFFFF;
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 600;
}

/* Item Content */
.item-content {
  flex: 1;
  padding: 16px;
  display: flex;
  flex-direction: column;
}

.item-meta {
  display: flex;
  gap: 8px;
  align-items: center;
  margin-bottom: 8px;
  font-size: 12px;
}

.date {
  color: var(--color-text-muted);
}

.item-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0 0 8px 0;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.item-summary {
  font-size: 13px;
  color: var(--color-text-secondary);
  margin: 0 0 12px 0;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  flex: 1;
}

.item-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: auto;
  padding-top: 12px;
  border-top: 1px solid var(--color-border);
  font-size: 12px;
}

.author {
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--color-text-secondary);
}

.stats {
  display: flex;
  gap: 12px;
  color: var(--color-text-muted);
}

.stats span {
  display: flex;
  align-items: center;
  gap: 4px;
}

.views {
  color: var(--color-text-muted);
  display: flex;
  align-items: center;
  gap: 4px;
}

/* Loading & Empty States */
.loading-state {
  margin: 32px 0;
}

.empty-state {
  padding: 60px 20px;
  text-align: center;
}

/* Pagination */
.pagination {
  display: flex;
  justify-content: center;
  margin-top: 32px;
  padding-top: 32px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

/* Responsive */
@media (max-width: 1200px) {
  .grid-container {
    grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
    gap: 16px;
  }

  .section-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }

  .section-header h2 {
    font-size: 24px;
  }
}

@media (max-width: 768px) {
  .grid-container {
    grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
    gap: 12px;
  }

  .item-cover,
  .video-cover {
    height: 120px;
  }

  .item-content {
    padding: 12px;
  }

  .item-title {
    font-size: 14px;
  }

  .item-summary {
    display: none;
  }

  .item-footer {
    flex-direction: column;
    gap: 8px;
  }

  .stats {
    gap: 8px;
    width: 100%;
    justify-content: space-between;
  }
}
</style>
