<template>
  <div class="course-editor glass-panel fade-in">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>{{ isEdit ? '编辑课程' : '创建课程' }}</span>
          <el-button @click="$router.push('/admin/courses')">返回列表</el-button>
        </div>
      </template>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="100px"
        class="editor-form"
      >
        <el-form-item label="课程代码" prop="courseCode">
          <el-input v-model="form.courseCode" placeholder="请输入课程代码（全局唯一）" maxlength="50" show-word-limit :disabled="isEdit" />
        </el-form-item>

        <el-form-item label="课程名称" prop="courseName">
          <el-input v-model="form.courseName" placeholder="请输入课程名称" maxlength="200" show-word-limit />
        </el-form-item>

        <el-form-item label="科目" prop="subject">
          <el-select v-model="form.subject" placeholder="请选择科目" style="width: 100%" teleported>
            <el-option v-for="item in subjects" :key="item.subjectCode" :label="item.subjectName" :value="item.subjectName" />
          </el-select>
        </el-form-item>

        <el-form-item label="封面" prop="coverImage">
          <FileUpload
            module="article-cover"
            :initial-value="form.coverImage"
            @success="handleCoverSuccess"
            @delete="handleCoverRemove"
          />
        </el-form-item>

        <el-form-item label="课程描述" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="5" placeholder="请输入课程描述" maxlength="2000" show-word-limit />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleSubmit(false)" :loading="submitting">
            {{ isEdit ? '保存' : '创建并发布' }}
          </el-button>
          <el-button type="info" @click="handleSubmit(true)" :loading="submitting">
            存为草稿
          </el-button>
          <el-button @click="$router.push('/admin/courses')">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 集数管理（仅编辑模式） -->
    <el-card v-if="isEdit" class="episode-card">
      <template #header>
        <div class="card-header">
          <span>集数管理</span>
          <el-button type="primary" size="small" @click="showAddEpisode">
            <el-icon><Plus /></el-icon> 添加集数
          </el-button>
          <el-button type="warning" size="small" @click="showCrawlDialog">
            <el-icon><Download /></el-icon> 一键爬取
          </el-button>
        </div>
      </template>
      <el-table
        :data="episodes"
        style="width: 100%"
        v-loading="episodeLoading"
        class="glass-table"
        :header-cell-style="{ background: 'rgba(255,255,255,0.05)', color: '#fff', fontWeight: '600' }"
        :row-style="{ background: 'transparent' }"
      >
        <el-table-column prop="episodeNumber" label="集号" width="70" align="center" />
        <el-table-column prop="episodeTitle" label="集标题" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">
            {{ row.episodeTitle || row.videoTitle }}
          </template>
        </el-table-column>
        <el-table-column label="时长" width="90" align="center">
          <template #default="{ row }">
            {{ formatEpDuration(row.duration) }}
          </template>
        </el-table-column>
        <el-table-column label="免费" width="70" align="center">
          <template #default="{ row }">
            <el-tag :type="row.isFree ? 'success' : 'info'" size="small" effect="dark">{{ row.isFree ? '是' : '否' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" align="center">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="showEditEpisode(row)">编辑</el-button>
            <el-button type="danger" link size="small" @click="handleRemoveEpisode(row)">移除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!episodeLoading && episodes.length === 0" description="暂无集数，点击上方按钮添加" :image-size="60" />
    </el-card>

    <!-- 添加集数弹窗 -->
    <el-dialog v-model="addEpVisible" title="添加集数" width="600px">
      <el-form :model="addEpForm" label-width="80px">
        <el-form-item label="视频标题" required>
          <el-input v-model="addEpForm.title" placeholder="请输入视频标题" maxlength="200" show-word-limit />
        </el-form-item>
        <el-form-item label="视频文件" required>
          <FileUpload
            module="video"
            @success="(url: string) => addEpForm.videoUrl = url"
            @delete="() => addEpForm.videoUrl = ''"
          />
          <div v-if="addEpForm.videoUrl" style="margin-top: 4px; color: #67C23A; font-size: 12px;">视频已上传</div>
        </el-form-item>
        <el-form-item label="封面图片">
          <FileUpload
            module="article-cover"
            @success="(url: string) => addEpForm.coverUrl = url"
            @delete="() => addEpForm.coverUrl = ''"
          />
        </el-form-item>
        <el-form-item label="视频简介">
          <el-input v-model="addEpForm.description" type="textarea" :rows="3" placeholder="可选" />
        </el-form-item>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="集号">
              <el-input-number v-model="addEpForm.episodeNumber" :min="1" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="时长(秒)">
              <el-input-number v-model="addEpForm.duration" :min="0" placeholder="可选" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="集标题">
          <el-input v-model="addEpForm.episodeTitle" placeholder="可选，默认使用视频标题" />
        </el-form-item>
        <el-form-item label="免费试看">
          <el-switch v-model="addEpForm.isFree" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addEpVisible = false">取消</el-button>
        <el-button type="primary" @click="handleAddEpisode" :loading="epSubmitting">确定</el-button>
      </template>
    </el-dialog>

    <!-- 编辑集数弹窗 -->
    <el-dialog v-model="editEpVisible" title="编辑集数" width="500px">
      <el-form :model="editEpForm" label-width="80px">
        <el-form-item label="集号">
          <el-input-number v-model="editEpForm.episodeNumber" :min="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="集标题">
          <el-input v-model="editEpForm.episodeTitle" placeholder="可选" />
        </el-form-item>
        <el-form-item label="免费试看">
          <el-switch v-model="editEpForm.isFree" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editEpVisible = false">取消</el-button>
        <el-button type="primary" @click="handleUpdateEpisode" :loading="epSubmitting">保存</el-button>
      </template>
    </el-dialog>

    <!-- 一键爬取弹窗 -->
    <el-dialog v-model="crawlVisible" title="一键爬取 Bilibili 视频" width="750px" :close-on-click-modal="false">
      <div v-if="crawlStep === 1">
        <el-form label-width="100px">
          <el-form-item label="合集地址">
            <el-input v-model="crawlUrl" placeholder="请输入 Bilibili 合集/视频 URL" clearable />
          </el-form-item>
        </el-form>
        <div style="text-align: center; margin-top: 10px;">
          <el-button type="primary" @click="handleFetchList" :loading="crawlLoading">获取视频列表</el-button>
        </div>
      </div>
      <div v-if="crawlStep === 2">
        <el-alert type="success" :closable="false" style="margin-bottom: 15px;">
          共获取到 {{ crawlVideos.length }} 个视频，请勾选要导入的视频
        </el-alert>
        <el-table :data="crawlVideos" style="width: 100%" max-height="400" border @selection-change="handleCrawlSelectionChange">
          <el-table-column type="selection" width="45" />
          <el-table-column prop="index" label="序号" width="65" align="center" />
          <el-table-column prop="title" label="视频标题" min-width="250" show-overflow-tooltip />
          <el-table-column label="时长" width="80" align="center">
            <template #default="{ row }">{{ row.duration ? formatEpDuration(row.duration) : '-' }}</template>
          </el-table-column>
        </el-table>
        <div style="margin-top: 10px; display: flex; justify-content: space-between; align-items: center;">
          <span style="color: #909399; font-size: 13px;">已选择 {{ crawlSelected.length }} 个视频</span>
          <div>
            <el-button @click="crawlStep = 1">上一步</el-button>
            <el-button type="primary" @click="handleStartImport" :disabled="crawlSelected.length === 0">开始导入</el-button>
          </div>
        </div>
      </div>
      <div v-if="crawlStep === 3">
        <div style="text-align: center; padding: 20px 0;">
          <el-progress
            :percentage="crawlProgress.total > 0 ? Math.round(((crawlProgress.completed + crawlProgress.failed) / crawlProgress.total) * 100) : 0"
            :status="crawlProgress.status === 'COMPLETED' ? 'success' : crawlProgress.status === 'FAILED' ? 'exception' : undefined"
            :stroke-width="20" style="margin-bottom: 20px;"
          />
          <p style="color: #606266; font-size: 14px; margin: 10px 0;">{{ crawlProgress.currentTitle }}</p>
          <p style="color: #909399; font-size: 13px;">
            进度: {{ crawlProgress.completed }} / {{ crawlProgress.total }}
            <span v-if="crawlProgress.failed > 0" style="color: #F56C6C; margin-left: 10px;">(失败: {{ crawlProgress.failed }})</span>
          </p>
          <div v-if="crawlProgress.status === 'RUNNING'" style="margin-top: 20px;">
            <el-button type="danger" @click="handleCancelCrawl">取消导入</el-button>
          </div>
          <div v-if="crawlProgress.status === 'COMPLETED'" style="margin-top: 20px;">
            <el-button type="primary" @click="handleCrawlDone">完成</el-button>
          </div>
          <div v-if="crawlProgress.status === 'CANCELLED'" style="margin-top: 20px;">
            <el-alert type="warning" :closable="false">导入已取消</el-alert>
            <el-button style="margin-top: 10px;" @click="handleCrawlDone">关闭</el-button>
          </div>
          <div v-if="crawlProgress.status === 'FAILED'" style="margin-top: 20px;">
            <el-alert type="error" :closable="false">{{ crawlProgress.errorMessage }}</el-alert>
            <el-button style="margin-top: 10px;" @click="handleCrawlDone">关闭</el-button>
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { Plus, Download } from '@element-plus/icons-vue'
import { courseApi, subjectApi, bilibiliApi } from '@/api'
import type { Subject, CourseEpisode } from '@/types'
import type { BilibiliVideoInfo, CrawlTaskProgress } from '@/api/bilibili'
import FileUpload from '@/components/FileUpload.vue'

const route = useRoute()
const router = useRouter()
const formRef = ref<FormInstance>()

const isEdit = computed(() => !!route.params.id)
const submitting = ref(false)
const subjects = ref<Subject[]>([])

const form = reactive({
  courseCode: '',
  courseName: '',
  description: '',
  subject: '' as string,
  coverImage: ''
})

const rules = {
  courseCode: [
    { required: true, message: '请输入课程代码', trigger: 'blur' },
    { max: 50, message: '长度不超过50个字符', trigger: 'blur' }
  ],
  courseName: [
    { required: true, message: '请输入课程名称', trigger: 'blur' },
    { max: 200, message: '长度不超过200个字符', trigger: 'blur' }
  ],
  subject: [
    { required: true, message: '请选择科目', trigger: 'change' }
  ]
}

// ==================== 集数管理 ====================
const episodes = ref<CourseEpisode[]>([])
const episodeLoading = ref(false)
const epSubmitting = ref(false)

const addEpVisible = ref(false)
const addEpForm = reactive({
  title: '',
  videoUrl: '',
  coverUrl: '',
  description: '',
  duration: undefined as number | undefined,
  episodeNumber: 1,
  episodeTitle: '',
  isFree: false
})

const editEpVisible = ref(false)
const editEpForm = reactive({ id: 0, episodeNumber: 1, episodeTitle: '', isFree: false })

// ==================== 数据获取 ====================
const fetchSubjects = async () => {
  try {
    const res = await subjectApi.getActiveSubjects()
    if (res.code === 200) subjects.value = res.data
  } catch { /* ignore */ }
}

const fetchCourse = async (id: number) => {
  try {
    const res = await courseApi.getCourseDetail(id)
    if (res.code === 200) {
      const d = res.data
      form.courseCode = d.courseCode
      form.courseName = d.courseName
      form.description = d.description || ''
      form.subject = d.subject
      form.coverImage = d.coverImage || ''
    }
  } catch {
    ElMessage.error('获取课程详情失败')
  }
}

const fetchEpisodes = async () => {
  if (!isEdit.value) return
  episodeLoading.value = true
  try {
    const res = await courseApi.getEpisodes(Number(route.params.id))
    if (res.code === 200) episodes.value = res.data
  } catch { /* ignore */ } finally {
    episodeLoading.value = false
  }
}

// ==================== 封面 ====================
const handleCoverSuccess = (url: string) => {
  form.coverImage = url
}
const handleCoverRemove = () => {
  form.coverImage = ''
}

// ==================== 格式化 ====================
const formatEpDuration = (seconds: number) => {
  const m = Math.floor(seconds / 60)
  const s = seconds % 60
  return `${m}:${s.toString().padStart(2, '0')}`
}

// ==================== 课程提交 ====================
const handleSubmit = async (isDraft: boolean) => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    try {
      const payload = {
        courseCode: form.courseCode,
        courseName: form.courseName,
        description: form.description || undefined,
        subject: form.subject,
        coverImage: form.coverImage || undefined,
        status: isDraft ? '草稿' as any : undefined
      }
      if (isEdit.value) {
        await courseApi.updateCourse(Number(route.params.id), payload)
        if (isDraft) {
          ElMessage.success('已存为草稿')
        } else {
          ElMessage.success('更新成功')
        }
      } else {
        const res = await courseApi.createCourse(payload)
        if (!isDraft && res.code === 200 && res.data?.id) {
          await courseApi.publishCourse(res.data.id)
        }
        ElMessage.success(isDraft ? '已存为草稿' : '创建并发布成功')
      }
      router.push('/admin/courses')
    } catch {
      ElMessage.error(isEdit.value ? '更新失败' : '创建失败')
    } finally {
      submitting.value = false
    }
  })
}

