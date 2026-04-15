<template>
  <div class="simple-layout">
    <!-- Glass Navigation Bar -->
    <nav class="glass-nav">
      <div class="nav-container">
        <!-- Left: Platform Logo -->
        <div class="nav-left" @click="router.push('/home')">
          <div class="logo">
            <el-icon :size="28" color="#6366F1"><Reading /></el-icon>
            <span class="logo-text">AI教学平台</span>
          </div>
        </div>

        <!-- Center: Empty (hidden for this layout) -->
        <div class="nav-center"></div>

        <!-- Right: Notification + User Dropdown -->
        <div class="nav-right">
          <!-- Notification Bell -->
          <div class="notification-bell" @click="router.push('/notifications')">
            <el-badge :value="unreadCount" :hidden="unreadCount === 0" :max="99">
              <el-icon :size="22"><Bell /></el-icon>
            </el-badge>
          </div>

          <el-dropdown @command="handleCommand" trigger="click">
            <div class="user-dropdown">
              <el-avatar :size="40" :src="userStore.userInfo?.avatarUrl || ''" class="user-avatar">
                {{ userStore.userInfo?.username?.charAt(0).toUpperCase() || 'U' }}
              </el-avatar>
              <div class="user-info">
                <span class="username">{{ userStore.userInfo?.realName || userStore.userInfo?.username }}</span>
                <el-tag :type="getUserTypeTag(userStore.userInfo?.userType)" size="small" effect="plain">
                  {{ getUserTypeText(userStore.userInfo?.userType) }}
                </el-tag>
              </div>
              <el-icon class="dropdown-icon"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu class="glass-dropdown">
                <el-dropdown-item command="profile" class="dropdown-item">
                  <el-icon><User /></el-icon>
                  <span>个人资料</span>
                </el-dropdown-item>
                <el-dropdown-item command="changePassword" class="dropdown-item">
                  <el-icon><Lock /></el-icon>
                  <span>修改密码</span>
                </el-dropdown-item>
                <el-dropdown-item divided command="logout" class="dropdown-item dropdown-item-danger">
                  <el-icon><SwitchButton /></el-icon>
                  <span>退出登录</span>
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </nav>

    <!-- Main Content -->
    <main class="simple-main">
      <slot />
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Reading, User, Lock, SwitchButton, ArrowDown, Bell } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { notificationApi } from '@/api'
import type { UserType } from '@/types'

const router = useRouter()
const userStore = useUserStore()

/** 未读站内信数量 */
const unreadCount = ref(0)

const loadUnreadCount = async () => {
  try {
    const res = await notificationApi.getUnreadCount()
    unreadCount.value = res.data ?? 0
  } catch {
    // 静默失败
  }
}

onMounted(() => {
  loadUnreadCount()
})

const getUserTypeText = (type?: UserType) => {
  const typeMap: Record<UserType, string> = {
    STUDENT: '学生',
    TEACHER: '教师',
    ADMIN: '管理员',
    SUPER_ADMIN: '超级管理员'
  }
  return type ? typeMap[type] : '-'
}

const getUserTypeTag = (type?: UserType) => {
  const typeMap: Record<UserType, any> = {
    STUDENT: 'info',
    TEACHER: 'success',
    ADMIN: 'warning',
    SUPER_ADMIN: 'danger'
  }
  return type ? typeMap[type] : ''
}

const handleCommand = async (command: string) => {
  switch (command) {
    case 'profile':
      router.push('/profile')
      break
    case 'changePassword':
      router.push('/change-password')
      break
    case 'logout':
      try {
        await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        })
        await userStore.logout()
        ElMessage.success('已退出登录')
        router.push('/login')
      } catch {
        // 用户取消
      }
      break
  }
}
</script>

<style scoped>
.simple-layout {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: transparent;
  position: relative;
  overflow: hidden;
}

/* Navigation Bar */
.glass-nav {
  position: fixed;
  top: 16px;
  left: 50%;
  transform: translateX(-50%);
  width: 100%;
  max-width: calc(100% - 32px);
  background: transparent;
  backdrop-filter: none;
  -webkit-backdrop-filter: none;
  border: none;
  border-radius: 0;
  z-index: 9999;
  box-shadow: none;
  transition: all 0.3s ease;
  pointer-events: none; /* Allow clicks to pass through empty areas */
}

.nav-container {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0;
  width: 100%;
  gap: 20px;
  pointer-events: auto; /* Re-enable clicks for nav items */
}

