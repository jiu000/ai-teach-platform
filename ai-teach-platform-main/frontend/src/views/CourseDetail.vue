<template>
  <SimpleLayout>
    <div class="page-container">
      <div v-if="loading" class="loading-state">
        <el-skeleton :rows="10" animated />
      </div>

      <div v-else-if="course" class="video-content">
        <div class="main-content-wrapper">
          <!-- Left Column: Player & Course Info -->
          <div class="main-column">
            <div class="glass-container main-section">
              <!-- Video Player - Has Access or Playing Free Episode -->
              <template v-if="course.accessGranted || (currentEpisode && currentEpisode.isFree)">
                <div class="video-player-wrapper episode-loading-wrapper" v-if="episodeLoading">
                  <div class="episode-loading">
                    <el-skeleton :rows="0" animated />
                    <p class="loading-hint">加载中...</p>
                  </div>
                </div>
                <div class="video-player-wrapper" v-else-if="currentEpisode">
                  <img
                    v-if="showCover && currentEpisode.coverUrl"
                    :src="currentEpisode.coverUrl"
                    class="video-cover-overlay"
                    @click="startPlay"
                  />
                  <video
                    ref="videoRef"
                    :src="currentEpisode.videoUrl"
                    controls
                    class="video-player"
                    @play="showCover = false"
                  />
                </div>
                <div class="video-player-wrapper empty-player" v-else>
                  <el-empty description="该课程暂无视频内容" :image-size="100" />
                </div>
              </template>

              <!-- Video Player - No Access and No Free Episode Playing (Locked Cover) -->
              <template v-else>
                <div class="video-player-wrapper locked-player">
                  <img v-if="course.coverImage" :src="course.coverImage" class="locked-cover" />
                  <div class="lock-overlay">
                    <el-icon :size="48"><Lock /></el-icon>
                    <p class="lock-text">需要选课申请通过后才能播放</p>
                  </div>
                </div>
              </template>

              <!-- Now Playing Header (has access or free episode) -->
              <div class="video-header" v-if="(course.accessGranted || (currentEpisode && currentEpisode.isFree)) && currentEpisode">
                <h1 class="video-title">
                  <span class="episode-badge">第 {{ currentEpisode.episodeNumber }} 集</span>
                  {{ currentEpisode.episodeTitle || currentEpisode.videoTitle }}
                </h1>
                <div class="video-meta-bar">
                  <div class="video-meta-left">
                    <el-tag size="small" effect="dark" class="glass-tag">{{ course.subject }}</el-tag>
                    <span class="meta-item">
                      <el-icon><VideoPlay /></el-icon>
                      {{ course.episodeCount || 0 }} 集
                    </span>
                    <span class="meta-item" v-if="course.totalDuration">
                      <el-icon><Clock /></el-icon>
                      {{ formatDuration(course.totalDuration) }}
                    </span>
                  </div>
                </div>
              </div>

              <!-- Course Header (no access) -->
              <div class="video-header" v-else-if="!course.accessGranted">
                <h1 class="video-title">{{ course.courseName }}</h1>
                <div class="video-meta-bar">
                  <div class="video-meta-left">
                    <el-tag size="small" effect="dark" class="glass-tag">{{ course.subject }}</el-tag>
                    <span class="meta-item">
                      <el-icon><VideoPlay /></el-icon>
                      {{ course.episodeCount || 0 }} 集
                    </span>
                    <span class="meta-item" v-if="course.totalDuration">
                      <el-icon><Clock /></el-icon>
                      {{ formatDuration(course.totalDuration) }}
                    </span>
                  </div>
                </div>
              </div>

              <!-- Enrollment Apply Section (inline, no access) -->
              <div v-if="!course.accessGranted" class="enrollment-inline">
                <el-divider class="glass-divider" />
                <!-- 未申请 -->
                <div v-if="!enrollment" class="apply-section">
                  <h3 class="apply-title"><el-icon><Lock /></el-icon> 申请选课</h3>
                  <p class="apply-desc">该课程需要教师审批后才能观看视频，请提交选课申请</p>
                  <el-input
                    v-model="applyReason"
                    type="textarea"
                    :rows="3"
                    placeholder="请输入申请理由（选填）"
                    maxlength="500"
                    show-word-limit
                    class="apply-input"
                  />
                  <el-button type="primary" size="large" :loading="applyLoading" @click="handleApply" class="apply-btn">
                    提交选课申请
                  </el-button>
                </div>
                <!-- 待审批 -->
                <div v-else-if="enrollment.status === CourseEnrollmentStatus.PENDING" class="status-section">
                  <el-tag type="warning" size="large" effect="dark">待审批</el-tag>
                  <p class="status-hint">您的选课申请已提交，请等待教师审批</p>
                  <el-button @click="handleCancel" :loading="applyLoading">取消申请</el-button>
                </div>
                <!-- 已拒绝 -->
                <div v-else-if="enrollment.status === CourseEnrollmentStatus.REJECTED" class="status-section">
                  <el-tag type="danger" size="large" effect="dark">已拒绝</el-tag>
                  <p class="status-hint" v-if="enrollment.rejectReason">拒绝理由：{{ enrollment.rejectReason }}</p>
                  <p class="status-hint" v-else>您的选课申请已被拒绝</p>
                </div>
              </div>

              <!-- Teacher Info -->
              <div class="uploader-info">
                <el-avatar :size="48">{{ course.teacherName?.charAt(0) }}</el-avatar>
                <div class="uploader-details">
                  <span class="uploader-name">{{ course.teacherName }}</span>
                  <span class="uploader-desc">讲师</span>
                </div>
              </div>

              <el-divider class="glass-divider" />

              <div class="video-description" v-if="course.description">
                <h3>课程简介</h3>
                <p>{{ course.description }}</p>
              </div>
            </div>
          </div>

          <!-- Right Column: Episode List -->
          <div class="side-column">
            <div class="glass-container related-section">
              <h3 class="related-title">课程目录 <span class="episode-total">共 {{ episodes.length }} 集</span></h3>
              <div class="episode-list" v-if="episodes.length > 0">
                <div
                  v-for="ep in episodes"
                  :key="ep.id"
                  class="episode-item"
                  :class="{ active: (course.accessGranted || ep.isFree) && currentEpisode?.id === ep.id, locked: !course.accessGranted && !ep.isFree }"
                  @click="handleEpisodeClick(ep)"
                >
                  <div class="ep-number">{{ ep.episodeNumber }}</div>
                  <div class="ep-info">
                    <div class="ep-title">{{ ep.episodeTitle || ep.videoTitle }}</div>
                    <div class="ep-meta">
                      <span v-if="ep.duration">{{ formatEpDuration(ep.duration) }}</span>
                      <el-tag v-if="ep.isFree" size="small" type="success">免费</el-tag>
                    </div>
                  </div>
                  <el-icon v-if="course.accessGranted || ep.isFree" class="ep-play-icon"><VideoPlay /></el-icon>
                  <el-icon v-else class="ep-lock-icon"><Lock /></el-icon>
                </div>
              </div>
              <el-empty v-else description="暂无集数" :image-size="60" />
            </div>
          </div>
        </div>
      </div>

      <div v-else class="error-state">
        <el-empty description="课程不存在或已被删除">
          <el-button type="primary" @click="$router.push('/home')">返回首页</el-button>
        </el-empty>
      </div>
    </div>
  </SimpleLayout>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { VideoPlay, Clock, Lock } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { courseApi, courseEnrollmentApi } from '@/api'
