<template>
  <div class="teacher-dashboard">
    <!-- 统计卡片 -->
    <el-row :gutter="20" class="stats-row">
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon">
              <el-icon><Document /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-number">{{ stats.articleCount }}</div>
              <div class="stat-label">我的文章</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon">
              <el-icon><VideoPlay /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-number">{{ stats.videoCount }}</div>
              <div class="stat-label">我的视频</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon">
              <el-icon><View /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-number">{{ stats.totalViews }}</div>
              <div class="stat-label">总浏览量</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon">
              <el-icon><Star /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-number">{{ stats.totalLikes }}</div>
              <div class="stat-label">总点赞数</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 快速操作 -->
    <el-row :gutter="20" class="quick-actions-row">
      <el-col :span="12">
        <el-card class="quick-action-card">
          <template #header>
            <div class="card-header">
              <span>快速发布</span>
            </div>
          </template>
          <div class="quick-actions">
            <el-button type="primary" size="large" @click="$router.push('/teacher/article/create')">
              <el-icon><Edit /></el-icon>
              发布文章
            </el-button>
            <el-button type="success" size="large" @click="$router.push('/teacher/video/upload')">
              <el-icon><Upload /></el-icon>
              发布视频
            </el-button>
          </div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card class="quick-action-card">
          <template #header>
            <div class="card-header">
              <span>最近活动</span>
            </div>
          </template>
          <div class="recent-activities">
            <div v-if="recentActivities.length === 0" class="no-activities">
              <el-empty description="暂无最近活动" :image-size="60" />
            </div>
            <div v-else class="activity-list">
              <div v-for="activity in recentActivities" :key="activity.id" class="activity-item">
                <div class="activity-icon">
                  <el-icon :class="activity.type === 'article' ? 'document-icon' : 'video-icon'">
                    <Document v-if="activity.type === 'article'" />
                    <VideoPlay v-else />
                  </el-icon>
                </div>
                <div class="activity-content">
                  <div class="activity-title">{{ activity.title }}</div>
                  <div class="activity-time">{{ formatTime(activity.createdAt) }}</div>
                </div>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 最近内容 -->
    <el-row :gutter="20" class="recent-content-row">
      <el-col :span="12">
        <el-card class="recent-card">
          <template #header>
            <div class="card-header">
              <span>最近文章</span>
              <el-button text type="primary" @click="$router.push('/teacher/articles')">
                查看全部
              </el-button>
            </div>
          </template>
          <div class="recent-list">
            <div v-if="recentArticles.length === 0" class="no-content">
              <el-empty description="暂无文章" :image-size="60" />
            </div>
            <div v-else>
              <div v-for="article in recentArticles" :key="article.id" class="content-item">
                <div class="content-info">
                  <div class="content-title" @click="viewArticle(article.id)">
                    {{ article.title }}
                  </div>
                  <div class="content-meta">
                    <span class="meta-item">
                      <el-icon><View /></el-icon>
                      {{ article.viewCount }}
                    </span>
                    <span class="meta-item">
                      <el-icon><Clock /></el-icon>
                      {{ formatTime(article.createdAt) }}
                    </span>
                  </div>
                </div>
                <div class="content-status">
                  <el-tag :type="getStatusType(article.status)" size="small">
                    {{ getStatusLabel(article.status) }}
                  </el-tag>
                </div>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card class="recent-card">
          <template #header>
            <div class="card-header">
              <span>最近视频</span>
              <el-button text type="primary" @click="$router.push('/teacher/videos')">
                查看全部
              </el-button>
            </div>
          </template>
          <div class="recent-list">
            <div v-if="recentVideos.length === 0" class="no-content">
              <el-empty description="暂无视频" :image-size="60" />
            </div>
            <div v-else>
              <div v-for="video in recentVideos" :key="video.id" class="content-item">
                <div class="content-info">
                  <div class="content-title" @click="viewVideo(video.id)">
                    {{ video.title }}
                  </div>
                  <div class="content-meta">
                    <span class="meta-item">
                      <el-icon><View /></el-icon>
                      {{ video.viewCount }}
                    </span>
                    <span class="meta-item">
                      <el-icon><Clock /></el-icon>
                      {{ formatTime(video.createdAt) }}
                    </span>
                  </div>
                </div>
                <div class="content-status">
                  <el-tag :type="getVideoStatusType(video.status)" size="small">
                    {{ getVideoStatusLabel(video.status) }}
                  </el-tag>
                </div>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { articleApi, videoApi } from '@/api'
import type { Article, Video } from '@/types'
import {
  Document,
  VideoPlay,
  View,
  Star,
  Edit,
  Upload,
  Clock
} from '@element-plus/icons-vue'
import dayjs from 'dayjs'

const router = useRouter()

// 统计数据
const stats = ref({
  articleCount: 0,
  videoCount: 0,
  totalViews: 0,
  totalLikes: 0
})

// 最近活动
const recentActivities = ref<Array<{
  id: number
  title: string
  type: 'article' | 'video'
  createdAt: string
}>>([])

// 最近文章
const recentArticles = ref<Article[]>([])

// 最近视频
const recentVideos = ref<Video[]>([])

