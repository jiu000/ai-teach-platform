<template>
  <MainLayout>
    <div class="page-container">
      <div class="glass-container">
        <!-- Header Section -->
        <div class="page-header">
          <div class="header-content">
            <h1 class="page-title">视频教程</h1>
            <p class="page-subtitle">探索高质量的教学视频资源</p>
          </div>
          <div class="header-actions">
            <el-button type="primary" class="glass-button" @click="$router.push('/videos/upload')">
              <el-icon><Upload /></el-icon> 发布视频
            </el-button>
            <el-input
              v-model="query.keyword"
              placeholder="搜索视频..."
              prefix-icon="Search"
              clearable
              class="search-input glass-input"
              @keyup.enter="handleSearch"
              @clear="handleSearch"
            />
          </div>
        </div>

        <div class="main-content-wrapper">
          <!-- Left Content: Video List -->
          <div class="video-list-section">
            <!-- Filter Section -->
            <div class="filter-section">
              <div class="filter-group">
                <span class="filter-label">学科分类:</span>
                <div class="filter-options">
                  <el-tag
                    :class="{ active: !query.subjectId }"
                    class="filter-tag glass-tag"
                    @click="handleSubjectChange(undefined)"
                  >
                    全部
                  </el-tag>
                  <el-tag
                    v-for="subject in subjects"
                    :key="subject.id"
                    :class="{ active: query.subjectId === subject.id }"
                    class="filter-tag glass-tag"
                    @click="handleSubjectChange(subject.id)"
                  >
                    {{ subject.subjectName }}
                  </el-tag>
                </div>
              </div>
            </div>

            <!-- Tabs -->
            <el-tabs v-model="activeTab" class="custom-tabs" @tab-click="handleTabClick">
              <el-tab-pane label="最新发布" name="latest"></el-tab-pane>
              <el-tab-pane label="观看历史" name="history"></el-tab-pane>
            </el-tabs>

            <!-- Content Section -->
            <div v-loading="loading" class="content-section">
              <div v-if="videos.length > 0" class="video-grid">
                <div
                  v-for="video in videos"
                  :key="video.id"
                  class="video-card glass-card hover-effect"
                  @click="viewVideo(video.id)"
                >
                  <div class="video-cover-wrapper">
                    <el-image :src="video.coverUrl || defaultCover" fit="cover" class="video-cover" lazy>
                      <template #error>
                        <div class="image-slot">
                          <el-icon><VideoCamera /></el-icon>
                        </div>
                      </template>
                    </el-image>
                    <div class="video-duration" v-if="video.duration">
                      {{ formatDuration(video.duration) }}
                    </div>
                    <div class="play-overlay">
                      <el-icon><VideoPlay /></el-icon>
                    </div>
                  </div>
                  
                  <div class="video-info">
                    <h3 class="video-title" :title="video.title">{{ video.title }}</h3>
                    <div class="video-meta">
                      <span class="meta-item">
                        <el-icon><User /></el-icon>
                        {{ video.uploaderName }}
                      </span>
                      <span class="meta-item">
                        <el-icon><View /></el-icon>
                        {{ video.viewCount }}
                      </span>
                    </div>
                    <div class="video-footer">
                      <span class="video-date">{{ formatDate(video.createdAt) }}</span>
                      <el-tag size="small" effect="plain" class="subject-tag">{{ video.subjectName }}</el-tag>
                    </div>
                  </div>
                </div>
              </div>
              
              <el-empty v-else description="暂无相关视频" class="glass-empty" />
            </div>

            <!-- Pagination -->
            <div class="pagination-wrapper" v-if="total > 0 && activeTab !== 'history'">
              <el-pagination
                v-model:current-page="pagination.current"
                v-model:page-size="pagination.size"
                :total="total"
                :page-sizes="[12, 24, 36, 48]"
                layout="total, sizes, prev, pager, next, jumper"
                @size-change="handleSizeChange"
                @current-change="handleCurrentChange"
                background
              />
            </div>
             <!-- History Pagination -->
            <div class="pagination-wrapper" v-if="activeTab === 'history' && total > 0">
               <el-pagination
                v-model:current-page="historyPagination.current"
                v-model:page-size="historyPagination.size"
                :total="total"
                layout="prev, pager, next"
                @current-change="handleHistoryPageChange"
                background
              />
            </div>
          </div>

          <!-- Right Sidebar: Hot Rank -->
          <div class="sidebar-section">
            <div class="hot-rank-card glass-card">
              <h3 class="rank-title">
                <el-icon><Trophy /></el-icon> 热门榜单
              </h3>
              <div v-loading="hotLoading" class="rank-list">
                <div 
                  v-for="(video, index) in hotVideos" 
                  :key="video.id" 
                  class="rank-item"
                  @click="viewVideo(video.id)"
                >
                  <div class="rank-number" :class="{'top-3': index < 3}">{{ index + 1 }}</div>
                  <div class="rank-info">
                    <div class="rank-video-title" :title="video.title">{{ video.title }}</div>
                    <div class="rank-video-meta">{{ video.viewCount }} 次播放</div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </MainLayout>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Search, VideoCamera, VideoPlay, User, View, Trophy, Upload } from '@element-plus/icons-vue'