// ==================== 集数操作 ====================
const showAddEpisode = () => {
  addEpForm.title = ''
  addEpForm.videoUrl = ''
  addEpForm.coverUrl = ''
  addEpForm.description = ''
  addEpForm.duration = undefined
  addEpForm.episodeNumber = episodes.value.length + 1
  addEpForm.episodeTitle = ''
  addEpForm.isFree = false
  addEpVisible.value = true
}

const handleAddEpisode = async () => {
  if (!addEpForm.title) { ElMessage.warning('请输入视频标题'); return }
  if (!addEpForm.videoUrl) { ElMessage.warning('请上传视频文件'); return }
  epSubmitting.value = true
  try {
    await courseApi.addEpisode(Number(route.params.id), {
      title: addEpForm.title,
      videoUrl: addEpForm.videoUrl,
      coverUrl: addEpForm.coverUrl || undefined,
      description: addEpForm.description || undefined,
      duration: addEpForm.duration,
      episodeNumber: addEpForm.episodeNumber,
      episodeTitle: addEpForm.episodeTitle || undefined,
      isFree: addEpForm.isFree
    } as any)
    ElMessage.success('添加成功')
    addEpVisible.value = false
    fetchEpisodes()
  } catch {
    ElMessage.error('添加失败')
  } finally {
    epSubmitting.value = false
  }
}

