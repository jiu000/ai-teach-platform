<template>
  <div class="video-management glass-panel fade-in">
    <div class="page-header">
      <h2>视频管理</h2>
      <div class="header-actions">
        <el-input
          v-model="queryParams.keyword"
          placeholder="搜索视频标题"
          clearable
          class="glass-input search-input"
          @clear="handleSearch"
          @keyup.enter="handleSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        
        <el-select
          v-model="queryParams.subjectId"
          placeholder="选择学科"
          clearable
          class="glass-select"
          @change="handleSearch"
          teleported
        >
          <el-option
            v-for="subject in subjects"
            :key="subject.id"
            :label="subject.subjectName"
            :value="subject.id"
          />
        </el-select>

        <el-button type="primary" class="glass-button" @click="handleSearch">
          搜索
        </el-button>
        <el-button type="success" class="glass-button success" @click="handleAdd">
          <el-icon><Plus /></el-icon>
          添加视频
        </el-button>
      </div>
    </div>

    <div class="table-container">
      <el-table 
        :data="videos" 
        v-loading="loading" 
        style="width: 100%"
        class="glass-table"
        :header-cell-style="getTableHeaderStyle()"
        :row-style="{ background: 'transparent' }"
      >
        <el-table-column type="index" label="#" width="60" />
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
<!--        todo-->
        <el-table-column prop="subjectName" label="学科" width="120">
          <template #default="{ row }">
            <el-tag effect="dark" class="glass-tag">{{ row.subjectName || '-' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="duration" label="时长" width="100">
           <template #default="{ row }">
            {{ formatDuration(row.duration) }}
          </template>
        </el-table-column>
        <el-table-column prop="viewCount" label="浏览量" width="100" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'PUBLISHED' ? 'success' : 'info'" effect="dark" size="small" class="glass-tag">
              {{ row.status === 'PUBLISHED' ? '已发布' : '草稿' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="170">
          <template #default="{ row }">
            {{ formatDate(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <div class="action-buttons">
              <el-button link type="primary" size="small" @click="handleEdit(row)">
                编辑
              </el-button>
              <el-popconfirm
                title="确定要删除这个视频吗？"
                @confirm="handleDelete(row)"
                confirm-button-text="删除"
                cancel-button-text="取消"
                confirm-button-type="danger"
              >
                <template #reference>
                  <el-button link type="danger" size="small">删除</el-button>
                </template>
              </el-popconfirm>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="pagination-container">
      <el-pagination
        v-model:current-page="pagination.current"
        v-model:page-size="pagination.size"
        :page-sizes="[10, 20, 50]"
        :total="pagination.total"
        layout="total, sizes, prev, pager, next, jumper"
        background
        @size-change="fetchVideos"
        @current-change="fetchVideos"
      />
    </div>

    <!-- 添加/编辑视频对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑视频' : '添加视频'"
      width="800px"
      class="glass-dialog"
      append-to-body
      top="5vh"
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="80px"
        class="glass-form"
      >
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入视频标题" class="glass-input" />
        </el-form-item>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="学科" prop="subjectId">
              <el-select
                v-model="form.subjectId"
                placeholder="选择学科"
                style="width: 100%"
                class="glass-select"
                clearable
                filterable
                teleported
              >
                <el-option
                  v-for="subject in subjects"
                  :key="subject.id"
                  :label="subject.subjectName"
                  :value="subject.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-select v-model="form.status" placeholder="选择状态" style="width: 100%" class="glass-select">
                <el-option label="发布" value="PUBLISHED" />
                <el-option label="草稿" value="DRAFT" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="时长" prop="duration">
              <el-input-number v-model="form.duration" :min="0" placeholder="秒" style="width: 100%" class="glass-input" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="视频文件" prop="videoUrl">
          <FileUpload
            module="video"
            :initial-value="form.videoUrl"
            @success="handleVideoSuccess"
            @delete="handleVideoRemove"
            accept="video/*"
            tip="支持 MP4, AVI, MOV 等格式，最大 500MB"
          />
          <div v-if="form.videoUrl" class="upload-success-tip">
            <el-icon color="#67C23A"><CircleCheckFilled /></el-icon> 视频已上传
          </div>
        </el-form-item>

        <el-form-item label="封面" prop="coverUrl">
          <FileUpload
            module="article-cover"
            :initial-value="form.coverUrl"
            @success="handleCoverSuccess"
            @delete="handleCoverRemove"
            accept="image/*"
            tip="建议尺寸 16:9，支持 JPG, PNG"
          />
          <div v-if="form.coverUrl" class="preview-cover">
             <img :src="form.coverUrl" alt="Cover Preview" />
          </div>
        </el-form-item>

        <el-form-item label="描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            placeholder="请输入视频描述"
            class="glass-input"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false" class="glass-button">取消</el-button>
          <el-button type="primary" @click="handleSave" class="glass-button primary">保存</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Plus, Search, CircleCheckFilled } from '@element-plus/icons-vue'
import { videoApi, subjectApi } from '@/api'
import type { Video, Subject } from '@/types'
import dayjs from 'dayjs'
import FileUpload from '@/components/FileUpload.vue'

const loading = ref(false)
const dialogVisible = ref(false)
const isEdit = ref(false)
const currentVideoId = ref<number | undefined>(undefined)
const videos = ref<Video[]>([])
const subjects = ref<Subject[]>([])

// 组件挂载时加载数据
onMounted(() => {
  fetchSubjects()
  fetchVideos()
})

const queryParams = reactive({
  keyword: '',
  subjectId: undefined as number | undefined
})

const pagination = reactive({
  current: 1,
  size: 10,
  total: 0
})

const formRef = ref<FormInstance>()

const form = reactive({
  title: '',
  description: '',
  videoUrl: '',
  coverUrl: '',
  subjectId: undefined as number | undefined,
  duration: 0,
  status: 'PUBLISHED'
})

const rules: FormRules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  videoUrl: [{ required: true, message: '请输入视频URL', trigger: 'blur' }],
  subjectId: [{ required: true, message: '请选择学科', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

const getTableHeaderStyle = () => {
  return { 
    background: 'rgba(255, 255, 255, 0.05)', /* More transparent for starry background */
    color: '#fff',
    fontWeight: '600'
  }
}

const formatDate = (date: string) => {
  return date ? dayjs(date).format('YYYY-MM-DD HH:mm') : '-'
}

const formatDuration = (seconds: number) => {
  if (!seconds) return '00:00'
  const m = Math.floor(seconds / 60)
  const s = seconds % 60
  return `${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}`
}

const fetchSubjects = async () => {
  try {
    const res = await subjectApi.getActiveSubjects()
    if (res.code === 200 && res.data) {
      subjects.value = res.data
    }
  } catch (error) {
    console.error('获取学科列表失败', error)
  }
}

const fetchVideos = async () => {
  loading.value = true
  try {
    const res = await videoApi.getVideos({
      current: pagination.current,
      size: pagination.size,
      keyword: queryParams.keyword,
      subjectId: queryParams.subjectId
    })
    if (res.code === 200 && res.data) {
      videos.value = res.data.records
      pagination.total = res.data.total
    } else {
      videos.value = []
      pagination.total = 0
    }
  } catch (error) {
    console.error('获取视频列表失败', error)
    videos.value = []
    pagination.total = 0
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.current = 1
  fetchVideos()
}

const handleVideoSuccess = (url: string) => {
  form.videoUrl = url
  formRef.value?.clearValidate('videoUrl')
}

const handleVideoRemove = () => {
  form.videoUrl = ''
}

const handleCoverSuccess = (url: string) => {
  form.coverUrl = url
}

const handleCoverRemove = () => {
  form.coverUrl = ''
}

const resetForm = () => {
  form.title = ''
  form.description = ''
  form.videoUrl = ''
  form.coverUrl = ''
  form.subjectId = undefined
  form.duration = 0
  form.status = 'PUBLISHED'
  formRef.value?.clearValidate()
}

const handleAdd = async () => {
  isEdit.value = false
  currentVideoId.value = undefined
  resetForm()
  if (subjects.value.length === 0) {
    await fetchSubjects()
  }
  dialogVisible.value = true
}

const handleEdit = (row: any) => {
  isEdit.value = true
  currentVideoId.value = row.id
  form.title = row.title
  form.description = row.description
  form.videoUrl = row.videoUrl
  form.coverUrl = row.coverUrl
  form.subjectId = row.subjectId ? Number(row.subjectId) : undefined
  form.duration = row.duration || 0
  form.status = row.status
  dialogVisible.value = true
}

const handleSave = async () => {
  if (!formRef.value) return

  await formRef.value.validate(async (valid) => {
    if (valid) {
      try {
        const data = {
          ...form
        }

        if (isEdit.value && currentVideoId.value) {
          await videoApi.updateVideo(currentVideoId.value, data)
          ElMessage.success('更新成功')
        } else {
          await videoApi.createVideo(data)
          ElMessage.success('发布成功')
        }

        dialogVisible.value = false
        fetchVideos()
      } catch (error) {
        // 错误处理
      }
    }
  })
}

const handleDelete = async (row: Video) => {
  try {
    if(row.id){
        await videoApi.deleteVideo(row.id)
        ElMessage.success('视频已删除')
        fetchVideos()
    }
  } catch (error) {
    // ...
  }
}

onMounted(() => {
  fetchSubjects()
  fetchVideos()
})
</script>

<style scoped>
.video-management {
  padding: 24px;
  min-height: calc(100vh - 100px);
  display: flex;
  flex-direction: column;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.page-header h2 {
  color: var(--color-text-primary);
  margin: 0;
  font-size: 24px;
  font-weight: 500;
}

.header-actions {
  display: flex;
  gap: 12px;
  align-items: center;
}

.search-input {
  width: 250px;
}

.glass-select {
  width: 150px;
}

.table-container {
  flex: 1;
  border-radius: 12px;
  overflow: hidden;
  margin-bottom: 20px;
}

.pagination-container {
  display: flex;
  justify-content: flex-end;
  padding: 10px 0;
}

/* Glass table specific overrides */
:deep(.el-table) {
  background-color: transparent !important;
  --el-table-tr-bg-color: transparent;
  --el-table-header-bg-color: rgba(30, 30, 50, 0.3); /* More transparent for starry background */
  --el-table-row-hover-bg-color: rgba(30, 30, 50, 0.2); /* More transparent */
  color: var(--color-text-primary);
}

/* Dark Theme Table */
:root.dark :deep(.el-table) {
  --el-table-header-bg-color: rgba(255, 255, 255, 0.1);
  --el-table-row-hover-bg-color: rgba(255, 255, 255, 0.15);
  color: #F5F3FF;
}

:deep(.el-table__inner-wrapper::before) {
  display: none;
}

:deep(.el-table td.el-table__cell),
:deep(.el-table th.el-table__cell.is-leaf) {
  border-bottom: 1px solid var(--color-border);
}

:deep(.el-pagination.is-background .el-pager li:not(.is-disabled).is-active) {
  background-color: #6366F1;
}

:deep(.el-pagination.is-background .el-pager li) {
  background-color: var(--color-bg-glass);
  color: var(--color-text-primary);
  border: 1px solid var(--color-border);
}

:deep(.el-pagination.is-background .btn-prev),
:deep(.el-pagination.is-background .btn-next) {
  background-color: var(--color-bg-glass);
  color: var(--color-text-primary);
  border: 1px solid var(--color-border);
}

/* Select dropdown style override */
:deep(.el-select-dropdown__item) {
  color: #333; /* Make dropdown items readable */
}

.upload-success-tip {
  margin-top: 0.5rem;
  color: #67C23A;
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-size: 0.9rem;
}

.preview-cover {
  margin-top: 1rem;
  width: 200px;
  aspect-ratio: 16/9;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, 0.3);
}

.preview-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
</style>
