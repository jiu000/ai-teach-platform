<template>
  <div class="video-audit-container">
    <div class="page-header">
      <h2 class="page-title">审核管理</h2>
      <div class="header-actions">
        <!-- Search & Filter -->
        <el-input
          v-model="query.keyword"
          placeholder="搜索视频标题"
          prefix-icon="Search"
          clearable
          class="search-input glass-input"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        
        <el-select 
          v-model="query.status" 
          placeholder="审核状态" 
          clearable 
          class="status-select glass-select"
          @change="handleSearch"
        >
          <el-option label="待审核" value="PROCESSING" />
          <el-option label="已通过" value="PUBLISHED" />
          <el-option label="已拒绝" value="REJECTED" />
        </el-select>

        <el-button type="primary" class="glass-button" @click="handleSearch">
          查询
        </el-button>
      </div>
    </div>

    <!-- Video List Table -->
    <el-table
      v-loading="loading"
      :data="videos"
      class="glass-table"
      style="width: 100%"
    >
      <el-table-column prop="id" label="ID" width="80" />
      
      <el-table-column label="缩略图" width="120">
        <template #default="{ row }">
          <el-image 
            :src="row.coverUrl || defaultCover" 
            class="video-thumbnail"
            fit="cover"
            :preview-src-list="row.coverUrl ? [row.coverUrl] : []"
          >
            <template #error>
              <div class="image-slot">
                <el-icon><VideoCamera /></el-icon>
              </div>
            </template>
          </el-image>
        </template>
      </el-table-column>
      
      <el-table-column prop="title" label="视频标题" min-width="200" show-overflow-tooltip />
      
      <el-table-column prop="uploaderName" label="上传用户" width="120" />
      
      <el-table-column label="时长" width="100">
        <template #default="{ row }">
          {{ formatDuration(row.duration) }}
        </template>
      </el-table-column>
      
      <el-table-column prop="createdAt" label="上传时间" width="180">
        <template #default="{ row }">
          {{ formatDate(row.createdAt) }}
        </template>
      </el-table-column>
      
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.status)">
            {{ getStatusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button 
            type="primary" 
            size="small" 
            class="action-btn"
            @click="handleAudit(row)"
          >
            <el-icon><View /></el-icon> 审核
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- Pagination -->
    <div class="pagination-wrapper">
      <el-pagination
        v-model:current-page="pagination.current"
        v-model:page-size="pagination.size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
        background
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Search, VideoCamera, View } from '@element-plus/icons-vue'
import { videoApi } from '@/api/video'
import type { Video, VideoQuery } from '@/types'
import { formatDate } from '@/utils/date'

const router = useRouter()
const loading = ref(false)
const videos = ref<Video[]>([])
const total = ref(0)
const defaultCover = 'https://via.placeholder.com/160x90?text=No+Cover'

// 组件挂载时加载数据
onMounted(() => {
  fetchVideos()
})

const pagination = reactive({
  current: 1,
  size: 10
})

// Default query status to PROCESSING (Pending Audit)
const query = reactive<VideoQuery & { status?: string }>({
  keyword: '',
  status: 'PROCESSING' 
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
    'PROCESSING': 'primary' // Waiting for audit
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

const fetchVideos = async () => {
  loading.value = true
  try {
    // Note: The API might need to support status filtering if it doesn't already.
    // Assuming backend supports dynamic params via map or similar, or we filter locally?
    // Based on previous code, `getVideos` takes `VideoQuery`. 
    // We might need to check if backend supports `status` in `VideoQuery` or passed as extra param.
    // The Types definition for VideoQuery doesn't have status, but we can try passing it.
    const res = await videoApi.getVideos({
      current: pagination.current,
      size: pagination.size,
      keyword: query.keyword,
      ...query // Pass status if backend supports it
    } as any)
    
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

const handleSearch = () => {
  pagination.current = 1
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

const handleAudit = (row: Video) => {
  router.push(`/admin/audit/${row.id}`)
}

onMounted(() => {
  fetchVideos()
})
</script>

<style scoped>
.video-audit-container {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.page-title {
  font-size: 24px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
}

.header-actions {
  display: flex;
  gap: 16px;
}

.search-input {
  width: 240px;
}

.status-select {
  width: 140px;
}

/* Glass UI Overrides */
:deep(.glass-input .el-input__wrapper),
:deep(.glass-select .el-input__wrapper) {
  background: var(--color-bg-glass);
  backdrop-filter: blur(10px);
  border: 1px solid var(--color-border);
  box-shadow: none;
  border-radius: 8px;
}

:deep(.glass-input .el-input__inner),
:deep(.glass-select .el-input__inner) {
  color: var(--color-text-primary);
}

:deep(.glass-button) {
  background: rgba(99, 102, 241, 0.8);
  border: none;
  color: white;
}

.glass-table {
  background: transparent !important;
  --el-table-border-color: var(--color-border);
  --el-table-header-bg-color: var(--color-bg-glass);
  --el-table-row-hover-bg-color: var(--color-bg-glass-dark);
  --el-table-text-color: var(--color-text-primary);
  --el-table-header-text-color: var(--color-text-primary);
  border-radius: 12px;
  overflow: hidden;
}

/* Dark Theme Table */
:root.dark .glass-table {
  --el-table-header-bg-color: rgba(255, 255, 255, 0.05); /* More transparent */
  --el-table-row-hover-bg-color: rgba(255, 255, 255, 0.08); /* More transparent */
  --el-table-text-color: #F5F3FF;
  --el-table-header-text-color: #F5F3FF;
}

:deep(.el-table__inner-wrapper::before) {
  display: none;
}

:deep(.el-table tr), :deep(.el-table th.el-table__cell) {
  background-color: transparent !important;
}

.video-thumbnail {
  width: 80px;
  height: 45px;
  border-radius: 4px;
  display: block;
}

.image-slot {
  display: flex;
  justify-content: center;
  align-items: center;
  width: 100%;
  height: 100%;
  background: var(--color-bg-glass);
  color: var(--color-text-secondary);
}

.pagination-wrapper {
  margin-top: 24px;
  display: flex;
  justify-content: center;
}
</style>