const showEditEpisode = (row: CourseEpisode) => {
  editEpForm.id = row.id
  editEpForm.episodeNumber = row.episodeNumber
  editEpForm.episodeTitle = row.episodeTitle || ''
  editEpForm.isFree = row.isFree
  editEpVisible.value = true
}

const handleUpdateEpisode = async () => {
  epSubmitting.value = true
  try {
    await courseApi.updateEpisode(Number(route.params.id), editEpForm.id, {
      episodeNumber: editEpForm.episodeNumber,
      episodeTitle: editEpForm.episodeTitle || undefined,
      isFree: editEpForm.isFree
    })
    ElMessage.success('更新成功')
    editEpVisible.value = false
    fetchEpisodes()
  } catch {
    ElMessage.error('更新失败')
  } finally {
    epSubmitting.value = false
  }
}

const handleRemoveEpisode = async (row: CourseEpisode) => {
  try {
    await ElMessageBox.confirm('确定要移除这一集吗？', '提示', { type: 'warning' })
    await courseApi.removeEpisode(Number(route.params.id), row.id)
    ElMessage.success('已移除')
    fetchEpisodes()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('移除失败')
  }
}

// ==================== 一键爬取 ====================
const crawlVisible = ref(false)
const crawlStep = ref(1)
const crawlUrl = ref('')
const crawlLoading = ref(false)
const crawlVideos = ref<BilibiliVideoInfo[]>([])
const crawlSelected = ref<BilibiliVideoInfo[]>([])
const crawlTaskId = ref('')
let crawlTimer: ReturnType<typeof setInterval> | null = null
const crawlProgress = reactive<CrawlTaskProgress>({
  taskId: '', total: 0, completed: 0, failed: 0,
  currentTitle: '', status: '', errorMessage: ''
})

