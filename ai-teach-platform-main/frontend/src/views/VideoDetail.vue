<template>
  <SimpleLayout>
    <div class="page-container">
      <div v-if="loading" class="loading-state">
        <el-skeleton animated />
      </div>
      
      <div v-else-if="video" class="video-content">
        <div class="main-content-wrapper">
          <!-- Left Column: Video Player & Info -->
          <div class="main-column">
            <div class="glass-container main-section">
              <div class="video-player-wrapper">
                <img
                  v-if="showCover && video.coverUrl"
                  :src="video.coverUrl"
                  class="video-cover-overlay"
                  @click="startPlay"
                />
                <video
                  ref="videoPlayer"
                  :src="video.videoUrl"
                  controls
                  class="video-player"
                  @timeupdate="handleTimeUpdate"
                  @loadedmetadata="handleLoadedMetadata"
                  @play="showCover = false"
                >
                  Your browser does not support the video tag.
                </video>
              </div>
              
              <div class="video-header">
                <h1 class="video-title">{{ video.title }}</h1>
                <div class="video-meta-bar">
                   <div class="video-meta-left">
                    <span class="meta-item">
                      <el-icon><View /></el-icon>
                      {{ stats.viewCount }} 次播放
                    </span>
                    <span class="meta-item">
                      <el-icon><Clock /></el-icon>
                      {{ formatDate(video.createdAt) }}
                    </span>
                    <el-tag size="small" effect="dark" class="glass-tag">{{ video.subjectName }}</el-tag>
                   </div>
                   
                   <div class="video-actions">
                     <el-button 
                        :type="isLiked ? 'primary' : 'default'" 
                        :class="{ 'is-active': isLiked }"
                        class="glass-button"
                        circle 
                        @click="toggleLike"
                      >
                        <el-icon><StarFilled v-if="isLiked" /><Star v-else /></el-icon>
                      </el-button>
                      <span class="action-count">{{ stats.likeCount }}</span>
                      
                      <el-button 
                        :type="isCollected ? 'warning' : 'default'" 
                        :class="{ 'is-active': isCollected }"
                        class="glass-button"
                        circle 
                        @click="toggleCollect"
                      >
                         <el-icon><Collection /></el-icon>
                      </el-button>
                      <span class="action-count">{{ stats.collectCount }}</span>
                      
                      <el-button circle class="glass-button" @click="copyShareLink">
                        <el-icon><Share /></el-icon>
                      </el-button>
                   </div>
                </div>
              </div>
              
              <div class="uploader-info">
                <el-avatar :size="48" :src="defaultAvatar">{{ video.uploaderName?.charAt(0) }}</el-avatar>
                <div class="uploader-details">
                  <span class="uploader-name">{{ video.uploaderName }}</span>
                  <span class="uploader-desc">发布者</span>
                </div>
                <el-button type="primary" round plain size="small" class="glass-button">关注</el-button>
              </div>
              
              <el-divider class="glass-divider" />
              
              <div class="video-description">
                <h3>视频简介</h3>
                <p>{{ video.description || '暂无简介' }}</p>
              </div>
            </div>
          </div>
          
          <!-- Right Column: Related Videos -->
          <div class="side-column">
             <div class="glass-container related-section">
                <h3 class="related-title">相关推荐</h3>
                <div v-loading="relatedLoading" class="related-list">
                  <div 
                    v-for="item in relatedVideos" 
                    :key="item.id" 
                    class="related-item"
                    @click="viewVideo(item.id)"
                  >
                     <div class="related-cover">
                       <el-image :src="item.coverUrl || defaultCover" fit="cover" class="related-image" />
                       <div class="related-duration" v-if="item.duration">{{ formatDuration(item.duration) }}</div>
                     </div>
                     <div class="related-info">
                        <div class="related-video-title" :title="item.title">{{ item.title }}</div>
                        <div class="related-uploader">{{ item.uploaderName }}</div>
                        <div class="related-views">{{ item.viewCount }}次观看</div>
                     </div>
                  </div>
                  <el-empty v-if="!relatedLoading && relatedVideos.length === 0" description="暂无推荐" image-size="60" />
                </div>
             </div>
          </div>
        </div>
      </div>
      
        <el-empty v-else description="视频不存在或已删除" />
      </div>
  </SimpleLayout>