import MainLayout from '@/components/MainLayout.vue'
import { videoApi } from '@/api/video'
import { subjectApi } from '@/api/subject'
import type { Video, VideoQuery, Subject } from '@/types'
import { formatDate } from '@/utils/date' 

const router = useRouter()
const loading = ref(false)
const hotLoading = ref(false)
const videos = ref<Video[]>([])
const hotVideos = ref<Video[]>([])
const subjects = ref<Subject[]>([])
const total = ref(0)
const activeTab = ref('latest')
const defaultCover = 'https://via.placeholder.com/300x170?text=No+Cover'

const pagination = reactive({
  current: 1,
  size: 12
})

const historyPagination = reactive({
  current: 1,
  size: 10
})

const query = reactive<VideoQuery>({
  keyword: '',
  subjectId: undefined
})

const formatDuration = (seconds: number) => {
  const h = Math.floor(seconds / 3600)
  const m = Math.floor((seconds % 3600) / 60)
  const s = seconds % 60
  if (h > 0) {
    return `${h}:${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}`
  }
  return `${m}:${s.toString().padStart(2, '0')}`
}

const fetchSubjects = async () => {
  try {
    const res = await subjectApi.getActiveSubjects()
    if (res.code === 200) {
      subjects.value = res.data
    }
  } catch (error) {
    console.error('Failed to fetch subjects', error)
  }
}

const fetchVideos = async () => {
  loading.value = true
  try {
    const res = await videoApi.getVideos({
      ...query,
      current: pagination.current,
      size: pagination.size
    })
    if (res.code === 200) {
      videos.value = res.data.records
      total.value = res.data.total
    }
  } catch (error) {
    console.error('Failed to fetch videos', error)
  } finally {
    loading.value = false
  }
}

const fetchHistory = async () => {
  loading.value = true
  try {
    const res = await videoApi.getUserWatchHistory({
      current: historyPagination.current,
      size: historyPagination.size
    })
    if (res.code === 200) {
      videos.value = res.data.records
      total.value = res.data.total
    }
  } catch (error) {
    console.error('Failed to fetch history', error)
  } finally {
    loading.value = false
  }
}

const fetchHotVideos = async () => {
  hotLoading.value = true
  try {
    const res = await videoApi.getHotVideos(10)
    if (res.code === 200) {
      hotVideos.value = res.data
    }
  } catch (error) {
    console.error('Failed to fetch hot videos', error)
  } finally {
    hotLoading.value = false
  }
}

const handleSearch = () => {
  pagination.current = 1
  if (activeTab.value === 'history') {
     activeTab.value = 'latest'
  }
  fetchVideos()
}

const handleSubjectChange = (subjectId: number | undefined) => {
  query.subjectId = subjectId
  pagination.current = 1
  if (activeTab.value === 'history') {
     activeTab.value = 'latest'
  }
  fetchVideos()
}

