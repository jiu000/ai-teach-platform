<template>
  <div class="enrollment-management">
    <el-card>
      <template #header>
        <div class="card-header">
          <h3>选课申请管理</h3>
        </div>
      </template>

      <!-- 筛选栏 -->
      <div class="filter-bar">
        <el-select v-model="query.courseId" placeholder="选择课程" clearable @change="handleSearch" style="width: 240px">
          <el-option v-for="c in myCourses" :key="c.id" :label="c.courseName" :value="c.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="申请状态" clearable @change="handleSearch" style="width: 140px">
          <el-option label="待审批" value="待审批" />
          <el-option label="已通过" value="已通过" />
          <el-option label="已拒绝" value="已拒绝" />
        </el-select>
        <el-button type="primary" @click="handleSearch">
          <el-icon><Search /></el-icon>
          查询
        </el-button>
      </div>

      <!-- 数据表格 -->
      <el-table :data="enrollments" v-loading="loading" stripe>
        <el-table-column prop="courseName" label="课程名称" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">
            <a class="course-link" @click.stop="goToCourse(row.courseId)">{{ row.courseName }}</a>
          </template>
        </el-table-column>
        <el-table-column prop="studentName" label="学生" min-width="100" />
        <el-table-column prop="applyReason" label="申请理由" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">
            {{ row.applyReason || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag
              :type="row.status === '已通过' ? 'success' : row.status === '已拒绝' ? 'danger' : 'warning'"
              effect="dark"
              size="small"
            >
              {{ row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="申请时间" width="170">
          <template #default="{ row }">
            {{ formatDate(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column prop="reviewerName" label="审批人" width="100">
          <template #default="{ row }">
            {{ row.reviewerName || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" align="center" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === '待审批'">
              <el-button type="success" size="small" @click="handleReview(row, true)">通过</el-button>
              <el-button type="danger" size="small" @click="openRejectDialog(row)">拒绝</el-button>
            </template>
            <span v-else class="reviewed-text">已处理</span>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-wrapper" v-if="total > 0">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          background
          @size-change="fetchEnrollments"
          @current-change="fetchEnrollments"
        />
      </div>
    </el-card>

    <!-- 拒绝理由对话框 -->
    <el-dialog v-model="rejectDialogVisible" title="拒绝选课申请" width="450px" destroy-on-close>
      <p style="margin: 0 0 12px; color: var(--color-text-secondary)">
        确定拒绝 <strong>{{ rejectTarget?.studentName }}</strong> 对 <strong>{{ rejectTarget?.courseName }}</strong> 的选课申请？
      </p>
      <el-input
        v-model="rejectReason"
        type="textarea"
        :rows="3"
        placeholder="请输入拒绝理由（选填）"
        maxlength="500"
        show-word-limit
      />
      <template #footer>
        <el-button @click="rejectDialogVisible = false">取消</el-button>
        <el-button type="danger" :loading="reviewLoading" @click="confirmReject">确认拒绝</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { courseEnrollmentApi, courseApi } from '@/api'
import type { CourseEnrollment, Course } from '@/types'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const isAdmin = computed(() => userStore.isAdmin)

const loading = ref(false)
const enrollments = ref<CourseEnrollment[]>([])
const myCourses = ref<Course[]>([])
const total = ref(0)

const query = reactive({
  courseId: undefined as number | undefined,
  status: undefined as string | undefined,
  pageNum: 1,
  pageSize: 10
})

// 拒绝对话框
const rejectDialogVisible = ref(false)
const rejectTarget = ref<CourseEnrollment | null>(null)
const rejectReason = ref('')
const reviewLoading = ref(false)

const fetchMyCourses = async () => {
  try {
    // 教师只查自己的课程，管理员查所有
    const params: any = { pageNum: 1, pageSize: 100 }
    if (!isAdmin.value) {
      params.teacherId = userStore.userInfo?.id
    }
    const res = await courseApi.getCourses(params)
    if (res.code === 200) {
      myCourses.value = res.data.records
    }
  } catch { /* ignore */ }
}

const fetchEnrollments = async () => {
  loading.value = true
  try {
    const res = await courseEnrollmentApi.getEnrollments({
      courseId: query.courseId,
      status: query.status as any,
      pageNum: query.pageNum,
      pageSize: query.pageSize
    })
    if (res.code === 200) {
      enrollments.value = res.data.records
      total.value = res.data.total
    }
  } catch { /* ignore */ } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  query.pageNum = 1
  fetchEnrollments()
}

const handleReview = async (row: CourseEnrollment, approved: boolean) => {
  reviewLoading.value = true
  try {
    const res = await courseEnrollmentApi.review(row.id, { approved })
    if (res.code === 200) {
      ElMessage.success(approved ? '已通过该申请' : '已拒绝该申请')
      await fetchEnrollments()
    }
  } catch { /* ignore */ } finally {
    reviewLoading.value = false
  }
}

const openRejectDialog = (row: CourseEnrollment) => {
  rejectTarget.value = row
  rejectReason.value = ''
  rejectDialogVisible.value = true
}

const confirmReject = async () => {
  if (!rejectTarget.value) return
  reviewLoading.value = true
  try {
    const res = await courseEnrollmentApi.review(rejectTarget.value.id, {
      approved: false,
      rejectReason: rejectReason.value || undefined
    })
    if (res.code === 200) {
      ElMessage.success('已拒绝该申请')
      rejectDialogVisible.value = false
      await fetchEnrollments()
    }
  } catch { /* ignore */ } finally {
    reviewLoading.value = false
  }
}

const goToCourse = (courseId: number) => {
  router.push(`/course/${courseId}`)
}

const formatDate = (dateStr: string) => {
  if (!dateStr) return '-'
  const d = new Date(dateStr)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')} ${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
}

onMounted(() => {
  fetchMyCourses()
  fetchEnrollments()
})
</script>

<style scoped>
.enrollment-management {
  padding: 0;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.card-header h3 {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
}

.filter-bar {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.pagination-wrapper {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

.reviewed-text {
  color: var(--color-text-muted);
  font-size: 13px;
}

.course-link {
  color: var(--color-primary, #6366F1);
  cursor: pointer;
  text-decoration: none;
  transition: color 0.2s;
}

.course-link:hover {
  color: var(--color-primary-light, #818CF8);
  text-decoration: underline;
}

/* Glass table dark theme */
:deep(.el-table) {
  background-color: transparent !important;
  --el-table-bg-color: transparent;
  --el-table-tr-bg-color: transparent;
  --el-table-header-bg-color: rgba(255, 255, 255, 0.05);
  --el-table-row-hover-bg-color: rgba(99, 102, 241, 0.08);
  --el-table-border-color: var(--color-border);
  --el-table-text-color: var(--color-text-primary);
  --el-table-header-text-color: var(--color-text-primary);
  color: var(--color-text-primary);
}

:deep(.el-table--striped .el-table__body tr.el-table__row--striped td.el-table__cell) {
  background: rgba(255, 255, 255, 0.03) !important;
}

:deep(.el-table__inner-wrapper::before) {
  display: none;
}

:deep(.el-table td.el-table__cell),
:deep(.el-table th.el-table__cell.is-leaf) {
  border-bottom: 1px solid var(--color-border);
}

:deep(.el-table th.el-table__cell) {
  background: rgba(255, 255, 255, 0.05) !important;
  color: var(--color-text-primary) !important;
  font-weight: 600;
}
</style>
