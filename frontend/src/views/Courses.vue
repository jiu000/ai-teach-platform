<template>
  <MainLayout>
    <div class="courses-container">
      <!-- Background Elements -->
      <div class="mesh-blob blob-1"></div>
      <div class="mesh-blob blob-2"></div>

      <!-- Filter Section -->
      <div class="glass-card filter-card">
        <div class="filter-header">
          <h2 class="page-title">课程中心</h2>
          <p class="page-subtitle">发现优质课程，开启学习之旅</p>
        </div>

        <div class="filter-controls">
          <el-input
            v-model="query.keyword"
            placeholder="搜索课程名称..."
            :prefix-icon="Search"
            clearable
            class="search-input"
            @keyup.enter="handleSearch"
            size="large"
          />

          <el-select
            v-model="query.subject"
            placeholder="选择科目"
            clearable
            class="subject-select"
            size="large"
            @change="handleSearch"
          >
            <el-option v-for="item in subjects" :key="item.subjectCode" :label="item.subjectName" :value="item.subjectName" />
          </el-select>

          <el-button type="primary" size="large" @click="handleSearch" class="search-btn">
            <el-icon><Search /></el-icon>
            搜索
          </el-button>
        </div>
      </div>
      <!-- Course Grid -->
      <div class="course-grid" v-loading="loading">
        <template v-if="courses.length > 0">
          <div
            v-for="course in courses"
            :key="course.id"
            class="glass-card course-card"
            @click="viewCourse(course)"
          >
            <div class="course-cover">
              <img v-if="course.coverImage" :src="course.coverImage" alt="cover" loading="lazy" />
              <div v-else class="cover-placeholder">
                <el-icon :size="40"><Reading /></el-icon>
              </div>
              <div class="course-status-badge">
                <el-tag :type="course.status === 'PUBLISHED' ? 'success' : 'info'" size="small" effect="dark">
                  {{ course.status === 'PUBLISHED' ? '进行中' : '已归档' }}
                </el-tag>
              </div>
            </div>
            <div class="course-info">
              <div class="course-header">
                <el-tag size="small" effect="dark" class="subject-tag">{{ course.subject }}</el-tag>
                <span class="course-code">{{ course.courseCode }}</span>
              </div>
              <h3 class="course-name">{{ course.courseName }}</h3>
              <p class="course-desc">{{ course.description || '暂无描述' }}</p>
              <div class="course-meta">
                <div class="meta-left">
                  <span class="meta-item">
                    <el-icon><VideoPlay /></el-icon>
                    {{ course.episodeCount || 0 }} 集
                  </span>
                  <span class="meta-item" v-if="course.totalDuration">
                    <el-icon><Clock /></el-icon>
                    {{ formatDuration(course.totalDuration) }}
                  </span>
                </div>
                <div class="meta-right">
                  <span class="teacher-name">{{ course.teacherName }}</span>
                </div>
              </div>
              <!-- 选课申请按钮 (仅学生角色且未获得权限时显示) -->
              <div class="enroll-action" v-if="isStudent">
                <el-button
                  v-if="!enrollmentMap[course.id]"
                  type="primary"
                  size="small"
                  plain
                  class="enroll-btn"
                  @click.stop="handleApply(course)"
                  :loading="applyLoadingId === course.id"
                >
                  申请选课
                </el-button>
                <el-tag
                  v-else-if="enrollmentMap[course.id] === 'PENDING'"
                  type="warning" size="small" effect="dark"
                >待审批</el-tag>
                <el-tag
                  v-else-if="enrollmentMap[course.id] === 'APPROVED'"
                  type="success" size="small" effect="dark"
                >已通过</el-tag>
                <el-tag
                  v-else-if="enrollmentMap[course.id] === 'REJECTED'"
                  type="danger" size="small" effect="dark"
                >已拒绝</el-tag>
              </div>
            </div>
          </div>
        </template>

        <div v-else-if="!loading" class="empty-state">
          <el-empty description="暂无相关课程" />
        </div>
      </div>

      <!-- Pagination -->
      <div class="pagination-container" v-if="total > 0">
        <el-pagination
          v-model:current-page="pagination.current"
          v-model:page-size="pagination.size"
          :total="total"
          :page-sizes="[12, 24, 48]"
          layout="total, prev, pager, next"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
          background
        />
      </div>
    </div>
  </MainLayout>