const handleSizeChange = (val: number) => {
  pagination.size = val
  fetchVideos()
}

const handleCurrentChange = (val: number) => {
  pagination.current = val
  fetchVideos()
}

const handleHistoryPageChange = (val: number) => {
  historyPagination.current = val
  fetchHistory()
}

const handleTabClick = () => {
  if (activeTab.value === 'latest') {
    pagination.current = 1
    fetchVideos()
  } else if (activeTab.value === 'history') {
    historyPagination.current = 1
    fetchHistory()
  }
}

const viewVideo = (id: number) => {
  router.push(`/videos/${id}`)
}

onMounted(() => {
  fetchSubjects()
  fetchVideos()
  fetchHotVideos()
})
</script>

<style scoped>
.page-container {
  min-height: 100vh;
  padding: 2rem;
  background: transparent;
}

.glass-container {
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(20px);
  border-radius: 24px;
  border: 1px solid rgba(255, 255, 255, 0.5);
  padding: 2rem;
  box-shadow: 0 8px 32px rgba(31, 38, 135, 0.1);
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 2rem;
  flex-wrap: wrap;
  gap: 1rem;
}

.page-title {
  font-size: 2rem;
  font-weight: 700;
  color: #1a1a1a;
  margin: 0;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.page-subtitle {
  color: #64748b;
  margin-top: 0.5rem;
}

.search-input {
  width: 300px;
}

/* Glass Inputs */
:deep(.glass-input .el-input__wrapper) {
  background: rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(4px);
  border: 1px solid rgba(255, 255, 255, 0.3);
  box-shadow: none;
  border-radius: 12px;
}

:deep(.glass-input .el-input__wrapper.is-focus) {
  background: rgba(255, 255, 255, 0.8);
  border-color: #667eea;
  box-shadow: 0 0 0 1px #667eea;
}

/* Layout Wrapper */
.main-content-wrapper {
  display: flex;
  gap: 2rem;
}

.video-list-section {
  flex: 1;
}

.sidebar-section {
  width: 300px;
  flex-shrink: 0;
}

/* Filter Section */
.filter-section {
  margin-bottom: 1.5rem;
}

.filter-group {
  display: flex;
  align-items: center;
  gap: 1rem;
  flex-wrap: wrap;
}

.filter-label {
  font-weight: 600;
  color: #475569;
}

.filter-options {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
}

.filter-tag {
  cursor: pointer;
  border: none;
  transition: all 0.3s ease;
  padding: 0.5rem 1rem;
  height: auto;
}

.filter-tag.glass-tag {
  background: rgba(255, 255, 255, 0.5);
  border: 1px solid rgba(255, 255, 255, 0.3);
  color: #64748b;
}

.filter-tag.active {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3);
}

.filter-tag:hover:not(.active) {
  background: rgba(255, 255, 255, 0.8);
  transform: translateY(-1px);
}

/* Tabs */
.custom-tabs {
  margin-bottom: 1.5rem;
}

/* Video Grid */
.video-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 1.5rem;
  margin-bottom: 2rem;
}

.video-card {
  background: var(--color-bg-glass);
  border-radius: var(--radius-xl);
  overflow: hidden;
  transition: all 0.3s ease;
  cursor: pointer;
  border: 1px solid var(--color-border);
  display: flex;
  flex-direction: column;
  box-shadow: var(--shadow-lg);
}

/* Light Theme Video Card */
:root.light .video-card {
  background: rgba(255, 255, 255, 0.8);
  border: 1px solid rgba(99, 102, 241, 0.1);
  box-shadow: 0 4px 16px rgba(99, 102, 241, 0.1);
}

/* Dark Theme Video Card */
:root.dark .video-card {
  background: rgba(30, 30, 50, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.1);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);
}

.video-card:hover {
  transform: translateY(-5px);
  box-shadow: var(--shadow-xl);
  background: var(--color-bg-glass-dark);
  border-color: var(--color-border-dark);
}

