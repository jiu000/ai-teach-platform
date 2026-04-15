<template>
  <div class="teacher-layout">
    <el-container class="layout-container">
      <!-- 侧边栏 -->
      <el-aside width="200px" class="sidebar">
        <div class="sidebar-header">
          <h3>教师工作台</h3>
        </div>
        <el-menu
          :default-active="activeMenu"
          class="sidebar-menu"
          router
          :background-color="menuBgColor"
          :text-color="menuTextColor"
          :active-text-color="menuActiveTextColor"
        >
          <el-menu-item index="/teacher/dashboard">
            <el-icon><House /></el-icon>
            <span>工作台</span>
          </el-menu-item>
          <el-menu-item index="/teacher/articles">
            <el-icon><Document /></el-icon>
            <span>我的文章</span>
          </el-menu-item>
          <el-menu-item index="/teacher/videos">
            <el-icon><VideoPlay /></el-icon>
            <span>我的视频</span>
          </el-menu-item>
          <el-sub-menu index="/teacher/courses-group">
            <template #title>
              <el-icon><Reading /></el-icon>
              <span>课程管理</span>
            </template>
            <el-menu-item index="/teacher/courses">
              <span>我的课程</span>
            </el-menu-item>
            <el-menu-item index="/teacher/enrollments">
              <span>申请审批</span>
            </el-menu-item>
          </el-sub-menu>
          <el-menu-item index="/teacher/article/create">
            <el-icon><Edit /></el-icon>
            <span>发布文章</span>
          </el-menu-item>
          <el-menu-item index="/teacher/video/upload">
            <el-icon><Upload /></el-icon>
            <span>发布视频</span>
          </el-menu-item>
          <el-menu-item index="/teacher/course/create">
            <el-icon><FolderAdd /></el-icon>
            <span>发布课程</span>
          </el-menu-item>
        </el-menu>

        <div class="sidebar-footer">
          <el-button class="back-home-btn" @click="handleBackToHome">
            <el-icon><HomeFilled /></el-icon>
            <span>返回首页</span>
          </el-button>
        </div>
      </el-aside>

      <!-- 主内容区 -->
      <el-container>
        <!-- 顶部导航栏 -->
        <el-header class="header">
          <div class="header-left">
            <el-breadcrumb separator="/">
              <el-breadcrumb-item :to="{ path: '/teacher/dashboard' }">教师工作台</el-breadcrumb-item>
              <el-breadcrumb-item>{{ currentPageTitle }}</el-breadcrumb-item>
            </el-breadcrumb>
          </div>
          <div class="header-right">
            <el-dropdown @command="handleCommand">
              <span class="user-info">
                <el-avatar :size="32" :src="userStore.userInfo?.avatarUrl">
                  <el-icon><User /></el-icon>
                </el-avatar>
                <span class="username">{{ userStore.userInfo?.realName || userStore.userInfo?.username }}</span>
                <el-icon class="el-icon--right"><ArrowDown /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu class="glass-dropdown">
                  <el-dropdown-item command="profile">
                    <el-icon><User /></el-icon>
                    个人资料
                  </el-dropdown-item>
                  <el-dropdown-item command="changePassword">
                    <el-icon><Key /></el-icon>
                    修改密码
                  </el-dropdown-item>
                  <el-dropdown-item divided command="logout">
                    <el-icon><SwitchButton /></el-icon>
                    退出登录
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </el-header>

        <!-- 主内容 -->
        <el-main class="main-content">
          <router-view />
        </el-main>
      </el-container>
    </el-container>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import {
  House,
  Document,
  VideoPlay,
  Reading,
  Edit,
  Upload,
  FolderAdd,
  User,
  ArrowDown,
  Key,
  SwitchButton,
  HomeFilled
} from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const activeMenu = ref('')

// Menu colors for dark theme
const menuBgColor = 'transparent'
const menuTextColor = '#CBD5E1' // var(--color-text-secondary)
const menuActiveTextColor = '#6366F1' // var(--color-primary)