</template>
<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { Search, Reading, VideoPlay, Clock } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import MainLayout from '@/components/MainLayout.vue'
import { courseApi, subjectApi, courseEnrollmentApi } from '@/api'
import type { Course, Subject } from '@/types'
import { CourseStatus } from '@/types'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const courses = ref<Course[]>([])
const subjects = ref<Subject[]>([])
const total = ref(0)

const isStudent = computed(() => userStore.userInfo?.userType === 'STUDENT')

// 存储每门课程的申请状态: courseId -> status
const enrollmentMap = ref<Record<number, string>>({})
const applyLoadingId = ref<number | null>(null)

const pagination = reactive({ current: 1, size: 12 })
const query = reactive({ keyword: '', subject: '' as string })

const fetchSubjects = async () => {
  try {
    const res = await subjectApi.getActiveSubjects()
    if (res.code === 200) subjects.value = res.data
  } catch { /* ignore */ }
}

const fetchCourses = async () => {
  loading.value = true
  try {
    const res = await courseApi.getCourses({
      keyword: query.keyword || undefined,
      subject: query.subject || undefined,
      status: CourseStatus.PUBLISHED,
      pageNum: pagination.current,
      pageSize: pagination.size
    })
    if (res.code === 200) {
      courses.value = res.data.records
      total.value = res.data.total
    }
  } catch { /* ignore */ } finally {
    loading.value = false
  }
}

const handleSearch = () => { pagination.current = 1; fetchCourses() }
const handleSizeChange = (val: number) => { pagination.size = val; fetchCourses() }
const handleCurrentChange = (val: number) => { pagination.current = val; fetchCourses() }
const viewCourse = (course: Course) => { router.push(`/course/${course.id}`) }

// 获取学生的选课申请状态
const fetchMyEnrollments = async () => {
  if (!isStudent.value) return
  try {
    const res = await courseEnrollmentApi.getMyEnrollments({ pageNum: 1, pageSize: 100 })
    if (res.code === 200) {
      const map: Record<number, string> = {}
      for (const item of res.data.records) {
        map[item.courseId] = item.status
      }
      enrollmentMap.value = map
    }
  } catch { /* ignore */ }
}

// 申请选课
const handleApply = async (course: Course) => {
  applyLoadingId.value = course.id
  try {
    const res = await courseEnrollmentApi.apply({ courseId: course.id })
    if (res.code === 200) {
      ElMessage.success('选课申请已提交')
      enrollmentMap.value[course.id] = 'PENDING'
    }
  } catch { /* ignore */ } finally {
    applyLoadingId.value = null
  }
}

const formatDuration = (seconds: number) => {
  const h = Math.floor(seconds / 3600)
  const m = Math.floor((seconds % 3600) / 60)
  return h > 0 ? `${h}小时${m}分钟` : `${m}分钟`
}

onMounted(() => { fetchSubjects(); fetchCourses(); fetchMyEnrollments() })
</script>
<style scoped>
.courses-container {
  max-width: 1200px;
  margin: 100px auto 40px;
  padding: 0 20px;
  position: relative;
}

.mesh-blob {
  position: absolute;
  filter: blur(90px);
  opacity: 0.4;
  z-index: -1;
  border-radius: 50%;
}