import type { Course, CourseEpisode, CourseEnrollment } from '@/types'
import { CourseEnrollmentStatus } from '@/types'
import SimpleLayout from '@/components/SimpleLayout.vue'

const route = useRoute()
const loading = ref(false)
const course = ref<Course | null>(null)
const episodes = ref<CourseEpisode[]>([])
const currentEpisode = ref<CourseEpisode | null>(null)
const videoRef = ref<HTMLVideoElement | null>(null)
const showCover = ref(true)
const episodeLoading = ref(false)

// 选课申请相关
const enrollment = ref<CourseEnrollment | null>(null)
const applyReason = ref('')
const applyLoading = ref(false)

const startPlay = () => {
  videoRef.value?.play()
}

const fetchCourse = async () => {
  loading.value = true
  try {
    const res = await courseApi.getCourseDetail(Number(route.params.id))
    if (res.code === 200) {
      course.value = res.data
      // 有访问权限时，单独请求集数列表（懒加载，不依赖详情接口嵌入的 episodes）
      if (res.data.accessGranted) {
        await fetchEpisodes()
      } else {
        // 无权限时：如果详情接口返回了集数列表（仅标题，用于展示锁定状态），直接使用
        if (res.data.episodes && res.data.episodes.length > 0) {
          episodes.value = res.data.episodes
          // 自动加载第一个免费集数，让用户可以直接观看
          const firstFree = res.data.episodes.find((ep: any) => ep.isFree)
          if (firstFree) {
            await loadEpisodeDetail(firstFree)
          }
        }
        await fetchEnrollmentStatus()
      }
    }
  } catch {
    // 课程不存在等错误，course remains null -> error-state
  } finally {
    loading.value = false
  }
}