</template>

<script setup lang="ts">
import { ref, onMounted, reactive, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { View, Clock, Star, StarFilled, Collection, Share } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { videoApi } from '@/api/video'
import type { Video, VideoStatistics } from '@/types'
import { formatDate } from '@/utils/date'
import SimpleLayout from '@/components/SimpleLayout.vue'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const relatedLoading = ref(false)
const video = ref<Video | null>(null)
const relatedVideos = ref<Video[]>([])
const videoPlayer = ref<HTMLVideoElement>()
const showCover = ref(true)
const defaultAvatar = 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'
const defaultCover = 'https://via.placeholder.com/300x170?text=No+Cover'

const startPlay = () => {
  videoPlayer.value?.play()
}

const isLiked = ref(false)
const isCollected = ref(false)
const stats = reactive<VideoStatistics>({
  videoId: 0,
  viewCount: 0,
  likeCount: 0,
  collectCount: 0,
  commentCount: 0
})

// Progress tracking
let lastReportTime = 0
const REPORT_INTERVAL = 5 // Report every 5 seconds

const formatDuration = (seconds: number) => {
  const h = Math.floor(seconds / 3600)
  const m = Math.floor((seconds % 3600) / 60)
  const s = seconds % 60
  if (h > 0) {
    return `${h}:${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}`
  }
  return `${m}:${s.toString().padStart(2, '0')}`
}

const fetchVideo = async (id: number) => {
  loading.value = true
  try {
    const res = await videoApi.getVideoDetail(id)
    if (res.code === 200) {
      video.value = res.data
      videoApi.incrementViewCount(id)
      fetchStatistics(id)
      fetchInteractions(id)
      fetchRelated(id)
      fetchLastProgress(id)
    }
  } catch (error) {
    console.error('Failed to fetch video', error)
  } finally {
    loading.value = false
  }
}

const fetchStatistics = async (id: number) => {
  try {
    const res = await videoApi.getVideoStatistics(id)
    if (res.code === 200) {
      Object.assign(stats, res.data)
    }
  } catch (error) {
    console.error('Failed stats', error)
  }
}

const fetchInteractions = async (id: number) => {
  try {
    // Has Liked? (Assuming backend API exists)
    const likeRes = await videoApi.hasLiked(id)
    if (likeRes.code === 200) {
      isLiked.value = likeRes.data
    }
    // Has Collected? (Assuming backend API exists or we check list)
    // For now we might not have isCollected API, skipping or adding TODO
    // isCollected.value = ...
  } catch (error) {
    console.error('Failed interactions', error)
  }
}

const fetchRelated = async (id: number) => {
  relatedLoading.value = true
  try {
    const res = await videoApi.getRelatedVideos(id)
    if (res.code === 200) {
      relatedVideos.value = res.data
    }
  } catch (error) {
    console.error('Failed related', error)
  } finally {
    relatedLoading.value = false
  }
}

const fetchLastProgress = async (id: number) => {
  try {
    const res = await videoApi.getLastWatchProgress(id)
    if (res.code === 200 && res.data > 0 && videoPlayer.value) {
       videoPlayer.value.currentTime = res.data
    }
  } catch (error) {
    console.error('Failed progress', error)
  }
}

const toggleLike = async () => {
  if (!video.value) return
  try {
    if (isLiked.value) {
      await videoApi.unlikeVideo(video.value.id)
      isLiked.value = false
      stats.likeCount--
    } else {
      await videoApi.likeVideo(video.value.id)
      isLiked.value = true
      stats.likeCount++
    }
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

const toggleCollect = async () => {
  if (!video.value) return
  try {
    if (isCollected.value) {
      await videoApi.cancelCollectVideo(video.value.id)
      isCollected.value = false
      stats.collectCount--
      ElMessage.success('已取消收藏')
    } else {
      await videoApi.collectVideo(video.value.id)
      isCollected.value = true
      stats.collectCount++
      ElMessage.success('已收藏')
    }
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

const copyShareLink = () => {
  navigator.clipboard.writeText(window.location.href)
  ElMessage.success('链接已复制')
}

const handleTimeUpdate = (e: Event) => {
  const target = e.target as HTMLVideoElement
  const currentTime = Math.floor(target.currentTime)
  
  // Throttle updates
  if (currentTime - lastReportTime >= REPORT_INTERVAL) {
    lastReportTime = currentTime
    if (video.value) {
      videoApi.recordWatchProgress({
        videoId: video.value.id,
        progressSeconds: currentTime
      })
    }
  }
}

const handleLoadedMetadata = () => {
   // Can restore progress here if not done in fetchLastProgress
}

const viewVideo = (id: number) => {
  router.push(`/videos/${id}`)
}

// Watch route change to reload video
watch(() => route.params.id, (newId) => {
  if (newId) {
    fetchVideo(Number(newId))
  }
})

onMounted(() => {
  const id = Number(route.params.id)
  if (id) {
    fetchVideo(id)
  }
})
</script>

<style scoped>
.page-container {
  width: 90%;
  margin: 0 auto;
}

.main-content-wrapper {
  display: flex;
  gap: 2rem;
}

.main-column {
  flex: 1;
  min-width: 0; /* Fix flex overflow */
}

.side-column {
  width: 350px;
  flex-shrink: 0;
}

.glass-container {
  background: rgba(30, 30, 50, 0.6);
  backdrop-filter: blur(20px);
  border-radius: 24px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  padding: 2rem;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.2);
}

.video-player-wrapper {
  position: relative;
  width: 100%;
  aspect-ratio: 16/9;
  background: black;
  border-radius: 16px;
  overflow: hidden;
  margin-bottom: 1.5rem;
  box-shadow: 0 20px 40px rgba(0, 0, 0, 0.3);
}

.video-player {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.video-cover-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  object-fit: contain;
  background: #000;
  z-index: 1;
  cursor: pointer;
}

.video-header {
  margin-bottom: 1.5rem;
}

.video-title {
  font-size: 1.5rem;
  font-weight: 700;
  color: #fff;
  margin: 0 0 1rem;
}

.video-meta-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 1rem;
}

.video-meta-left {
  display: flex;
  align-items: center;
  gap: 1.5rem;
  color: rgba(255, 255, 255, 0.6);
  font-size: 0.875rem;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.video-actions {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.action-count {
  font-size: 0.875rem;
  color: rgba(255, 255, 255, 0.6);
  margin-right: 0.5rem;
  min-width: 1.5em;
}

.uploader-info {
  display: flex;
  align-items: center;
  gap: 1rem;
  margin-bottom: 1.5rem;
}

.uploader-details {
  display: flex;
  flex-direction: column;
  margin-right: auto;
}

.uploader-name {
  font-weight: 600;
  color: #fff;
}

.uploader-desc {
  font-size: 0.75rem;
  color: rgba(255, 255, 255, 0.5);
}

.video-description {
  color: rgba(255, 255, 255, 0.8);
  line-height: 1.6;
}

.video-description h3 {
  font-size: 1.1rem;
  margin-bottom: 0.5rem;
  color: #fff;
}

/* Related Videos */
.related-title {
  font-size: 1.1rem;
  margin: 0 0 1rem;
  color: #fff;
}

.related-list {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.related-item {
  display: flex;
  gap: 0.75rem;
  cursor: pointer;
  border-radius: 8px;
  padding: 0.5rem;
  transition: background 0.2s;
}

.related-item:hover {
  background: rgba(255, 255, 255, 0.1);
}

.related-cover {
  width: 140px;
  height: 80px;
  border-radius: 6px;
  overflow: hidden;
  position: relative;
  flex-shrink: 0;
}

.related-image {
  width: 100%;
  height: 100%;
}

.related-duration {
  position: absolute;
  bottom: 4px;
  right: 4px;
  background: rgba(0, 0, 0, 0.7);
  color: white;
  font-size: 0.7rem;
  padding: 1px 4px;
  border-radius: 4px;
}

.related-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.related-video-title {
  font-size: 0.9rem;
  font-weight: 500;
  color: #e2e8f0;
  margin-bottom: 0.25rem;
  line-height: 1.3;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.related-uploader, .related-views {
  font-size: 0.75rem;
  color: #94a3b8;
}

:deep(.glass-divider) {
  border-color: rgba(255, 255, 255, 0.1);
}

@media (max-width: 1024px) {
  .main-content-wrapper {
    flex-direction: column;
  }
  .side-column {
    width: 100%;
  }
  .related-list {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  }
}
</style>