.blob-1 {
  top: -50px;
  left: -100px;
  width: 400px;
  height: 400px;
  background: radial-gradient(circle, #818CF8, #C7D2FE);
}

.blob-2 {
  bottom: 10%;
  right: -100px;
  width: 300px;
  height: 300px;
  background: radial-gradient(circle, #34D399, #A7F3D0);
}

.filter-card {
  padding: 40px;
  margin-bottom: 30px;
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(20px);
  border-radius: 24px;
  border: 1px solid rgba(255, 255, 255, 0.6);
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.05);
}

.filter-header {
  text-align: center;
  margin-bottom: 30px;
}
.page-title {
  font-size: 32px;
  font-weight: 800;
  color: #1E293B;
  margin: 0 0 8px;
  background: linear-gradient(135deg, #1E293B 0%, #475569 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.page-subtitle {
  color: #64748B;
  font-size: 16px;
}

.filter-controls {
  display: flex;
  gap: 16px;
  max-width: 800px;
  margin: 0 auto;
}

.search-input { flex: 2; }
.subject-select { flex: 1; }

/* Course Grid */
.course-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 24px;
}

.course-card {
  background: var(--color-bg-glass);
  backdrop-filter: blur(var(--blur-md));
  border: 1px solid var(--color-border);
  border-radius: 16px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.06);
}

:root.light .course-card {
  background: rgba(255, 255, 255, 0.8);
  border: 1px solid rgba(99, 102, 241, 0.1);
}

:root.dark .course-card {
  background: rgba(30, 30, 50, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.1);
}

.course-card:hover {
  transform: translateY(-6px);
  box-shadow: 0 12px 40px rgba(99, 102, 241, 0.15);
  border-color: rgba(99, 102, 241, 0.3);
}
.course-cover {
  height: 160px;
  overflow: hidden;
  position: relative;
}

.course-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.course-card:hover .course-cover img {
  transform: scale(1.05);
}

.cover-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #6366F1 0%, #8B5CF6 100%);
  color: rgba(255, 255, 255, 0.6);
}

.course-status-badge {
  position: absolute;
  top: 12px;
  right: 12px;
}

.course-info {
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.course-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.subject-tag {
  border: none;
  background: linear-gradient(135deg, #6366F1, #8B5CF6);
}

.course-code {
  font-size: 12px;
  color: var(--color-text-muted);
  font-family: monospace;
}

.course-name {
  font-size: 17px;
  font-weight: 700;
  color: var(--color-text-primary);
  margin: 0;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.course-desc {
  font-size: 14px;
  color: var(--color-text-secondary);
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  margin: 0;
}

.course-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 12px;
  border-top: 1px solid var(--color-border);
  font-size: 13px;
  color: var(--color-text-muted);
}

.meta-left {
  display: flex;
  gap: 12px;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 4px;
}

.teacher-name {
  font-weight: 500;
  color: var(--color-text-secondary);
}

/* Enroll Action */
.enroll-action {
  padding-top: 10px;
  border-top: 1px solid var(--color-border);
  display: flex;
  justify-content: flex-end;
}

.enroll-btn {
  border-radius: 8px;
}

.pagination-container {
  margin-top: 40px;
  display: flex;
  justify-content: center;
}

.empty-state {
  grid-column: 1 / -1;
  padding: 60px 0;
  text-align: center;
}

/* Element Plus overrides */
:deep(.el-input__wrapper),
:deep(.el-select__wrapper) {
  background-color: rgba(255, 255, 255, 0.5);
  box-shadow: none !important;
  border: 1px solid rgba(203, 213, 225, 0.6);
  border-radius: 12px;
  padding: 8px 16px;
  transition: all 0.3s ease;
}

:deep(.el-input__wrapper:hover),
:deep(.el-input__wrapper.is-focus),
:deep(.el-select__wrapper:hover),
:deep(.el-select__wrapper.is-focused) {
  background-color: #fff;
  border-color: #6366F1;
  box-shadow: 0 0 0 4px rgba(99, 102, 241, 0.1) !important;
}

:deep(.el-pagination.is-background .el-pager li:not(.is-disabled).is-active) {
  background-color: #6366F1;
}

@media (max-width: 1024px) {
  .course-grid { grid-template-columns: repeat(2, 1fr); }
}

@media (max-width: 768px) {
  .filter-controls { flex-direction: column; }
  .course-grid { grid-template-columns: 1fr; }
}
</style>