const fetchEnrollmentStatus = async () => {
  try {
    const res = await courseEnrollmentApi.getEnrollmentStatus(Number(route.params.id))
    if (res.code === 200) {
      enrollment.value = res.data
    }
  } catch { /* ignore */ }
}

const handleApply = async () => {
  applyLoading.value = true
  try {
    const res = await courseEnrollmentApi.apply({
      courseId: Number(route.params.id),
      applyReason: applyReason.value || undefined
    })
    if (res.code === 200) {
      ElMessage.success('选课申请已提交，请等待教师审批')
      enrollment.value = res.data
    }
  } catch { /* ignore */ } finally {
    applyLoading.value = false
  }
}

const handleCancel = async () => {
  if (!enrollment.value) return
  applyLoading.value = true
  try {
    const res = await courseEnrollmentApi.cancel(enrollment.value.id)
    if (res.code === 200) {
      ElMessage.success('已取消选课申请')
      enrollment.value = null
    }
  } catch { /* ignore */ } finally {
    applyLoading.value = false
  }
}

const fetchEpisodes = async () => {
  try {
    const res = await courseApi.getEpisodes(Number(route.params.id))
    if (res.code === 200) {
      episodes.value = res.data
      // 列表数据不含 videoUrl，需单独加载第一集的视频信息
      if (res.data.length > 0 && !currentEpisode.value && course.value?.accessGranted) {
        await loadEpisodeDetail(res.data[0])
      }
    }
  } catch { /* ignore */ }
}

const loadEpisodeDetail = async (ep: CourseEpisode) => {
  episodeLoading.value = true
  try {
    const res = await courseApi.getEpisodeDetail(Number(route.params.id), ep.id)
    if (res.code === 200) {
      currentEpisode.value = res.data
    }
  } catch {
    ElMessage.error('加载视频失败')
  } finally {
    episodeLoading.value = false
  }
}

const handleEpisodeClick = (ep: CourseEpisode) => {
  // 免费集数或有访问权限的集数可以播放
  if (!course.value?.accessGranted && !ep.isFree) {
    ElMessage.warning('需要选课申请通过后才能播放视频')
    return
  }
  // 如果点击的是当前正在播放的集数，不重复加载
  if (currentEpisode.value?.id === ep.id) return
  loadEpisodeDetail(ep)
}

watch(currentEpisode, (newEp) => {
  if (newEp && newEp.videoUrl) {
    showCover.value = true
    if (videoRef.value) {
      videoRef.value.load()
    }
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }
})

const formatDuration = (seconds: number) => {
  const h = Math.floor(seconds / 3600)
  const m = Math.floor((seconds % 3600) / 60)
  return h > 0 ? `${h}小时${m}分钟` : `${m}分钟`
}

const formatEpDuration = (seconds: number) => {
  const m = Math.floor(seconds / 60)
  const s = seconds % 60
  return `${m}:${s.toString().padStart(2, '0')}`
}

onMounted(() => fetchCourse())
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
  min-width: 0;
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

.empty-player {
  display: flex;
  align-items: center;
  justify-content: center;
}

.episode-loading-wrapper {
  display: flex;
  align-items: center;
  justify-content: center;
}

.episode-loading {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16px;
  width: 100%;
  padding: 2rem;
}

.loading-hint {
  color: rgba(255, 255, 255, 0.5);
  font-size: 14px;
  margin: 0;
}

/* Locked Player */
.locked-player {
  display: flex;
  align-items: center;
  justify-content: center;
}