const showCrawlDialog = () => {
  crawlStep.value = 1
  crawlUrl.value = ''
  crawlVideos.value = []
  crawlSelected.value = []
  crawlVisible.value = true
}

const handleFetchList = async () => {
  if (!crawlUrl.value.trim()) { ElMessage.warning('请输入 Bilibili 合集 URL'); return }
  crawlLoading.value = true
  try {
    const res = await bilibiliApi.listVideos(crawlUrl.value.trim())
    if (res.code === 200 && res.data?.success && res.data.videos.length > 0) {
      crawlVideos.value = res.data.videos
      crawlStep.value = 2
    } else {
      ElMessage.error(res.data?.error || res.message || '获取视频列表失败')
    }
  } catch { ElMessage.error('获取视频列表失败，请检查 URL 是否正确') }
  finally { crawlLoading.value = false }
}

const handleCrawlSelectionChange = (rows: BilibiliVideoInfo[]) => { crawlSelected.value = rows }

const handleStartImport = async () => {
  if (crawlSelected.value.length === 0) return
  try {
    const res = await bilibiliApi.batchImport({
      courseId: Number(route.params.id),
      url: crawlUrl.value.trim(),
      videoIndexes: crawlSelected.value.map(v => v.index),
      videoTitles: crawlSelected.value.map(v => v.title)
    })
    if (res.code === 200 && res.data) {
      crawlTaskId.value = res.data
      Object.assign(crawlProgress, {
        taskId: res.data, total: crawlSelected.value.length,
        completed: 0, failed: 0, currentTitle: '准备中...', status: 'RUNNING', errorMessage: ''
      })
      crawlStep.value = 3
      startPollingProgress()
    } else { ElMessage.error(res.message || '启动导入任务失败') }
  } catch { ElMessage.error('启动导入任务失败') }
}