// 计算当前页面标题
const currentPageTitle = computed(() => {
  const titles: Record<string, string> = {
    '/teacher/dashboard': '工作台',
    '/teacher/articles': '我的文章',
    '/teacher/videos': '我的视频',
    '/teacher/courses': '我的课程',
    '/teacher/enrollments': '申请审批',
    '/teacher/course/create': '创建课程',
    '/teacher/article/create': '发布文章',
    '/teacher/video/upload': '发布视频',
    '/teacher/article/edit': '编辑文章',
    '/teacher/course/edit': '编辑课程'
  }
  return titles[route.path] || '教师工作台'
})

// 监听路由变化
watch(
  () => route.path,
  (newPath) => {
    activeMenu.value = newPath
  },
  { immediate: true }
)

// 处理下拉菜单命令
const handleCommand = (command: string) => {
  switch (command) {
    case 'profile':
      router.push('/profile')
      break
    case 'changePassword':
      router.push('/change-password')
      break
    case 'logout':
      handleLogout()
      break
  }
}

// 返回首页
const handleBackToHome = () => {
  router.push('/home')
}

// 处理退出登录
const handleLogout = async () => {
  try {
    await userStore.logout()
    ElMessage.success('退出登录成功')
    router.push('/login')
  } catch (error) {
    ElMessage.error('退出登录失败')
  }
}
</script>

<style scoped>
.teacher-layout {
  height: 100vh;
  background: transparent; /* Let the starry background show through */
}

.layout-container {
  height: 100%;
}

.sidebar {
  background: rgba(30, 30, 50, 0.15);
  border-right: 1px solid var(--color-border);
  display: flex;
  flex-direction: column;
}

.sidebar-header {
  padding: 20px;
  text-align: center;
  border-bottom: 1px solid var(--color-border);
}

.sidebar-header h3 {
  margin: 0;
  color: var(--color-text-primary);
  font-size: 18px;
  font-weight: 600;
}

.sidebar-menu {
  border-right: none;
  background: transparent !important;
  flex: 1;
}

.sidebar-menu .el-menu-item {
  height: 50px;
  line-height: 50px;
  border-radius: 8px;
  margin: 0 8px 4px;
}

.sidebar-menu .el-menu-item:hover {
  background-color: var(--color-bg-glass-dark) !important;
  color: var(--color-primary) !important;
}

.sidebar-menu .el-menu-item.is-active {
  background: linear-gradient(135deg, rgba(99, 102, 241, 0.15) 0%, rgba(139, 92, 246, 0.15) 100%) !important;
  color: var(--color-primary) !important;
}