.nav-left {
  display: flex;
  align-items: center;
  padding: 12px 24px;
  background: var(--color-bg-glass);
  backdrop-filter: blur(var(--blur-md));
  -webkit-backdrop-filter: blur(var(--blur-md));
  border: 1px solid var(--color-border);
  border-radius: 16px;
  box-shadow: var(--shadow-lg);
  cursor: pointer;
  transition: all 0.3s ease;
}

/* Dark Theme Nav Left */
:root.dark .nav-left {
  background: rgba(30, 30, 50, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.1);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);
}

.nav-left:hover {
  background: var(--color-bg-glass-dark);
  box-shadow: var(--shadow-xl);
  border-color: var(--color-border-dark);
}

/* Dark Theme Nav Left Hover */
:root.dark .nav-left:hover {
  background: rgba(30, 30, 50, 0.85);
  border-color: rgba(99, 102, 241, 0.3);
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.4);
}

.logo {
  display: flex;
  align-items: center;
  gap: 12px;
  text-decoration: none;
  cursor: pointer;
}

.logo-text {
  font-size: 24px;
  font-weight: 700;
  background: linear-gradient(135deg, #6366F1 0%, #8B5CF6 50%, #A78BFA 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.nav-center {
  display: flex;
  align-items: center;
  gap: 8px;
}

.nav-right {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 24px;
  background: var(--color-bg-glass);
  border: 1px solid var(--color-border);
  border-radius: 16px;
  box-shadow: var(--shadow-lg);
  transition: all 0.3s ease;
}

.notification-bell {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 10px;
  border-radius: 12px;
  color: var(--color-text-secondary);
  transition: all 0.2s ease;
  cursor: pointer;
}

.notification-bell:hover {
  background: rgba(99, 102, 241, 0.2);
  color: var(--color-primary);
}

/* Dark Theme Nav Right */
:root.dark .nav-right {
  background: rgba(30, 30, 50, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.1);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);
}

.user-dropdown {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 12px;
  border-radius: 12px;
  transition: all 0.2s ease;
  cursor: pointer;
}

.user-dropdown:hover {
  background: rgba(99, 102, 241, 0.2);
}

.user-avatar {
  border: 2px solid rgba(99, 102, 241, 0.4);
  background: linear-gradient(135deg, #6366F1 0%, #8B5CF6 100%);
}

.user-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.username {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.dropdown-icon {
  color: rgba(255, 255, 255, 0.6);
  transition: transform 0.2s ease;
}

.user-dropdown:hover .dropdown-icon {
  transform: rotate(180deg);
}

/* Main Content */
.simple-main {
  flex: 1;
  padding: 100px 24px 40px;
  max-width: 1200px;
  width: 100%;
  margin: 0 auto;
  overflow-y: auto;
}

/* Dropdown Styles */
:deep(.glass-dropdown) {
  background: var(--color-bg-glass-solid) !important;
  backdrop-filter: blur(var(--blur-lg));
  -webkit-backdrop-filter: blur(var(--blur-lg));
  border: 1px solid var(--color-border) !important;
  border-radius: 12px;
  box-shadow: var(--shadow-xl) !important;
  padding: 8px;
}

/* Dark Theme Dropdown */
:root.dark :deep(.glass-dropdown) {
  background: rgba(30, 30, 50, 0.95) !important;
  border: 1px solid rgba(255, 255, 255, 0.1) !important;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.4) !important;
}

:deep(.dropdown-item) {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px;
  border-radius: 8px;
  transition: all 0.2s ease;
  cursor: pointer;
  color: var(--color-text-primary) !important;
  background: transparent !important;
}

/* Dark Theme Dropdown Item */
:root.dark :deep(.dropdown-item) {
  color: #F5F3FF !important;
}

:deep(.dropdown-item:hover) {
  background: var(--color-bg-glass-dark) !important;
  color: var(--color-primary) !important;
}

/* Dark Theme Dropdown Item Hover */
:root.dark :deep(.dropdown-item:hover) {
  background: rgba(255, 255, 255, 0.1) !important;
  color: #A78BFA !important;
}

:deep(.dropdown-item-danger:hover) {
  background: rgba(239, 68, 68, 0.1) !important;
  color: #EF4444 !important;
}

/* Responsive */
@media (max-width: 768px) {
  .glass-nav {
    top: 8px;
    left: 8px;
    width: calc(100% - 16px);
    transform: none;
    border-radius: 12px;
  }

  .nav-container {
    padding: 10px 16px;
  }

  .nav-center {
    display: none;
  }

  .user-info {
    display: none;
  }

  .simple-main {
    padding: 80px 16px 16px;
  }
}
</style>