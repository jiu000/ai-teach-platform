<template>
  <div class="my-videos">
    <!-- 搜索栏 -->
    <el-card class="search-card">
      <el-form :inline="true" :model="searchForm" class="search-form">
        <el-form-item label="标题">
          <el-input v-model="searchForm.keyword" placeholder="请输入视频标题" clearable @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchForm.status" placeholder="全部状态" clearable>
            <el-option label="待审核" value="PENDING" />
            <el-option label="已发布" value="PUBLISHED" />
            <el-option label="已拒绝" value="REJECTED" />
            <el-option label="已归档" value="ARCHIVED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>
            搜索
          </el-button>
          <el-button @click="resetSearch">
            <el-icon><Refresh /></el-icon>
            重置
          </el-button>
          <el-button type="success" @click="$router.push('/teacher/video/upload')">
            <el-icon><Upload /></el-icon>
            发布视频
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 视频列表 -->
    <el-card class="list-card">
      <el-table
        v-loading="loading"
        :data="videos"
        style="width: 100%"
        border
      >
        <el-table-column label="封面" width="120" align="center">
          <template #default="{ row }">
            <el-image
              :src="row.coverUrl"
              fit="cover"
              class="video-cover"
              :preview-src-list="[row.coverUrl]"
              preview-teleported
            >
              <template #error>
                <div class="image-slot">
                  <el-icon><Picture /></el-icon>
                </div>
              </template>
            </el-image>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column prop="subjectName" label="学科" width="120" />
        <el-table-column prop="duration" label="时长" width="100" align="center">
          <template #default="{ row }">
            {{ formatDuration(row.duration) }}
          </template>
        </el-table-column>
        <el-table-column prop="viewCount" label="播放量" width="100" align="center" />
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="发布时间" width="180" align="center">
          <template #default="{ row }">
            {{ formatTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right" align="center">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="handleEdit(row)">
              编辑
            </el-button>
            <el-button type="primary" link size="small" @click="handlePreview(row)">
              预览
            </el-button>
            <el-button type="danger" link size="small" @click="handleDelete(row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-container">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </el-card>

    <!-- 视频预览弹窗 -->
    <el-dialog
      v-model="previewVisible"
      title="视频预览"
      width="800px"
      destroy-on-close
      center
    >
      <div class="video-player-container">
        <video
          v-if="currentVideo"
          :src="currentVideo.videoUrl"
          controls
          autoplay
          class="video-player"
        ></video>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { videoApi } from '@/api'
import { useUserStore } from '@/stores/user'
import type { Video, VideoStatus } from '@/types'
import { Search, Refresh, Plus, Picture, Upload } from '@element-plus/icons-vue'
import dayjs from 'dayjs'

const router = useRouter()
const userStore = useUserStore()

// 搜索表单
const searchForm = reactive({
  keyword: '',
  status: '' as VideoStatus | ''
})

// 列表数据
const loading = ref(false)
const videos = ref<Video[]>([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

// 预览相关
const previewVisible = ref(false)
const currentVideo = ref<Video | null>(null)

// 获取视频列表
const fetchVideos = async () => {
  loading.value = true
  try {
    // 这里需要后端支持 uploaderId 参数，目前暂时通过前端过滤或者假设后端已支持
    // 实际需要修改后端接口
    const res = await videoApi.getVideos({
      current: currentPage.value,
      size: pageSize.value,
      keyword: searchForm.keyword,
      // @ts-ignore: 临时添加 uploaderId，需要后端支持
      uploaderId: userStore.userInfo?.id,
      status: searchForm.status || undefined
    })
    
    if (res.code === 200) {
      videos.value = res.data.records
      total.value = res.data.total
    }
  } catch (error) {
    ElMessage.error('获取视频列表失败')
  } finally {
    loading.value = false
  }
}

// 搜索
const handleSearch = () => {
  currentPage.value = 1
  fetchVideos()
}

// 重置
const resetSearch = () => {
  searchForm.keyword = ''
  searchForm.status = ''
  handleSearch()
}

// 分页大小改变
const handleSizeChange = (val: number) => {
  pageSize.value = val
  fetchVideos()
}

// 页码改变
const handleCurrentChange = (val: number) => {
  currentPage.value = val
  fetchVideos()
}

// 编辑视频
const handleEdit = (row: Video) => {
  // 实际上应该跳转到编辑页面，这里暂时没有编辑页面，可以复用上传页面或者新建编辑页面
  // router.push(`/teacher/video/edit/${row.id}`)
  ElMessage.info('编辑功能开发中')
}

// 预览视频
const handlePreview = (row: Video) => {
  currentVideo.value = row
  previewVisible.value = true
}

// 删除视频
const handleDelete = async (row: Video) => {
  try {
    await ElMessageBox.confirm('确定要删除这个视频吗？删除后无法恢复！', '警告', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'error'
    })
    
    await videoApi.deleteVideo(row.id)
    ElMessage.success('删除成功')
    fetchVideos()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

// 格式化时间
const formatTime = (time: string) => {
  return dayjs(time).format('YYYY-MM-DD HH:mm')
}

// 格式化时长
const formatDuration = (seconds: number) => {
  if (!seconds) return '00:00'
  const min = Math.floor(seconds / 60)
  const sec = seconds % 60
  return `${min.toString().padStart(2, '0')}:${sec.toString().padStart(2, '0')}`
}

// 获取状态类型
const getStatusType = (status: string) => {
  const types: Record<string, string> = {
    'PENDING': 'info',
    'PUBLISHED': 'success',
    'REJECTED': 'danger',
    'ARCHIVED': 'warning'
  }
  return types[status] || 'info'
}

// 获取状态标签
const getStatusLabel = (status: string) => {
  const labels: Record<string, string> = {
    'PENDING': '待审核',
    'PUBLISHED': '已发布',
    'REJECTED': '已拒绝',
    'ARCHIVED': '已归档'
  }
  return labels[status] || status
}

onMounted(() => {
  fetchVideos()
})
</script>

<style scoped>
.my-videos {
  padding: 0;
}

.search-card {
  margin-bottom: 20px;
}

.search-form :deep(.el-input) {
  width: 220px;
}

.search-form :deep(.el-select) {
  width: 180px;
}

.list-card {
  min-height: 500px;
}

.video-cover {
  width: 100px;
  height: 56px;
  border-radius: 4px;
  background-color: #f5f7fa;
  display: flex;
  justify-content: center;
  align-items: center;
}

.image-slot {
  display: flex;
  justify-content: center;
  align-items: center;
  width: 100%;
  height: 100%;
  color: #909399;
  font-size: 20px;
}

.pagination-container {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}

.video-player-container {
  width: 100%;
  background-color: #000;
  border-radius: 4px;
  overflow: hidden;
}

.video-player {
  width: 100%;
  max-height: 500px;
  display: block;
}
</style>