.header {
  background: var(--color-bg-glass);
  backdrop-filter: blur(var(--blur-lg));
  border-bottom: 1px solid var(--color-border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  height: 60px !important;
}

.header-left {
  flex: 1;
}

.header-right {
  display: flex;
  align-items: center;
}

.user-info {
  display: flex;
  align-items: center;
  cursor: pointer;
  padding: 8px 12px;
  border-radius: 6px;
  transition: background-color 0.3s;
}

.user-info:hover {
  background-color: var(--color-bg-glass-dark);
}

.username {
  margin: 0 8px;
  font-size: 14px;
  color: var(--color-text-primary);
}

.main-content {
  background: transparent;
  margin: 0;
  padding: 20px;
}

.sidebar-footer {
  padding: 20px;
  border-top: 1px solid var(--color-border);
  display: flex;
  justify-content: center;
}

.back-home-btn {
  width: 100%;
  border-radius: 12px;
  background: var(--color-bg-glass);
  border: 1px solid var(--color-border);
  color: var(--color-text-primary);
  height: 40px;
  transition: all 0.3s ease;
}

.back-home-btn:hover {
  background: var(--color-bg-glass-dark);
  color: var(--color-primary);
  border-color: var(--color-primary);
}

/* Breadcrumb Styles */
:deep(.el-breadcrumb__item) {
  font-size: 14px;
}

:deep(.el-breadcrumb__inner) {
  color: var(--color-text-secondary) !important;
}

:deep(.el-breadcrumb__inner.is-link:hover) {
  color: var(--color-primary) !important;
}

:deep(.el-breadcrumb__item:last-child .el-breadcrumb__inner) {
  color: var(--color-text-primary) !important;
}

:deep(.el-menu-item) {
  display: flex;
  align-items: center;
}

:deep(.el-menu-item [class^="el-icon"]) {
  margin-right: 8px;
}

/* Dropdown Styles */
:deep(.glass-dropdown) {
  background: var(--color-bg-glass-solid) !important;
  backdrop-filter: blur(var(--blur-lg));
  border: 1px solid var(--color-border) !important;
}

:deep(.el-dropdown-menu__item) {
  color: var(--color-text-primary) !important;
}

:deep(.el-dropdown-menu__item:hover) {
  background-color: var(--color-bg-glass-dark) !important;
  color: var(--color-primary) !important;
}

/* ==================== 暗色透明卡片（统一教师工作台风格） ==================== */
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

/* 表格暗色 */
:deep(.el-table) {
  background: transparent !important;
  --el-table-bg-color: transparent;
  --el-table-tr-bg-color: transparent;
  --el-table-header-bg-color: rgba(255, 255, 255, 0.05);
  --el-table-border-color: var(--color-border);
  --el-table-text-color: var(--color-text-primary);
  --el-table-header-text-color: var(--color-text-primary);
}

:deep(.el-table__row:hover > td) {
  background-color: rgba(99, 102, 241, 0.08) !important;
}

:deep(.el-table th.el-table__cell) {
  background: rgba(255, 255, 255, 0.05) !important;
  color: var(--color-text-primary) !important;
  font-weight: 600;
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

/* 分页暗色 */
:deep(.el-pagination.is-background .el-pager li),
:deep(.el-pagination.is-background .btn-prev),
:deep(.el-pagination.is-background .btn-next) {
  background-color: rgba(255, 255, 255, 0.05) !important;
  color: var(--color-text-primary) !important;
  border: 1px solid var(--color-border) !important;
}

:deep(.el-pagination.is-background .el-pager li.is-active) {
  background-color: var(--color-primary) !important;
  color: #fff !important;
}

/* Empty 暗色 */
:deep(.el-empty__description p) {
  color: var(--color-text-muted) !important;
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

/* Form label 暗色 */
:deep(.el-form-item__label) {
  color: var(--color-text-primary) !important;
}
</style>

<!-- 非 scoped：处理 teleported 到 body 的下拉面板 -->
<style>
.el-select-dropdown {
  background: var(--color-bg-glass-solid, #1e1e32) !important;
  border: 1px solid var(--color-border, rgba(255,255,255,0.1)) !important;
}

.el-select-dropdown__item {
  color: var(--color-text-primary, #e0e0e0) !important;
}

.el-select-dropdown__item.hover,
.el-select-dropdown__item:hover {
  background-color: rgba(99, 102, 241, 0.12) !important;
}

.el-select-dropdown__item.is-hovering {
  background-color: rgba(99, 102, 241, 0.12) !important;
}

.el-select-dropdown__item.selected,
.el-select-dropdown__item.is-selected {
  color: var(--color-primary, #6366F1) !important;
  font-weight: 600;
}

.el-popper.is-light {
  background: var(--color-bg-glass-solid, #1e1e32) !important;
  border: 1px solid var(--color-border, rgba(255,255,255,0.1)) !important;
}

.el-popper.is-light .el-popper__arrow::before {
  background: var(--color-bg-glass-solid, #1e1e32) !important;
  border-color: var(--color-border, rgba(255,255,255,0.1)) !important;
}
</style>