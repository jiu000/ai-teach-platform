<template>
  <div class="frontend-layout">
    <!-- Header -->
    <header class="frontend-header">
      <div class="header-container">
        <!-- Logo -->
        <div class="header-left">
          <div class="logo" @click="router.push('/home')">
            <el-icon><HomeFilled /></el-icon>
            <span>AI教学平台</span>
          </div>
        </div>

        <!-- Search Bar -->
        <div class="search-bar">
          <el-input
            v-model="searchQuery"
            placeholder="搜索内容..."
            prefix-icon="Search"
            @keyup.enter="handleSearch"
            clearable
          />
        </div>

        <!-- User Menu (Notification + Avatar) -->
        <div class="header-right">
          <!-- Notification Bell -->
          <div class="notification-bell" @click="router.push('/notifications')">
            <el-badge :value="unreadCount" :hidden="unreadCount === 0" :max="99">
              <el-icon :size="20"><Bell /></el-icon>
            </el-badge>
          </div>

          <el-dropdown>
            <div class="user-menu">
              <el-avatar :size="32" :src="userStore.userInfo?.avatarUrl || defaultAvatar" />
              <span class="username">{{ userStore.userInfo?.username }}</span>
              <el-icon><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="goToProfile">
                  <el-icon><User /></el-icon>
                  个人资料
                </el-dropdown-item>
                <el-dropdown-item @click="goToChangePassword">
                  <el-icon><Lock /></el-icon>
                  修改密码
                </el-dropdown-item>
                <el-dropdown-divider />
                <el-dropdown-item @click="handleLogout">
                  <el-icon><SwitchButton /></el-icon>
                  退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>

    <!-- Body: Sidebar + Main -->
    <div class="layout-body">
      <!-- Left Sidebar -->
      <aside class="layout-sidebar" :class="{ collapsed: sidebarCollapsed }">
        <!-- Navigation Menu -->
        <nav class="sidebar-nav">
          <div class="nav-section">
            <div class="nav-section-title">内容浏览</div>
            <el-tooltip content="课程" placement="right" :disabled="!sidebarCollapsed">
              <button
                class="nav-item"
                :class="{ active: activeTab === 'courses' }"
                @click="activeTab = 'courses'"
              >
                <el-icon :size="18"><Reading /></el-icon>
                <span class="nav-label">课程</span>
              </button>
            </el-tooltip>
            <el-tooltip content="文章" placement="right" :disabled="!sidebarCollapsed">
              <button
                class="nav-item"
                :class="{ active: activeTab === 'articles' }"
                @click="activeTab = 'articles'"
              >
                <el-icon :size="18"><Document /></el-icon>
                <span class="nav-label">文章</span>
              </button>
            </el-tooltip>
            <el-tooltip content="视频" placement="right" :disabled="!sidebarCollapsed">
              <button
                class="nav-item"
                :class="{ active: activeTab === 'videos' }"
                @click="activeTab = 'videos'"
              >
                <el-icon :size="18"><VideoCamera /></el-icon>
                <span class="nav-label">视频</span>
              </button>
            </el-tooltip>
          </div>

          <!-- AI Assistant -->
          <div class="nav-section">
            <div class="nav-section-title">智能助手</div>
            <el-tooltip content="求学" placement="right" :disabled="!sidebarCollapsed">
              <button
                class="nav-item nav-item-ai"
                :class="{ active: activeTab === 'ai-chat' }"
                @click="goToAiChat"
              >
                <el-icon :size="18"><ChatDotRound /></el-icon>
                <span class="nav-label">求学</span>
              </button>
            </el-tooltip>
          </div>

          <!-- Teacher / Admin Section -->
          <div v-if="isTeacher || isAdmin" class="nav-section">
            <div class="nav-section-title">管理中心</div>
            <el-tooltip content="教师工作台" placement="right" :disabled="!sidebarCollapsed">
              <button
                v-if="isTeacher"
                class="nav-item nav-item-teacher"
                @click="goToTeacher"
              >
                <el-icon :size="18"><Edit /></el-icon>
                <span class="nav-label">教师工作台</span>
              </button>
            </el-tooltip>
            <el-tooltip content="管理后台" placement="right" :disabled="!sidebarCollapsed">
              <button
                v-if="isAdmin"
                class="nav-item nav-item-admin"
                @click="goToAdmin"
              >
                <el-icon :size="18"><Management /></el-icon>
                <span class="nav-label">管理后台</span>
              </button>
            </el-tooltip>
          </div>
        </nav>

        <!-- Collapse Toggle -->
        <div class="sidebar-toggle" @click="toggleSidebar">
          <el-icon :size="16">
            <DArrowLeft v-if="!sidebarCollapsed" />
            <DArrowRight v-else />
          </el-icon>
          <span class="nav-label">收起</span>
        </div>
      </aside>

      <!-- Content Area -->
      <div class="layout-content">
        <!-- Subject Category Filter (hidden for AI chat) -->
        <div v-if="activeTab !== 'ai-chat'" class="subject-filter">
          <div class="filter-container">
            <button
              class="subject-tag"
              :class="{ active: selectedSubjectId === null }"
              @click="selectedSubjectId = null"
            >
              全部推荐
            </button>
            <button
              v-for="subject in subjects"
              :key="subject.id"
              class="subject-tag"
              :class="{ active: selectedSubjectId === subject.id }"
              @click="selectedSubjectId = subject.id"
            >
              {{ subject.subjectName }}
            </button>
          </div>
        </div>

        <!-- Main Content -->
        <main class="frontend-main" :class="{ 'no-padding': activeTab === 'ai-chat' }">
          <slot />
        </main>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { subjectApi, notificationApi } from '@/api'
