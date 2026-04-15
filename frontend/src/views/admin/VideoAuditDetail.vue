<template>
  <div class="audit-detail-container">
    <div class="page-header">
      <div class="header-left">
        <el-button @click="$router.back()" circle class="glass-back-btn">
          <el-icon><ArrowLeft /></el-icon>
        </el-button>
        <h2 class="page-title">视频审核详情</h2>
      </div>
    </div>

    <div v-loading="loading" class="content-wrapper">
      <div v-if="video" class="audit-layout">
        <!-- Left Column: Video Player -->
        <div class="video-section glass-panel">
          <div class="player-wrapper">
            <video 
              controls 
              class="video-player"
              :src="video.videoUrl"
              :poster="video.coverUrl"
            >
              您的浏览器不支持视频播放
            </video>
          </div>
          <div class="video-meta">
            <h1 class="video-title">{{ video.title }}</h1>
            <div class="meta-row">
              <span class="meta-item">
                <el-icon><Clock /></el-icon> 时长: {{ formatDuration(video.duration) }}
              </span>
              <span class="meta-item">
                <el-icon><View /></el-icon> 播放: {{ video.viewCount }}
              </span>
              <span class="meta-item">
                <el-icon><Calendar /></el-icon> 上传时间: {{ formatDate(video.createdAt) }}
              </span>
            </div>
          </div>
        </div>

        <!-- Right Column: Info & Actions -->
        <div class="info-section">
          <!-- Uploader Info -->
          <div class="info-card glass-panel">
            <h3>上传者信息</h3>
            <div class="uploader-profile">
              <el-avatar :size="50" :src="defaultAvatar">{{ video.uploaderName?.charAt(0) }}</el-avatar>
              <div class="profile-text">
                <div class="uploader-name">{{ video.uploaderName }}</div>
                <div class="uploader-id">ID: {{ video.uploaderId }}</div>
              </div>
            </div>
          </div>

          <!-- Video Details -->
          <div class="info-card glass-panel">
            <h3>视频详情</h3>
            <div class="detail-item">
              <span class="label">学科分类:</span>
              <span class="value">{{ video.subjectName || '未分类' }}</span>
            </div>
            <div class="detail-item">
              <span class="label">当前状态:</span>
              <el-tag :type="getStatusType(video.status)">{{ getStatusLabel(video.status) }}</el-tag>
            </div>
            <div class="detail-item desc">
              <span class="label">简介:</span>
              <p class="value description-text">{{ video.description || '无简介' }}</p>
            </div>
          </div>

          <!-- Audit Actions -->
          <div class="action-card glass-panel">
            <h3>审核操作</h3>
            <div v-if="video.status === 'PROCESSING'" class="action-buttons">
              <el-button type="success" class="audit-btn" @click="handlePass" :loading="submitting">
                <el-icon><Check /></el-icon> 通过审核
              </el-button>
              <el-button type="danger" class="audit-btn" @click="openRejectDialog" :loading="submitting">
                <el-icon><Close /></el-icon> 拒绝审核
              </el-button>
            </div>
            <div v-else class="audit-status-alert">
              <el-alert
                :title="`该视频${getStatusLabel(video.status)}`"
                :type="getStatusType(video.status)"
                :closable="false"
                show-icon
              />
            </div>
          </div>
        </div>
      </div>
      
      <el-empty v-else description="未找到视频信息" />
    </div>

    <!-- Reject Dialog -->
    <el-dialog
      v-model="rejectDialogVisible"
      title="拒绝审核"
      width="400px"
      class="glass-dialog"
      append-to-body
    >
      <el-form :model="rejectForm" label-position="top">
        <el-form-item label="拒绝原因">
          <el-input
            v-model="rejectForm.reason"
            type="textarea"
            rows="4"
            placeholder="请输入拒绝原因，将通知用户..."
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="rejectDialogVisible = false">取消</el-button>
          <el-button type="danger" @click="handleReject" :loading="submitting">
            确认拒绝
          </el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, Clock, View, Calendar, Check, Close } from '@element-plus/icons-vue'
import { videoApi } from '@/api/video'
import type { Video } from '@/types'
import { formatDate } from '@/utils/date'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const submitting = ref(false)
const video = ref<Video | null>(null)
const defaultAvatar = 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'

// 组件挂载时加载数据
onMounted(() => {
  fetchVideoDetail()
})

const rejectDialogVisible = ref(false)
const rejectForm = reactive({
  reason: ''
})

const formatDuration = (seconds: number) => {
  if (!seconds) return '00:00'
  const h = Math.floor(seconds / 3600)
  const m = Math.floor((seconds % 3600) / 60)
  const s = seconds % 60
  if (h > 0) {
    return `${h}:${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}`
  }
  return `${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}`
}

const getStatusType = (status: string) => {
  const map: Record<string, string> = {
    'DRAFT': 'info',
    'PUBLISHED': 'success',
    'OFFLINE': 'warning',
    'REJECTED': 'danger',
    'PROCESSING': 'primary'
  }
  return map[status] || 'info'
}