.locked-cover {
  width: 100%;
  height: 100%;
  object-fit: cover;
  filter: blur(4px) brightness(0.5);
}

.lock-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: rgba(255, 255, 255, 0.9);
  z-index: 1;
  background: rgba(0, 0, 0, 0.3);
}

.lock-text {
  margin-top: 12px;
  font-size: 15px;
  color: rgba(255, 255, 255, 0.7);
}

.video-header {
  margin-bottom: 1.5rem;
}

.video-title {
  font-size: 1.5rem;
  font-weight: 700;
  color: #fff;
  margin: 0 0 1rem;
  display: flex;
  align-items: center;
  gap: 0.75rem;
}

.episode-badge {
  background: rgba(99, 102, 241, 0.2);
  color: #a5b4fc;
  padding: 4px 12px;
  border-radius: 20px;
  font-size: 13px;
  font-weight: 600;
  white-space: nowrap;
  border: 1px solid rgba(99, 102, 241, 0.3);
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

.glass-tag {
  background: rgba(255, 255, 255, 0.1) !important;
  border: 1px solid rgba(255, 255, 255, 0.15) !important;
  color: rgba(255, 255, 255, 0.8) !important;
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

.video-description p {
  white-space: pre-wrap;
  margin: 0;
}

:deep(.glass-divider) {
  border-color: rgba(255, 255, 255, 0.1);
}

/* Episode List - Right Column */
.related-title {
  font-size: 1.1rem;
  margin: 0 0 1rem;
  color: #fff;
  display: flex;
  align-items: center;
  gap: 8px;
}

.episode-total {
  font-size: 13px;
  font-weight: 400;
  color: rgba(255, 255, 255, 0.5);
}

.episode-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
  max-height: 60vh;
  overflow-y: auto;
}

.episode-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.episode-item:hover {
  background: rgba(255, 255, 255, 0.08);
}

.episode-item.active {
  background: rgba(99, 102, 241, 0.15);
  border: 1px solid rgba(99, 102, 241, 0.3);
}

.ep-number {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.08);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.6);
  flex-shrink: 0;
}

.episode-item.active .ep-number {
  background: rgba(99, 102, 241, 0.3);
  color: #a5b4fc;
}

.ep-info { flex: 1; min-width: 0; }

.ep-title {
  font-size: 0.9rem;
  font-weight: 500;
  color: #e2e8f0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.ep-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 0.75rem;
  color: #94a3b8;
  margin-top: 2px;
}

.ep-play-icon { color: rgba(255, 255, 255, 0.4); font-size: 18px; flex-shrink: 0; }
.episode-item.active .ep-play-icon { color: #a5b4fc; }

.ep-lock-icon { color: rgba(255, 255, 255, 0.3); font-size: 16px; flex-shrink: 0; }

.episode-item.locked {
  cursor: not-allowed;
  opacity: 0.7;
}

.episode-item.locked:hover {
  background: rgba(255, 255, 255, 0.04);
}

.error-state { padding: 80px 0; text-align: center; }

/* Enrollment Inline Section */
.enrollment-inline {
  margin-bottom: 1.5rem;
}

.apply-section {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.apply-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 1.1rem;
  font-weight: 600;
  color: #fff;
  margin: 0;
}

.apply-desc {
  color: rgba(255, 255, 255, 0.5);
  font-size: 0.9rem;
  margin: 0;
}

.apply-input :deep(.el-textarea__inner) {
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.15);
  color: #e2e8f0;
  border-radius: 12px;
}

.apply-input :deep(.el-textarea__inner:focus) {
  border-color: #6366F1;
}

.apply-input :deep(.el-input__count) {
  color: rgba(255, 255, 255, 0.4);
  background: transparent;
}

.apply-btn {
  border-radius: 12px;
  height: 44px;
  font-size: 15px;
  align-self: flex-start;
}

.status-section {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 1rem;
}

.status-hint {
  color: rgba(255, 255, 255, 0.6);
  font-size: 0.9rem;
  margin: 0;
}

@media (max-width: 1024px) {
  .main-content-wrapper {
    flex-direction: column;
  }
  .side-column {
    width: 100%;
  }
  .episode-list {
    max-height: 400px;
  }
}
</style>
