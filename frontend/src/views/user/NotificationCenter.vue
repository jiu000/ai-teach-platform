<template>
  <MainLayout>
    <div class="notification-center">
      <!-- Left Sidebar: Categories -->
      <aside class="sidebar glass-card">
        <h3 class="sidebar-title">消息分类</h3>
        <div class="category-list">
          <div
            class="category-item"
            :class="{ active: !query.bizType }"
            @click="switchCategory(undefined)"
          >
            <el-icon :size="18"><Bell /></el-icon>
            <span>全部消息</span>
            <el-badge v-if="unreadCount > 0" :value="unreadCount" :max="99" class="cat-badge" />
          </div>
          <div
            v-for="cat in categories"
            :key="cat.value"
            class="category-item"
            :class="{ active: query.bizType === cat.value }"
            @click="switchCategory(cat.value)"
          >
            <el-icon :size="18"><component :is="cat.icon" /></el-icon>
            <span>{{ cat.label }}</span>
          </div>
        </div>
      </aside>

      <!-- Right Content: Message List -->
      <main class="main-panel">
        <!-- Toolbar -->
        <div class="toolbar glass-card">
          <div class="toolbar-left">
            <el-radio-group v-model="query.isRead" size="default" @change="handleFilterChange">
              <el-radio-button :value="undefined">全部</el-radio-button>
              <el-radio-button :value="0">未读</el-radio-button>
              <el-radio-button :value="1">已读</el-radio-button>
            </el-radio-group>
            <span class="result-count">共 {{ total }} 条消息</span>
          </div>
          <div class="toolbar-right">
            <el-button v-if="isAdmin" type="warning" size="default" @click="showPublishDialog = true">
              <el-icon><Promotion /></el-icon>
              发布公告
            </el-button>
            <el-button type="primary" size="default" @click="handleReadAll">
              <el-icon><Check /></el-icon>
              全部已读
            </el-button>
          </div>
        </div>

        <!-- Message List -->
        <div class="message-list" v-loading="loading" element-loading-background="transparent">
          <template v-if="list.length > 0">
            <div
              v-for="item in list"
              :key="item.id"
              class="message-card"
              :class="{ unread: !item.isRead }"
              @click="handleOpen(item)"
            >
              <!-- Unread Dot -->
              <div class="unread-dot" v-if="!item.isRead"></div>

              <!-- Icon -->
              <div class="msg-icon" :class="getLevelClass(item.level)">
                <el-icon :size="20"><Bell /></el-icon>
              </div>

              <!-- Content -->
              <div class="msg-body">
                <div class="msg-header">
                  <span class="msg-title">{{ item.title }}</span>
                  <span class="msg-time">{{ formatTime(item.createdAt) }}</span>
                </div>
                <p class="msg-content">{{ item.content }}</p>
                <div class="msg-footer">
                  <el-tag size="small" effect="plain" round>{{ item.bizType }}</el-tag>
                  <el-tag v-if="item.bizStatus" size="small" type="info" effect="plain" round>{{ item.bizStatus }}</el-tag>
                </div>
              </div>

              <!-- Actions -->
              <div class="msg-actions" @click.stop>
                <el-button
                  v-if="!item.isRead"
                  :icon="Check"
                  circle
                  size="small"
                  title="标记已读"
                  @click="handleRead(item.id)"
                />
                <el-button
                  :icon="Delete"
                  circle
                  size="small"
                  type="danger"
                  plain
                  title="删除"
                  @click="handleDelete(item.id)"
                />
              </div>
            </div>
          </template>

          <!-- Empty State -->
          <div v-else-if="!loading" class="empty-state">
            <el-icon :size="64" color="#64748B"><Bell /></el-icon>
            <p>暂无消息</p>
          </div>
        </div>

        <!-- Pagination -->
        <div class="pagination-bar" v-if="total > query.size">
          <el-pagination
            v-model:current-page="query.current"
            v-model:page-size="query.size"
            background
            layout="prev, pager, next"
            :total="total"
            @current-change="loadData"
          />
        </div>
      </main>
    </div>

    <!-- 发布公告对话框 -->
    <el-dialog
      v-model="showPublishDialog"
      title="发布系统公告"
      width="560px"
      :close-on-click-modal="false"
      class="notice-publish-dialog"
      append-to-body
    >
      <el-form :model="noticeForm" :rules="noticeRules" ref="noticeFormRef" label-position="top" class="notice-form">
        <el-form-item label="公告标题" prop="title">
          <el-input v-model="noticeForm.title" placeholder="请输入公告标题" maxlength="100" show-word-limit />
        </el-form-item>

        <el-form-item label="公告内容" prop="content">
          <el-input v-model="noticeForm.content" type="textarea" placeholder="请输入公告内容" :rows="5" maxlength="1000" show-word-limit />
        </el-form-item>

        <div class="form-row">
          <el-form-item label="消息等级" prop="level" class="form-row-item">
            <el-select v-model="noticeForm.level" placeholder="选择等级">
              <el-option label="普通" value="NORMAL" />
              <el-option label="低" value="LOW" />
              <el-option label="重要" value="IMPORTANT" />
              <el-option label="紧急" value="URGENT" />
            </el-select>
          </el-form-item>

          <el-form-item label="发送目标" prop="targetType" class="form-row-item">
            <el-select v-model="noticeForm.targetType" placeholder="选择目标" @change="handleTargetTypeChange">
              <el-option label="全部用户" value="ALL" />
              <el-option label="按角色" value="ROLE" />
            </el-select>
          </el-form-item>
        </div>

        <el-form-item v-if="noticeForm.targetType === 'ROLE'" label="目标角色" prop="targetRoleCode">
          <el-select v-model="noticeForm.targetRoleCode" placeholder="选择角色">
            <el-option label="学生" value="STUDENT" />
            <el-option label="教师" value="TEACHER" />
            <el-option label="管理员" value="ADMIN" />
          </el-select>
        </el-form-item>

        <el-form-item label="跳转链接（可选）">
          <el-input v-model="noticeForm.actionUrl" placeholder="如 /courses 或 /articles/123" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="showPublishDialog = false">取消</el-button>
        <el-button type="primary" :loading="publishLoading" @click="handlePublish">
          <el-icon><Promotion /></el-icon>
          发布
        </el-button>
      </template>
    </el-dialog>
  </MainLayout>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { useRouter } from 'vue-router'