import type { Subject } from '@/types'
import {
  HomeFilled,
  ArrowDown,
  User,
  Lock,
  SwitchButton,
  Management,
  Edit,
  Bell,
  Reading,
  Document,
  VideoCamera,
  ChatDotRound,
  DArrowLeft,
  DArrowRight
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const router = useRouter()
const userStore = useUserStore()

const defaultAvatar = 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'

// State
// 从 localStorage 恢复侧边栏折叠状态
const sidebarCollapsed = ref(localStorage.getItem('sidebarCollapsed') === 'true')

// 从 sessionStorage 恢复 activeTab，刷新后保持当前 tab
const savedTab = sessionStorage.getItem('activeTab')
const activeTab = ref<'articles' | 'videos' | 'courses' | 'ai-chat'>(savedTab as any || 'courses')
const selectedSubjectId = ref<number | null>(null)
const searchQuery = ref('')
const subjects = ref<Subject[]>([])

/** 未读站内信数量 */
const unreadCount = ref(0)

// Computed
const isAdmin = computed(() => {
  return userStore.userInfo?.userType === 'ADMIN' || userStore.userInfo?.userType === 'SUPER_ADMIN'
})

const isTeacher = computed(() => {
  return userStore.userInfo?.userType === 'TEACHER'
})

// Methods
const loadSubjects = async () => {
  try {
    const res = await subjectApi.getActiveSubjects()
    subjects.value = (res.data || []).map((subject, index) => ({
      ...subject,
      id: subject.id || index + 1 // 确保每个subject都有id
    }))
  } catch (error) {
    console.error('Failed to load subjects', error)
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

const handleSearch = () => {
  // Emit search event to parent
  window.dispatchEvent(new CustomEvent('frontendSearch', {
    detail: { query: searchQuery.value }
  }))
}

const goToProfile = () => {
  router.push('/profile')
}

const goToChangePassword = () => {
  router.push('/change-password')
}

const goToAdmin = () => {
  router.push('/admin/users')
}

const goToTeacher = () => {
  router.push('/teacher/dashboard')
}

const goToAiChat = () => {
  // 如果不在首页，先导航到首页
  if (router.currentRoute.value.path !== '/home') {
    router.push('/home')
  }
  activeTab.value = 'ai-chat'
}

const toggleSidebar = () => {
  sidebarCollapsed.value = !sidebarCollapsed.value
  localStorage.setItem('sidebarCollapsed', String(sidebarCollapsed.value))
}

const handleLogout = async () => {
  try {
    await userStore.logout()
    ElMessage.success('退出登录成功')
    router.push('/login')
  } catch (error) {
    ElMessage.error('退出登录失败')
  }
}

// 监听 activeTab 变化，持久化到 sessionStorage
watch(activeTab, (val) => {
  sessionStorage.setItem('activeTab', val)
})

onMounted(() => {
  loadSubjects()
  loadUnreadCount()
})


// Export for parent components
defineExpose({
  activeTab,
  selectedSubjectId,
  searchQuery,
  subjects
})
</script>

<style scoped>
.frontend-layout {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: transparent;
  position: relative;
  z-index: 1;
  overflow: hidden;
}

/* ======================== Header ======================== */
.frontend-header {
  background: transparent;
  position: sticky;
  top: 0;
  z-index: 100;
}

.header-container {
  width: 100%;
  padding: 12px 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  background: rgba(30, 30, 50, 0.75);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.3);
  transition: all 0.3s ease;
}

/* Logo */
.header-left {
  display: flex;
  align-items: center;
}

.logo {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 18px;
  font-weight: 700;
  color: #F5F3FF;
  white-space: nowrap;
  cursor: pointer;
  transition: opacity 0.2s;
}

.logo:hover {
  opacity: 0.85;
}

.logo .el-icon {
  font-size: 22px;
  color: #A78BFA;
}

/* Search Bar */
.search-bar {
  flex: 1;
  max-width: 420px;
}

.search-bar :deep(.el-input__wrapper) {
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 8px;
  box-shadow: none;
}

.search-bar :deep(.el-input__wrapper:hover),
.search-bar :deep(.el-input__wrapper.is-focus) {
  border-color: rgba(167, 139, 250, 0.4);
  background: rgba(255, 255, 255, 0.1);
}

.search-bar :deep(.el-input__inner) {
  color: #F5F3FF;
}

.search-bar :deep(.el-input__inner::placeholder) {
  color: rgba(255, 255, 255, 0.4);
}

.search-bar :deep(.el-icon) {
  color: rgba(255, 255, 255, 0.4);
}

/* Header Right */
.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
  white-space: nowrap;
}

.notification-bell {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 8px;
  border-radius: 8px;
  color: rgba(255, 255, 255, 0.8);
  transition: all 0.2s ease;
  cursor: pointer;
}

.notification-bell:hover {
  background: rgba(255, 255, 255, 0.08);
  color: #A78BFA;
}

.user-menu {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: rgba(255, 255, 255, 0.85);
  padding: 6px 10px;
  border-radius: 8px;
  transition: all 0.2s;
}

.user-menu:hover {
  background: rgba(255, 255, 255, 0.08);
}

.username {
  font-size: 14px;
  font-weight: 500;
  max-width: 100px;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* ======================== Body Layout ======================== */
.layout-body {
  display: flex;
  flex: 1;
  min-height: 0;
}

/* ======================== Sidebar ======================== */
.layout-sidebar {
  width: 200px;
  flex-shrink: 0;
  position: sticky;
  top: 57px; /* header height */
  height: calc(100vh - 57px);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  background: rgba(30, 30, 50, 0.5);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  border-right: 1px solid rgba(255, 255, 255, 0.06);
  overflow-y: auto;
  overflow-x: hidden;
  z-index: 50;
  transition: width 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

/* Sidebar scrollbar */
.layout-sidebar::-webkit-scrollbar {
  width: 3px;
}
.layout-sidebar::-webkit-scrollbar-thumb {
  background: rgba(167, 139, 250, 0.25);
  border-radius: 3px;
}

.sidebar-nav {
  padding: 16px 12px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.nav-section {
  margin-bottom: 8px;
}

.nav-section:last-child {
  margin-top: 4px;
  padding-top: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
}

.nav-section-title {
  font-size: 11px;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.35);
  text-transform: uppercase;
  letter-spacing: 1px;
  padding: 0 12px;
  margin-bottom: 8px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 10px 12px;
  background: transparent;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s ease;
  font-size: 14px;
  font-weight: 500;
  color: rgba(255, 255, 255, 0.6);
  text-align: left;
}

.nav-item:hover {
  background: rgba(255, 255, 255, 0.06);
  color: rgba(255, 255, 255, 0.9);
}

.nav-item.active {
  background: rgba(167, 139, 250, 0.15);
  color: #A78BFA;
  font-weight: 600;
}

.nav-item.active .el-icon {
  color: #A78BFA;
}

/* Teacher nav item */
.nav-item-teacher:hover {
  background: rgba(99, 102, 241, 0.1);
  color: #818CF8;
}

/* Admin nav item */
.nav-item-admin:hover {
  background: rgba(245, 158, 11, 0.1);
  color: #FBBF24;
}

/* AI nav item */
.nav-item-ai {
  color: rgba(167, 139, 250, 0.7);
}

.nav-item-ai:hover {
  background: rgba(167, 139, 250, 0.12);
  color: #A78BFA;
}

/* Nav label transition */
.nav-label {
  white-space: nowrap;
  overflow: hidden;
  opacity: 1;
  transition: opacity 0.2s ease, width 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

/* Sidebar Toggle Button */
.sidebar-toggle {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 14px;
  margin: 8px 12px 12px;
  border-radius: 8px;
  cursor: pointer;
  color: rgba(255, 255, 255, 0.4);
  font-size: 13px;
  transition: all 0.2s ease;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
}

.sidebar-toggle:hover {
  background: rgba(255, 255, 255, 0.06);
  color: rgba(255, 255, 255, 0.8);
}

/* ======================== Collapsed Sidebar ======================== */
.layout-sidebar.collapsed {
  width: 56px;
}

.layout-sidebar.collapsed .sidebar-nav {
  padding: 16px 8px;
}

.layout-sidebar.collapsed .nav-section-title {
  opacity: 0;
  height: 0;
  margin: 0;
  padding: 0;
  overflow: hidden;
  transition: opacity 0.15s ease, height 0.2s ease, margin 0.2s ease;
}

.layout-sidebar.collapsed .nav-item {
  justify-content: center;
  padding: 10px;
  gap: 0;
}

.layout-sidebar.collapsed .nav-label {
  width: 0;
  opacity: 0;
  overflow: hidden;
}

.layout-sidebar.collapsed .sidebar-toggle {
  justify-content: center;
  padding: 12px 10px;
  margin: 8px 8px 12px;
  gap: 0;
}

.layout-sidebar.collapsed .sidebar-toggle .nav-label {
  width: 0;
  opacity: 0;
  overflow: hidden;
}

/* ======================== Content Area ======================== */
.layout-content {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

/* Subject Filter */
.subject-filter {
  padding: 14px 24px;
  background: rgba(30, 30, 50, 0.35);
  border-bottom: 1px solid rgba(255, 255, 255, 0.05);
  overflow-x: auto;
}

/* Subject filter scrollbar */
.subject-filter::-webkit-scrollbar {
  height: 3px;
}
.subject-filter::-webkit-scrollbar-thumb {
  background: rgba(167, 139, 250, 0.2);
  border-radius: 3px;
}

.filter-container {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.subject-tag {
  padding: 6px 16px;
  background: transparent;
  border: 1px solid rgba(255, 255, 255, 0.12);
  color: rgba(255, 255, 255, 0.6);
  border-radius: 20px;
  cursor: pointer;
  transition: all 0.25s;
  font-size: 13px;
  font-weight: 500;
  white-space: nowrap;
}

.subject-tag:hover {
  border-color: rgba(167, 139, 250, 0.4);
  color: #A78BFA;
  background: rgba(167, 139, 250, 0.08);
}

.subject-tag.active {
  background: #A78BFA;
  color: #ffffff;
  border-color: #A78BFA;
  box-shadow: 0 2px 12px rgba(167, 139, 250, 0.3);
}

/* Main Content */
.frontend-main {
  flex: 1;
  max-width: 1400px;
  width: 100%;
  padding: 28px 24px;
  overflow-y: auto;
}

.frontend-main.no-padding {
  padding: 0;
  max-width: none;
  overflow: hidden;
}

/* Main content scrollbar */
.frontend-main::-webkit-scrollbar {
  width: 6px;
}
.frontend-main::-webkit-scrollbar-track {
  background: transparent;
}
.frontend-main::-webkit-scrollbar-thumb {
  background: rgba(167, 139, 250, 0.2);
  border-radius: 3px;
}
.frontend-main::-webkit-scrollbar-thumb:hover {
  background: rgba(167, 139, 250, 0.4);
}

/* ======================== Dropdown Menu ======================== */
:deep(.el-dropdown-menu) {
  background: rgba(30, 30, 50, 0.95);
  border: 1px solid rgba(255, 255, 255, 0.1);
  backdrop-filter: blur(10px);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);
}

:deep(.el-dropdown-menu__item) {
  color: #F5F3FF;
  padding: 10px 16px;
}

:deep(.el-dropdown-menu__item:hover) {
  background: rgba(167, 139, 250, 0.15) !important;
  color: #A78BFA;
}

:deep(.el-dropdown-menu__item.is-disabled) {
  color: #64748B;
}

:deep(.el-dropdown-menu__divider) {
  background: rgba(255, 255, 255, 0.08);
  margin: 4px 0;
}

/* ======================== Responsive ======================== */
@media (max-width: 1200px) {
  .header-container {
    padding: 10px 16px;
    gap: 16px;
  }

  .search-bar {
    max-width: 280px;
  }
}

@media (max-width: 768px) {
  .layout-sidebar {
    display: none;
  }

  .header-container {
    flex-wrap: wrap;
    padding: 10px 12px;
  }

  .header-left {
    order: 1;
  }

  .search-bar {
    width: 100%;
    max-width: none;
    order: 3;
  }

  .header-right {
    order: 2;
    flex: 1;
    justify-content: flex-end;
  }

  .username {
    display: none;
  }

  .subject-filter {
    padding: 10px 12px;
  }

  .frontend-main {
    padding: 16px 12px;
  }
}
</style>