/* Light Theme Video Card Hover */
:root.light .video-card:hover {
  background: rgba(255, 255, 255, 0.9);
  border-color: rgba(99, 102, 241, 0.3);
  box-shadow: 0 12px 40px rgba(99, 102, 241, 0.15);
}

/* Dark Theme Video Card Hover */
:root.dark .video-card:hover {
  background: rgba(30, 30, 50, 0.85);
  border-color: rgba(99, 102, 241, 0.3);
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.4);
}

.video-cover-wrapper {
  position: relative;
  aspect-ratio: 16/9;
  overflow: hidden;
}

.video-cover {
  width: 100%;
  height: 100%;
  transition: transform 0.5s ease;
}

.video-card:hover .video-cover {
  transform: scale(1.05);
}

.play-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  display: flex;
  justify-content: center;
  align-items: center;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.play-overlay .el-icon {
  font-size: 2rem;
  color: rgba(255, 255, 255, 0.95);
  background: rgba(0, 0, 0, 0.5);
  border-radius: 50%;
  width: 3.5rem;
  height: 3.5rem;
  display: flex;
  justify-content: center;
  align-items: center;
  backdrop-filter: blur(4px);
  border: 1px solid rgba(255, 255, 255, 0.15);
  transition: all 0.3s ease;
}

.video-card:hover .play-overlay .el-icon {
  background: rgba(0, 0, 0, 0.65);
  transform: scale(1.1);
}

.video-card:hover .play-overlay {
  opacity: 1;
}

.video-duration {
  position: absolute;
  bottom: 8px;
  right: 8px;
  background: rgba(0, 0, 0, 0.7);
  color: white;
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 0.75rem;
  font-weight: 500;
}

.video-info {
  padding: 1rem;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.video-title {
  margin: 0 0 0.5rem;
  font-size: 1rem;
  font-weight: 600;
  color: var(--color-text-primary);
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  height: 2.8em;
}

.video-meta {
  display: flex;
  justify-content: space-between;
  color: #64748b;
  font-size: 0.75rem;
  margin-bottom: 0.5rem;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 0.25rem;
}

.video-footer {
  margin-top: auto;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.video-date {
  font-size: 0.75rem;
  color: #94a3b8;
}

.subject-tag {
  border-radius: 8px;
}

.image-slot {
  display: flex;
  justify-content: center;
  align-items: center;
  width: 100%;
  height: 100%;
  background: #f1f5f9;
  color: #cbd5e1;
  font-size: 2rem;
}

/* Pagination */
.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 2rem;
}

/* Sidebar Hot Rank */
.hot-rank-card {
  background: rgba(255, 255, 255, 0.6);
  border-radius: 16px;
  padding: 1.5rem;
  border: 1px solid rgba(255, 255, 255, 0.3);
}

.rank-title {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  margin: 0 0 1.5rem;
  font-size: 1.2rem;
  color: #1e293b;
}

.rank-title .el-icon {
  color: #f59e0b;
}

.rank-list {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.rank-item {
  display: flex;
  gap: 1rem;
  cursor: pointer;
  padding: 0.5rem;
  border-radius: 8px;
  transition: background 0.2s;
}

.rank-item:hover {
  background: rgba(255, 255, 255, 0.5);
}

.rank-number {
  font-size: 1.2rem;
  font-weight: 700;
  color: #94a3b8;
  width: 1.5rem;
  text-align: center;
  line-height: 1.2;
}

.rank-number.top-3 {
  color: #f59e0b;
}

.rank-info {
  flex: 1;
  overflow: hidden;
}

.rank-video-title {
  font-size: 0.9rem;
  color: #334155;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  margin-bottom: 0.25rem;
}

.rank-video-meta {
  font-size: 0.75rem;
  color: #94a3b8;
}

@media (max-width: 900px) {
  .main-content-wrapper {
    flex-direction: column;
  }
  
  .sidebar-section {
    width: 100%;
  }
}
</style>
