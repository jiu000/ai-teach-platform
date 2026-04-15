<template>
  <div class="my-courses">
    <!-- 搜索栏 -->
    <el-card class="search-card">
      <el-form :inline="true" :model="searchForm" class="search-form">
        <el-form-item label="课程名称">
          <el-input v-model="searchForm.keyword" placeholder="请输入课程名称" clearable @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="科目">
          <el-select v-model="searchForm.subject" placeholder="全部科目" clearable>
            <el-option v-for="s in subjects" :key="s.subjectCode" :label="s.subjectName" :value="s.subjectName" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchForm.status" placeholder="全部状态" clearable>
            <el-option label="草稿" value="DRAFT" />
            <el-option label="已发布" value="PUBLISHED" />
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
          <el-button type="success" @click="$router.push('/teacher/course/create')">
            <el-icon><Plus /></el-icon>
            创建课程
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 课程列表 -->
    <el-card class="list-card">
      <el-table v-loading="loading" :data="courses" style="width: 100%" border>
        <el-table-column prop="courseCode" label="课程代码" width="130" />
        <el-table-column prop="courseName" label="课程名称" min-width="180" show-overflow-tooltip />
        <el-table-column prop="subject" label="科目" width="120" />
        <el-table-column prop="episodeCount" label="集数" width="80" align="center" />
        <el-table-column label="总时长" width="100" align="center">
          <template #default="{ row }">
            {{ formatDuration(row.totalDuration) }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="170" align="center">
          <template #default="{ row }">
            {{ formatTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right" align="center">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="handleEdit(row)">
              编辑
            </el-button>
            <el-button
              v-if="row.status === 'DRAFT'"
              type="success" link size="small"
              @click="handlePublish(row)"
            >
              发布
            </el-button>
            <el-button
              v-if="row.status === 'PUBLISHED'"
              type="warning" link size="small"
              @click="handleArchive(row)"
            >
              归档
            </el-button>
            <el-button
              v-if="row.status !== 'PUBLISHED'"
              type="danger" link size="small"
              @click="handleDelete(row)"
            >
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
  </div>
</template>
<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { courseApi, subjectApi } from '@/api'
import type { Course, CourseStatus, Subject } from '@/types'
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import dayjs from 'dayjs'

const router = useRouter()
const userStore = useUserStore()
const isAdmin = computed(() => userStore.isAdmin)

// 科目列表
const subjects = ref<Subject[]>([])

// 搜索表单
const searchForm = reactive({
  keyword: '',
  subject: '' as string,
  status: '' as CourseStatus | ''
})

// 列表数据
const loading = ref(false)
const courses = ref<Course[]>([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

// 获取科目列表
const fetchSubjects = async () => {
  try {
    const res = await subjectApi.getActiveSubjects()
    if (res.code === 200) {
      subjects.value = res.data
    }
  } catch {
    // ignore
  }
}

// 获取课程列表
const fetchCourses = async () => {
  loading.value = true
  try {
    const res = await courseApi.getCourses({
      keyword: searchForm.keyword || undefined,
      subject: searchForm.subject || undefined,
      status: (searchForm.status as CourseStatus) || undefined,
      teacherId: !isAdmin.value ? userStore.userInfo?.id : undefined,
      pageNum: currentPage.value,
      pageSize: pageSize.value
    })
    if (res.code === 200) {
      courses.value = res.data.records
      total.value = res.data.total
    }
  } catch {
    ElMessage.error('获取课程列表失败')
  } finally {
    loading.value = false
  }
}
// 搜索
const handleSearch = () => {
  currentPage.value = 1
  fetchCourses()
}

// 重置
const resetSearch = () => {
  searchForm.keyword = ''
  searchForm.subject = ''
  searchForm.status = ''
  handleSearch()
}

// 分页
const handleSizeChange = (val: number) => {
  pageSize.value = val
  fetchCourses()
}

const handleCurrentChange = (val: number) => {
  currentPage.value = val
  fetchCourses()
}

// 编辑课程
const handleEdit = (row: Course) => {
  router.push(`/teacher/course/edit/${row.id}`)
}

// 发布课程
const handlePublish = async (row: Course) => {
  try {
    await ElMessageBox.confirm('确定要发布这门课程吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await courseApi.publishCourse(row.id)
    ElMessage.success('发布成功')
    fetchCourses()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('发布失败')
    }
  }
}

// 归档课程
const handleArchive = async (row: Course) => {
  try {
    await ElMessageBox.confirm('确定要归档这门课程吗？归档后学生将无法选课。', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await courseApi.archiveCourse(row.id)
    ElMessage.success('归档成功')
    fetchCourses()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('归档失败')
    }
  }
}

// 删除课程
const handleDelete = async (row: Course) => {
  try {
    await ElMessageBox.confirm('确定要删除这门课程吗？删除后无法恢复！', '警告', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'error'
    })
    await courseApi.deleteCourse(row.id)
    ElMessage.success('删除成功')
    fetchCourses()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

// 格式化总时长
const formatDuration = (seconds: number) => {
  if (!seconds) return '-'
  const h = Math.floor(seconds / 3600)
  const m = Math.floor((seconds % 3600) / 60)
  return h > 0 ? `${h}小时${m}分钟` : `${m}分钟`
}

// 格式化时间
const formatTime = (time: string) => {
  return dayjs(time).format('YYYY-MM-DD HH:mm')
}

// 状态类型
const getStatusType = (status: string) => {
  const types: Record<string, string> = {
    'DRAFT': 'info',
    'PUBLISHED': 'success',
    'ARCHIVED': 'warning'
  }
  return types[status] || 'info'
}

// 状态标签
const getStatusLabel = (status: string) => {
  const labels: Record<string, string> = {
    'DRAFT': '草稿',
    'PUBLISHED': '已发布',
    'ARCHIVED': '已归档'
  }
  return labels[status] || status
}

onMounted(() => {
  fetchSubjects()
  fetchCourses()
})
</script>

<style scoped>
.my-courses {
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

.pagination-container {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}
</style>