import {
  Bell,
  Check,
  Delete,
  Warning,
  Notebook,
  VideoCamera,
  Document,
  ChatDotRound,
  Promotion
} from '@element-plus/icons-vue'
import MainLayout from '@/components/MainLayout.vue'
import { notificationApi } from '@/api/notification'
import { useUserStore } from '@/stores/user'
import type { NotificationVO, SystemNoticeCreateDTO } from '@/types'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const list = ref<NotificationVO[]>([])
const total = ref(0)
const unreadCount = ref(0)

/** 是否为管理员 */
const isAdmin = computed(() => userStore.isAdmin)

const query = reactive({
  current: 1,
  size: 10,
  isRead: undefined as number | undefined,
  bizType: undefined as string | undefined
})

/** 消息分类（带图标） */
const categories = [
  { label: '系统通知', value: 'SYSTEM', icon: Warning },
  { label: '课程消息', value: 'COURSE', icon: Notebook },
  { label: '视频消息', value: 'VIDEO', icon: VideoCamera },
  { label: '文章消息', value: 'ARTICLE', icon: Document },
  { label: '互动消息', value: 'INTERACTION', icon: ChatDotRound }
]

const switchCategory = (val?: string) => {
  query.bizType = val
  query.current = 1
  loadData()
}

const formatTime = (dateStr: string) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const now = new Date()
  const diff = now.getTime() - date.getTime()
  const minutes = Math.floor(diff / 60000)
  if (minutes < 1) return '刚刚'
  if (minutes < 60) return `${minutes}分钟前`
  const hours = Math.floor(minutes / 60)
  if (hours < 24) return `${hours}小时前`
  const days = Math.floor(hours / 24)
  if (days < 7) return `${days}天前`
  return `${date.getMonth() + 1}/${date.getDate()}`
}

