<template>
  <div class="course-management glass-panel fade-in">
    <div class="page-header">
      <h2>课程管理</h2>
      <div class="header-actions">
        <el-input
          v-model="queryParams.keyword"
          placeholder="搜索课程名称"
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
          v-model="queryParams.subject"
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
            :value="subject.subjectName"
          />
        </el-select>

        <el-select
          v-model="queryParams.status"
          placeholder="课程状态"
          clearable
          class="glass-select"
          @change="handleSearch"
          teleported
        >
          <el-option label="草稿" value="DRAFT" />
          <el-option label="已发布" value="PUBLISHED" />
          <el-option label="已归档" value="ARCHIVED" />
        </el-select>

        <el-button type="primary" class="glass-button" @click="handleSearch">
          搜索
        </el-button>
        <el-button type="success" class="glass-button success" @click="handleCreate">
          <el-icon><Plus /></el-icon>
          发布课程
        </el-button>
      </div>
    </div>

    <div class="table-container">
      <el-table
        :data="courses"
        v-loading="loading"
        style="width: 100%"
        class="glass-table"
        :header-cell-style="getTableHeaderStyle()"
        :row-style="{ background: 'transparent' }"
      >
        <el-table-column type="index" label="#" width="60" />
        <el-table-column prop="courseCode" label="课程代码" width="120" show-overflow-tooltip />
        <el-table-column prop="courseName" label="课程名称" min-width="180" show-overflow-tooltip />
        <el-table-column prop="subject" label="学科" width="120">
          <template #default="{ row }">
            <el-tag effect="dark" class="glass-tag">{{ row.subject || '-' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="episodeCount" label="集数" width="80" align="center" />
        <el-table-column prop="totalDuration" label="总时长" width="100">
          <template #default="{ row }">
            {{ formatDuration(row.totalDuration) }}
          </template>
        </el-table-column>
        <el-table-column prop="teacherName" label="教师" width="120" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" effect="dark" size="small" class="glass-tag">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="170">
          <template #default="{ row }">
            {{ formatDate(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <div class="action-buttons">
              <el-button link type="primary" size="small" @click="handleEdit(row)">
                编辑
              </el-button>
              <el-button link type="primary" size="small" @click="handlePublish(row)" v-if="row.status === 'DRAFT'">
                发布
              </el-button>
              <el-button link type="warning" size="small" @click="handleArchive(row)" v-if="row.status === 'PUBLISHED'">
                归档
              </el-button>
              <el-popconfirm
                title="确定要删除这个课程吗？删除后无法恢复！"
                @confirm="handleDelete(row)"
                confirm-button-text="删除"
                cancel-button-text="取消"
                confirm-button-type="danger"
              >
                <template #reference>
                  <el-button link type="danger" size="small" v-if="row.status !== 'PUBLISHED'">删除</el-button>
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
        @size-change="fetchCourses"
        @current-change="fetchCourses"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { courseApi, subjectApi } from '@/api'
import type { Course, Subject } from '@/types'
import { Search, Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import dayjs from 'dayjs'

const router = useRouter()

const loading = ref(false)
const courses = ref<Course[]>([])
const subjects = ref<Subject[]>([])

const queryParams = reactive({
  keyword: '',
  subject: '' as string | undefined,
  status: '' as string | undefined
})

const pagination = reactive({
  current: 1,
  size: 10,
  total: 0
})

const getTableHeaderStyle = () => ({
  background: 'rgba(255, 255, 255, 0.05)',
  color: '#fff',
  fontWeight: '600'
})

const fetchSubjects = async () => {
  try {
    const res = await subjectApi.getActiveSubjects()
    subjects.value = res.data || []
  } catch { /* ignore */ }
}

const fetchCourses = async () => {
  loading.value = true
  try {
    const res = await courseApi.getCourses({
      pageNum: pagination.current,
      pageSize: pagination.size,
      keyword: queryParams.keyword || undefined,
      subject: queryParams.subject || undefined,
      status: queryParams.status as any || undefined
    })
    courses.value = res.data.records
    pagination.total = res.data.total
  } catch {
    ElMessage.error('获取课程列表失败')
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.current = 1
  fetchCourses()
}

const handleCreate = () => {
  router.push('/admin/course/create')
}

const handleEdit = (row: Course) => {
  router.push(`/admin/course/edit/${row.id}`)
}
  
const handlePublish = async (row: Course) => {
  try {
    await courseApi.publishCourse(row.id)
    ElMessage.success('发布成功')
    fetchCourses()
  } catch {
    ElMessage.error('发布失败')
  }
}

const handleArchive = async (row: Course) => {
  try {
    await courseApi.archiveCourse(row.id)
    ElMessage.success('归档成功')
    fetchCourses()
  } catch {
    ElMessage.error('归档失败')
  }
}

const handleDelete = async (row: Course) => {
  try {
    await courseApi.deleteCourse(row.id)
    ElMessage.success('删除成功')
    fetchCourses()
  } catch {
    ElMessage.error('删除失败')
  }
}

const formatDate = (date: string) => dayjs(date).format('YYYY-MM-DD HH:mm')

const formatDuration = (seconds: number) => {
  if (!seconds) return '-'
  const h = Math.floor(seconds / 3600)
  const m = Math.floor((seconds % 3600) / 60)
  return h > 0 ? `${h}小时${m}分钟` : `${m}分钟`
}

const getStatusType = (status: string) => {
  const map: Record<string, string> = { DRAFT: 'info', PUBLISHED: 'success', ARCHIVED: 'warning' }
  return map[status] || 'info'
}

const getStatusLabel = (status: string) => {
  const map: Record<string, string> = { DRAFT: '草稿', PUBLISHED: '已发布', ARCHIVED: '已归档' }
  return map[status] || status
}

onMounted(() => {
  fetchSubjects()
  fetchCourses()
})
</script>

<style scoped>
.course-management {
  padding: 24px;
  border-radius: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  flex-wrap: wrap;
  gap: 16px;
}

.page-header h2 {
  margin: 0;
  font-size: 22px;
  font-weight: 700;
  color: var(--color-text-primary);
}

.header-actions {
  display: flex;
  gap: 12px;
  align-items: center;
  flex-wrap: wrap;
}

.search-input {
  width: 220px;
}

.table-container {
  border-radius: 16px;
  overflow: hidden;
  border: 1px solid var(--color-border);
}

.action-buttons {
  display: flex;
  gap: 4px;
}

.pagination-container {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}

:deep(.glass-table) {
  background: transparent !important;
  --el-table-bg-color: transparent;
  --el-table-tr-bg-color: transparent;
  --el-table-header-bg-color: transparent;
  --el-table-border-color: var(--color-border);
  --el-table-text-color: var(--color-text-primary);
}

:deep(.el-table__row:hover > td) {
  background-color: rgba(99, 102, 241, 0.08) !important;
}

:deep(.glass-tag) {
  border: none;
}

:deep(.el-pagination.is-background .el-pager li),
:deep(.el-pagination.is-background .btn-prev),
:deep(.el-pagination.is-background .btn-next) {
  background-color: var(--color-bg-glass);
  color: var(--color-text-primary);
  border: 1px solid var(--color-border);
}

:deep(.el-select-dropdown__item) {
  color: #333;
}
</style>