const startPollingProgress = () => {
  stopPollingProgress()
  crawlTimer = setInterval(async () => {
    try {
      const res = await bilibiliApi.getProgress(crawlTaskId.value)
      if (res.code === 200 && res.data) {
        const p = res.data
        crawlProgress.completed = p.completed
        crawlProgress.failed = p.failed
        crawlProgress.currentTitle = p.currentTitle
        crawlProgress.status = p.status
        crawlProgress.errorMessage = p.errorMessage || ''
        if (p.status === 'COMPLETED' || p.status === 'FAILED') stopPollingProgress()
      }
    } catch { /* ignore */ }
  }, 3000)
}

const stopPollingProgress = () => {
  if (crawlTimer) { clearInterval(crawlTimer); crawlTimer = null }
}

const handleCrawlDone = () => {
  stopPollingProgress()
  crawlVisible.value = false
  fetchEpisodes()
}

const handleCancelCrawl = async () => {
  if (!crawlTaskId.value) return
  try {
    await bilibiliApi.cancelTask(crawlTaskId.value)
    stopPollingProgress()
    crawlProgress.status = 'CANCELLED'
    crawlProgress.currentTitle = '已取消'
  } catch {
    ElMessage.error('取消失败')
  }
}

onMounted(() => {
  fetchSubjects()
  if (isEdit.value) {
    fetchCourse(Number(route.params.id))
    fetchEpisodes()
  }
})

onUnmounted(() => {
  stopPollingProgress()
})
</script>

<style scoped>
.course-editor {
  padding: 24px;
  border-radius: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
}

.editor-form {
  max-width: 800px;
}

.episode-card {
  margin-top: 20px;
}

/* 暗色透明卡片 */
:deep(.el-card) {
  background: rgba(30, 30, 50, 0.15) !important;
  border: 1px solid var(--color-border) !important;
  border-radius: 16px !important;
  color: var(--color-text-primary) !important;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1) !important;
}

:deep(.el-card__header) {
  border-bottom: 1px solid var(--color-border) !important;
  color: var(--color-text-primary) !important;
}

:deep(.el-card__body) {
  color: var(--color-text-primary) !important;
}

/* 表单暗色 */
:deep(.el-input__wrapper),
:deep(.el-textarea__inner) {
  background-color: rgba(255, 255, 255, 0.05) !important;
  border-color: var(--color-border) !important;
  box-shadow: none !important;
  color: var(--color-text-primary) !important;
}

:deep(.el-input__inner),
:deep(.el-textarea__inner) {
  color: var(--color-text-primary) !important;
}

:deep(.el-input__inner::placeholder),
:deep(.el-textarea__inner::placeholder) {
  color: var(--color-text-muted) !important;
}

:deep(.el-select .el-input__wrapper) {
  background-color: rgba(255, 255, 255, 0.05) !important;
}

:deep(.el-form-item__label) {
  color: var(--color-text-primary) !important;
}

/* 表格暗色 */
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

/* Dialog 暗色 */
:deep(.el-dialog) {
  background: var(--color-bg-glass-solid) !important;
  border: 1px solid var(--color-border) !important;
  border-radius: 16px !important;
}

:deep(.el-dialog__header) {
  color: var(--color-text-primary) !important;
}

:deep(.el-dialog__title) {
  color: var(--color-text-primary) !important;
}

/* Empty 暗色 */
:deep(.el-empty__description p) {
  color: var(--color-text-muted) !important;
}
</style>