const getLevelClass = (level: string) => {
  const map: Record<string, string> = {
    LOW: 'level-low',
    NORMAL: 'level-normal',
    IMPORTANT: 'level-important',
    URGENT: 'level-urgent'
  }
  return map[level] || 'level-normal'
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await notificationApi.getPage(query)
    list.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

const loadUnreadCount = async () => {
  try {
    const res = await notificationApi.getUnreadCount()
    unreadCount.value = res.data ?? 0
  } catch {
    // 静默失败
  }
}

const handleFilterChange = () => {
  query.current = 1
  loadData()
}

const handleRead = async (id: number) => {
  await notificationApi.read(id)
  ElMessage.success('已标记为已读')
  await loadData()
  await loadUnreadCount()
}

const handleReadAll = async () => {
  await notificationApi.readAll()
  ElMessage.success('已全部标记为已读')
  await loadData()
  await loadUnreadCount()
}

const handleDelete = async (id: number) => {
  await ElMessageBox.confirm('确认删除这条消息吗？', '提示', {
    type: 'warning',
    confirmButtonText: '确定',
    cancelButtonText: '取消'
  })
  await notificationApi.delete(id)
  ElMessage.success('删除成功')
  await loadData()
  await loadUnreadCount()
}

const handleOpen = async (item: NotificationVO) => {
  if (!item.isRead) {
    await notificationApi.read(item.id)
    await loadUnreadCount()
  }
  if (item.actionUrl) {
    router.push(item.actionUrl)
  } else {
    await loadData()
  }
}

/* ========== 发布公告（管理员） ========== */
const showPublishDialog = ref(false)
const publishLoading = ref(false)
const noticeFormRef = ref<FormInstance>()

const noticeForm = reactive<SystemNoticeCreateDTO>({
  title: '',
  content: '',
  level: 'NORMAL',
  targetType: 'ALL',
  targetRoleCode: undefined,
  actionUrl: undefined
})

const noticeRules: FormRules = {
  title: [{ required: true, message: '请输入公告标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入公告内容', trigger: 'blur' }],
  level: [{ required: true, message: '请选择消息等级', trigger: 'change' }],
  targetType: [{ required: true, message: '请选择发送目标', trigger: 'change' }],
  targetRoleCode: [{ required: true, message: '请选择目标角色', trigger: 'change' }]
}

const handleTargetTypeChange = () => {
  noticeForm.targetRoleCode = undefined
}

const handlePublish = async () => {
  const valid = await noticeFormRef.value?.validate().catch(() => false)
  if (!valid) return

  publishLoading.value = true
  try {
    await notificationApi.sendSystemNotice({
      title: noticeForm.title,
      content: noticeForm.content,
      level: noticeForm.level,
      targetType: noticeForm.targetType,
      targetRoleCode: noticeForm.targetRoleCode || undefined,
      actionUrl: noticeForm.actionUrl || undefined
    })
    ElMessage.success('公告发布成功')
    showPublishDialog.value = false
    // 重置表单
    noticeForm.title = ''
    noticeForm.content = ''
    noticeForm.level = 'NORMAL'
    noticeForm.targetType = 'ALL'
    noticeForm.targetRoleCode = undefined
    noticeForm.actionUrl = undefined
    // 刷新列表
    await loadData()
    await loadUnreadCount()
  } catch {
    // 错误由拦截器处理
  } finally {
    publishLoading.value = false
  }
}

onMounted(() => {
  loadData()
  loadUnreadCount()
})
</script>

<style scoped>
/* ===== Layout: Left-Right Split ===== */
.notification-center {
  display: flex;
  gap: 24px;
  max-width: 1200px;
  margin: 0 auto;
  min-height: calc(100vh - 160px);
}

/* ===== Sidebar ===== */
.sidebar {
  width: 240px;
  flex-shrink: 0;
  padding: 24px 16px;
  height: fit-content;
  position: sticky;
  top: 100px;
  background: var(--color-bg-glass);
  backdrop-filter: blur(var(--blur-lg));
  -webkit-backdrop-filter: blur(var(--blur-lg));
  border: 1px solid var(--color-border);
  border-radius: var(--radius-xl);
}

.sidebar-title {
  font-size: 16px;
  font-weight: 700;
  color: var(--color-text-primary);
  margin: 0 0 16px 8px;
}

.category-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.category-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 12px;
  color: var(--color-text-secondary);
  cursor: pointer;
  transition: all 0.2s ease;
  font-size: 14px;
  position: relative;
}

.category-item:hover {
  background: rgba(99, 102, 241, 0.1);
  color: var(--color-text-primary);
}

.category-item.active {
  background: linear-gradient(135deg, rgba(99, 102, 241, 0.2) 0%, rgba(139, 92, 246, 0.15) 100%);
  color: #818CF8;
  font-weight: 600;
}

.category-item .cat-badge {
  margin-left: auto;
}

/* ===== Main Panel ===== */
.main-panel {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

/* ===== Toolbar ===== */
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  background: var(--color-bg-glass);
  backdrop-filter: blur(var(--blur-lg));
  -webkit-backdrop-filter: blur(var(--blur-lg));
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.toolbar-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.result-count {
  font-size: 13px;
  color: var(--color-text-muted);
  white-space: nowrap;
}

/* ===== Message List ===== */
.message-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-height: 300px;
}