// 获取统计数据
const fetchStats = async () => {
  try {
    // 获取文章数量
    const articleRes = await articleApi.getMyArticleCount()
    if (articleRes.code === 200) {
      stats.value.articleCount = articleRes.data
    }

    // 获取视频数量 (需要添加对应的API)
    // const videoRes = await videoApi.getMyVideoCount()
    // if (videoRes.code === 200) {
    //   stats.value.videoCount = videoRes.data
    // }

    // 获取总浏览量 (需要添加对应的API)
    // const viewRes = await articleApi.getMyTotalViews()
    // if (viewRes.code === 200) {
    //   stats.value.totalViews = viewRes.data
    // }

    // 获取总点赞数 (需要添加对应的API)
    // const likeRes = await articleApi.getMyTotalLikes()
    // if (likeRes.code === 200) {
    //   stats.value.totalLikes = likeRes.data
    // }
  } catch (error) {
    ElMessage.error('获取统计数据失败')
  }
}

// 获取最近文章
const fetchRecentArticles = async () => {
  try {
    const res = await articleApi.getMyArticles(1, 5)
    if (res.code === 200) {
      recentArticles.value = res.data.records
    }
  } catch (error) {
    ElMessage.error('获取最近文章失败')
  }
}

// 获取最近视频
const fetchRecentVideos = async () => {
  try {
    // 需要添加对应的API
    // const res = await videoApi.getMyVideos(1, 5)
    // if (res.code === 200) {
    //   recentVideos.value = res.data.records
    // }
  } catch (error) {
    ElMessage.error('获取最近视频失败')
  }
}

// 格式化时间
const formatTime = (time: string) => {
  return dayjs(time).format('MM-DD HH:mm')
}

// 获取文章状态类型
const getStatusType = (status: string) => {
  const types: Record<string, string> = {
    'DRAFT': 'info',
    'PUBLISHED': 'success',
    'OFFLINE': 'warning'
  }
  return types[status] || 'info'
}

// 获取文章状态标签
const getStatusLabel = (status: string) => {
  const labels: Record<string, string> = {
    'DRAFT': '草稿',
    'PUBLISHED': '已发布',
    'OFFLINE': '已下架'
  }
  return labels[status] || status
}

// 获取视频状态类型
const getVideoStatusType = (status: string) => {
  const types: Record<string, string> = {
    'PENDING': 'info',
    'PUBLISHED': 'success',
    'REJECTED': 'danger',
    'ARCHIVED': 'warning'
  }
  return types[status] || 'info'
}

// 获取视频状态标签
const getVideoStatusLabel = (status: string) => {
  const labels: Record<string, string> = {
    'PENDING': '待审核',
    'PUBLISHED': '已发布',
    'REJECTED': '已拒绝',
    'ARCHIVED': '已归档'
  }
  return labels[status] || status
}

// 查看文章详情
const viewArticle = (id: number) => {
  router.push(`/article/${id}`)
}

// 查看视频详情
const viewVideo = (id: number) => {
  router.push(`/videos/${id}`)
}

onMounted(() => {
  fetchStats()
  fetchRecentArticles()
  fetchRecentVideos()
})
</script>

<style scoped>
.teacher-dashboard {
  padding: 0;
}

.stats-row {
  margin-bottom: 20px;
}

.stat-card {
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
}

.stat-content {
  display: flex;
  align-items: center;
  padding: 20px 0;
}

.stat-icon {
  font-size: 48px;
  color: #409eff;
  margin-right: 20px;
}

.stat-info {
  flex: 1;
}

.stat-number {
  font-size: 32px;
  font-weight: bold;
  color: #303133;
  margin-bottom: 8px;
}

.stat-label {
  font-size: 14px;
  color: #909399;
}

.quick-actions-row {
  margin-bottom: 20px;
}

.quick-action-card {
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
}

.quick-actions {
  display: flex;
  gap: 16px;
  padding: 20px 0;
}

.recent-activities {
  min-height: 200px;
}

.no-activities {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 200px;
}

.activity-list {
  padding: 10px 0;
}

.activity-item {
  display: flex;
  align-items: center;
  padding: 12px 0;
  border-bottom: 1px solid #f0f2f5;
}

.activity-item:last-child {
  border-bottom: none;
}

.activity-icon {
  margin-right: 12px;
  font-size: 20px;
}

.document-icon {
  color: #409eff;
}

.video-icon {
  color: #67c23a;
}

.activity-title {
  font-size: 14px;
  color: #303133;
  margin-bottom: 4px;
}

.activity-time {
  font-size: 12px;
  color: #909399;
}

.recent-content-row {
  margin-bottom: 0;
}

.recent-card {
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
}

.recent-list {
  min-height: 300px;
}

.no-content {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 300px;
}

.content-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 0;
  border-bottom: 1px solid #f0f2f5;
}

.content-item:last-child {
  border-bottom: none;
}

.content-info {
  flex: 1;
  margin-right: 16px;
}

.content-title {
  font-size: 14px;
  color: #303133;
  margin-bottom: 8px;
  cursor: pointer;
  transition: color 0.3s;
}

.content-title:hover {
  color: #409eff;
}

.content-meta {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: #909399;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 4px;
}

.content-status {
  flex-shrink: 0;
}

@media (max-width: 768px) {
  .stats-row .el-col {
    margin-bottom: 16px;
  }
  
  .quick-actions {
    flex-direction: column;
  }
  
  .recent-content-row .el-col {
    margin-bottom: 16px;
  }
}
</style>