const getStatusLabel = (status: string) => {
   const map: Record<string, string> = {
    'DRAFT': '草稿',
    'PUBLISHED': '已通过',
    'OFFLINE': '已下架',
    'REJECTED': '已拒绝',
    'PROCESSING': '待审核'
  }
  return map[status] || status
}

const fetchVideoDetail = async () => {
  const id = Number(route.params.id)
  if (!id) return
  
  loading.value = true
  try {
    const res = await videoApi.getVideoDetail(id)
    if (res.code === 200) {
      video.value = res.data
    }
  } catch (error) {
    console.error('Failed to fetch video detail', error)
    ElMessage.error('获取视频详情失败')
  } finally {
    loading.value = false
  }
}

const handlePass = async () => {
  if (!video.value) return
  
  try {
    await ElMessageBox.confirm('确定要通过该视频审核吗？此操作将发布视频。', '通过审核', {
      confirmButtonText: '确定通过',
      cancelButtonText: '取消',
      type: 'success'
    })
    
    submitting.value = true
    const res = await videoApi.auditVideo({
      videoId: video.value.id,
      pass: true
    })
    
    if (res.code === 200) {
      ElMessage.success('审核已通过')
      fetchVideoDetail() // Refresh status
    }
  } catch (error) {
    // Cancelled or Error
    if (error !== 'cancel') {
       ElMessage.error('操作失败')
    }
  } finally {
    submitting.value = false
  }
}

const openRejectDialog = () => {
  rejectForm.reason = ''
  rejectDialogVisible.value = true
}

const handleReject = async () => {
  if (!video.value) return
  if (!rejectForm.reason.trim()) {
    ElMessage.warning('请填写拒绝原因')
    return
  }
  
  submitting.value = true
  try {
    const res = await videoApi.auditVideo({
      videoId: video.value.id,
      pass: false,
      reason: rejectForm.reason
    })
    
    if (res.code === 200) {
      ElMessage.success('已拒绝审核')
      rejectDialogVisible.value = false
      fetchVideoDetail() // Refresh status
    }
  } catch (error) {
    ElMessage.error('操作失败')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  fetchVideoDetail()
})
</script>

<style scoped>
.audit-detail-container {
  min-height: 100%;
  display: flex;
  flex-direction: column;
}

.page-header {
  display: flex;
  align-items: center;
  margin-bottom: 24px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.glass-back-btn {
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.2);
  color: #fff;
}

.page-title {
  font-size: 24px;
  font-weight: 600;
  color: #fff;
  margin: 0;
}

.content-wrapper {
  flex: 1;
}

.audit-layout {
  display: flex;
  gap: 24px;
  height: 100%;
}

.video-section {
  flex: 2;
  min-width: 0;
}

.info-section {
  flex: 1;
  min-width: 300px;
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.glass-panel {
  background: var(--color-bg-glass);
  border-radius: 16px;
  padding: 24px;
  border: 1px solid rgba(167, 139, 250, 0.1);
}

.player-wrapper {
  width: 100%;
  aspect-ratio: 16/9;
  background: #000;
  border-radius: 8px;
  overflow: hidden;
  margin-bottom: 20px;
}

.video-player {
  width: 100%;
  height: 100%;
}

.video-title {
  color: #fff;
  font-size: 20px;
  margin: 0 0 16px;
}

.meta-row {
  display: flex;
  gap: 24px;
  color: #94a3b8;
  font-size: 14px;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 6px;
}

.info-card h3, .action-card h3 {
  color: #fff;
  margin: 0 0 16px;
  font-size: 16px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
  padding-bottom: 12px;
}

.uploader-profile {
  display: flex;
  align-items: center;
  gap: 12px;
}

.uploader-name {
  color: #fff;
  font-weight: 600;
  font-size: 16px;
}

.uploader-id {
  color: #64748b;
  font-size: 12px;
  margin-top: 4px;
}

.detail-item {
  margin-bottom: 12px;
  display: flex;
  align-items: center;
}

.detail-item.desc {
  align-items: flex-start;
  flex-direction: column;
  gap: 8px;
}

.label {
  color: #94a3b8;
  width: 80px;
  flex-shrink: 0;
}

.value {
  color: #e2e8f0;
}

.description-text {
  margin: 0;
  line-height: 1.5;
  font-size: 14px;
  background: rgba(0, 0, 0, 0.2);
  padding: 12px;
  border-radius: 8px;
  width: 100%;
  max-height: 200px;
  overflow-y: auto;
}

.action-buttons {
  display: flex;
  gap: 16px;
  justify-content: stretch;
}

.audit-btn {
  flex: 1;
}

@media (max-width: 1024px) {
  .audit-layout {
    flex-direction: column;
  }
  .info-section {
    width: 100%;
  }
}
</style>