.message-card {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 20px 24px;
  background: var(--color-bg-glass);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid var(--color-border);
  border-radius: 16px;
  cursor: pointer;
  transition: all 0.3s ease;
  position: relative;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.2);
}

.message-card:hover {
  border-color: rgba(99, 102, 241, 0.3);
  box-shadow: 0 12px 40px rgba(99, 102, 241, 0.15);
  transform: translateY(-2px);
}

.message-card.unread {
  background: linear-gradient(135deg, rgba(30, 30, 50, 0.6), rgba(99, 102, 241, 0.08));
  border-color: rgba(99, 102, 241, 0.2);
}

.message-card.unread:hover {
  border-color: rgba(99, 102, 241, 0.4);
}

/* Unread Dot */
.unread-dot {
  position: absolute;
  top: 12px;
  left: 12px;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #6366F1;
  box-shadow: 0 0 8px rgba(99, 102, 241, 0.6);
}

/* Message Icon */
.msg-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.msg-icon.level-low {
  background: rgba(148, 163, 184, 0.15);
  color: #94A3B8;
}

.msg-icon.level-normal {
  background: rgba(99, 102, 241, 0.15);
  color: #818CF8;
}

.msg-icon.level-important {
  background: rgba(245, 158, 11, 0.15);
  color: #F59E0B;
}

.msg-icon.level-urgent {
  background: rgba(239, 68, 68, 0.15);
  color: #EF4444;
}

/* Message Body */
.msg-body {
  flex: 1;
  min-width: 0;
}

.msg-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.msg-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.message-card.unread .msg-title {
  font-weight: 700;
  color: #FFFFFF;
}

.msg-time {
  font-size: 12px;
  color: var(--color-text-muted);
  flex-shrink: 0;
  margin-left: 16px;
}

.msg-content {
  font-size: 13px;
  color: var(--color-text-secondary);
  line-height: 1.6;
  margin: 0 0 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.msg-footer {
  display: flex;
  gap: 8px;
}

/* Message Actions */
.msg-actions {
  display: flex;
  flex-direction: column;
  gap: 6px;
  flex-shrink: 0;
  opacity: 0;
  transition: opacity 0.2s ease;
}

.message-card:hover .msg-actions {
  opacity: 1;
}

/* Empty State */
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 80px 0;
  gap: 12px;
}

.empty-state p {
  color: var(--color-text-muted);
  font-size: 14px;
  margin: 0;
}

/* Pagination */
.pagination-bar {
  margin-top: 16px;
  display: flex;
  justify-content: center;
}

/* ===== Element Plus overrides (dark theme) ===== */

/* Radio buttons */
.toolbar :deep(.el-radio-button__inner) {
  background: rgba(255, 255, 255, 0.05);
  border-color: rgba(255, 255, 255, 0.15);
  color: var(--color-text-secondary);
}

.toolbar :deep(.el-radio-button__original-radio:checked + .el-radio-button__inner) {
  background: #6366F1;
  border-color: #6366F1;
  color: #fff;
  box-shadow: -1px 0 0 0 #6366F1;
}

.toolbar :deep(.el-radio-button__inner:hover) {
  color: #818CF8;
}

/* Primary button */
.toolbar :deep(.el-button--primary) {
  background: linear-gradient(135deg, #6366F1, #8B5CF6);
  border-color: #6366F1 !important;
  color: #fff !important;
}

.toolbar :deep(.el-button--primary:hover) {
  background: linear-gradient(135deg, #4F46E5, #7C3AED);
}

/* Pagination */
:deep(.el-pagination.is-background .el-pager li:not(.is-disabled).is-active) {
  background-color: #6366F1;
}

/* Publish button gradient */
.toolbar :deep(.el-button--warning) {
  background: linear-gradient(135deg, #F59E0B, #D97706);
  border-color: #F59E0B !important;
  color: #fff !important;
}

.toolbar :deep(.el-button--warning:hover) {
  background: linear-gradient(135deg, #D97706, #B45309);
}

/* ===== Responsive ===== */
@media (max-width: 768px) {
  .notification-center {
    flex-direction: column;
    gap: 16px;
  }

  .sidebar {
    width: 100%;
    position: static;
  }

  .category-list {
    flex-direction: row;
    flex-wrap: wrap;
    gap: 8px;
  }

  .category-item {
    padding: 8px 12px;
    font-size: 13px;
  }

  .message-card {
    padding: 14px 16px;
  }

  .msg-actions {
    opacity: 1;
    flex-direction: row;
  }

  .msg-icon {
    display: none;
  }
}
</style>

<!-- 非 scoped 样式：用于 append-to-body 的对话框 -->
<style>
/* ===== Publish Notice Dialog (dark theme) ===== */
.notice-publish-dialog.el-dialog {
  background: rgba(30, 30, 50, 0.92) !important;
  backdrop-filter: blur(24px) !important;
  -webkit-backdrop-filter: blur(24px) !important;
  border: 1px solid rgba(99, 102, 241, 0.2) !important;
  border-radius: 20px !important;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.5) !important;
}

.notice-publish-dialog .el-dialog__header {
  padding: 20px 24px 16px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.notice-publish-dialog .el-dialog__title {
  color: #F5F3FF !important;
  font-size: 18px;
  font-weight: 700;
}

.notice-publish-dialog .el-dialog__headerbtn .el-dialog__close {
  color: rgba(255, 255, 255, 0.5);
}

.notice-publish-dialog .el-dialog__headerbtn:hover .el-dialog__close {
  color: #818CF8;
}

.notice-publish-dialog .el-dialog__body {
  padding: 20px 24px;
  color: #CBD5E1;
}

.notice-publish-dialog .el-dialog__footer {
  padding: 12px 24px 20px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

/* Form labels */
.notice-publish-dialog .el-form-item__label {
  color: #F5F3FF !important;
  font-weight: 600;
}

/* Input / Textarea */
.notice-publish-dialog .el-input__wrapper,
.notice-publish-dialog .el-textarea__inner {
  background-color: rgba(255, 255, 255, 0.06) !important;
  box-shadow: none !important;
  border: 1px solid rgba(255, 255, 255, 0.12) !important;
  border-radius: 10px !important;
  color: #F5F3FF !important;
}

.notice-publish-dialog .el-input__wrapper:hover,
.notice-publish-dialog .el-input__wrapper.is-focus,
.notice-publish-dialog .el-textarea__inner:focus {
  border-color: rgba(99, 102, 241, 0.5) !important;
  background-color: rgba(255, 255, 255, 0.1) !important;
}

.notice-publish-dialog .el-input__inner {
  color: #F5F3FF !important;
}

.notice-publish-dialog .el-input__inner::placeholder,
.notice-publish-dialog .el-textarea__inner::placeholder {
  color: #64748B !important;
}

.notice-publish-dialog .el-textarea__inner {
  color: #F5F3FF !important;
}

.notice-publish-dialog .el-input__count {
  background: transparent !important;
  color: #64748B !important;
}

/* Select */
.notice-publish-dialog .el-select__wrapper {
  background-color: rgba(255, 255, 255, 0.06) !important;
  box-shadow: none !important;
  border: 1px solid rgba(255, 255, 255, 0.12) !important;
  border-radius: 10px !important;
}

.notice-publish-dialog .el-select__wrapper:hover,
.notice-publish-dialog .el-select__wrapper.is-focused {
  border-color: rgba(99, 102, 241, 0.5) !important;
  background-color: rgba(255, 255, 255, 0.1) !important;
}

.notice-publish-dialog .el-select__placeholder {
  color: #64748B !important;
}

.notice-publish-dialog .el-select__selected-item span {
  color: #F5F3FF !important;
}

/* Form row layout */
.notice-publish-dialog .form-row {
  display: flex;
  gap: 16px;
}

.notice-publish-dialog .form-row-item {
  flex: 1;
}

.notice-publish-dialog .form-row-item .el-select {
  width: 100%;
}

/* Footer buttons */
.notice-publish-dialog .el-dialog__footer .el-button--primary {
  background: linear-gradient(135deg, #6366F1, #8B5CF6) !important;
  border-color: #6366F1 !important;
  color: #fff !important;
}

.notice-publish-dialog .el-dialog__footer .el-button--primary:hover {
  background: linear-gradient(135deg, #4F46E5, #7C3AED) !important;
}

.notice-publish-dialog .el-dialog__footer .el-button:not(.el-button--primary) {
  background: rgba(255, 255, 255, 0.08) !important;
  border-color: rgba(255, 255, 255, 0.15) !important;
  color: #CBD5E1 !important;
}

.notice-publish-dialog .el-dialog__footer .el-button:not(.el-button--primary):hover {
  background: rgba(255, 255, 255, 0.15) !important;
  color: #F5F3FF !important;
}

/* Validation error message */
.notice-publish-dialog .el-form-item__error {
  color: #EF4444;
}
</style>
