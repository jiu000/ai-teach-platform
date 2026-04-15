<template>
  <div class="main-layout">
    <!-- Glass Navbar -->
    <nav class="glass-nav">
      <div class="nav-container">
        <div class="nav-left">
          <router-link to="/home" class="logo">
            <el-icon :size="28" color="#6366F1"><Reading /></el-icon>
            <span class="logo-text text-gradient">AI教学平台</span>
          </router-link>
        </div>

        <div class="nav-center">
          <template v-if="userStore.isAdmin">
            <router-link to="/admin/users" class="nav-link" active-class="nav-link-active">
              <el-icon><User /></el-icon>
              <span>用户管理</span>
            </router-link>
            <router-link to="/admin/subjects" class="nav-link" active-class="nav-link-active">
              <el-icon><Reading /></el-icon>
              <span>学科管理</span>
            </router-link>
          </template>
        </div>

        <div class="nav-right">
          <!-- Notification Bell -->
          <div class="notification-bell clickable" @click="router.push('/notifications')">
            <el-badge :value="unreadCount" :hidden="unreadCount === 0" :max="99">
              <el-icon :size="22"><Bell /></el-icon>
            </el-badge>
          </div>

          <el-dropdown @command="handleCommand" trigger="click">
            <div class="user-dropdown clickable">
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
    <main class="main-content">
      <slot />
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown, User, Lock, Reading, SwitchButton, Bell } from '@element-plus/icons-vue'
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
          type: 'warning',
          customClass: 'glass-confirm-dialog'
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
.main-layout {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background-color: transparent; /* Let the starry sky background show through */
  overflow: hidden;
}

/* Glass Navbar */
.glass-nav {
  position: fixed;
  top: 16px;
  left: 16px;
  right: 16px;
  z-index: 100;
  background: var(--color-bg-glass);
  backdrop-filter: blur(var(--blur-lg));
  -webkit-backdrop-filter: blur(var(--blur-lg));
  border: 1px solid var(--color-border);
  border-radius: 16px;
  box-shadow: var(--shadow-lg);
  animation: slideDown 0.5s ease-out;
  transition: all 0.3s ease;
}

/* Light Theme Navbar */
:root.light .glass-nav {
  background: rgba(255, 255, 255, 0.8);
  border: 1px solid rgba(99, 102, 241, 0.1);
  box-shadow: 0 4px 16px rgba(99, 102, 241, 0.1);
}

/* Dark Theme Navbar */
:root.dark .glass-nav {
  background: rgba(30, 30, 50, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.1);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);
}

@keyframes slideDown {
  from {
    opacity: 0;
    transform: translateY(-20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.nav-container {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 24px;
  max-width: 1400px;
  margin: 0 auto;
}

.nav-left {
  display: flex;
  align-items: center;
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

.nav-link {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 10px 16px;
  border-radius: 12px;
  color: var(--color-text-secondary);
  text-decoration: none;
  font-weight: 500;
  transition: all 0.2s ease;
  cursor: pointer;
}

.nav-link:hover {
  background: rgba(99, 102, 241, 0.1);
  color: var(--color-primary);
}

.nav-link-active {
  background: linear-gradient(135deg, rgba(99, 102, 241, 0.15) 0%, rgba(139, 92, 246, 0.15) 100%);
  color: var(--color-primary);
}

.nav-right {
  display: flex;
  align-items: center;
  gap: 8px;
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
  background: rgba(99, 102, 241, 0.1);
  color: var(--color-primary);
}

.user-dropdown {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 12px;
  border-radius: 12px;
  transition: all 0.2s ease;
}

.user-dropdown:hover {
  background: rgba(99, 102, 241, 0.1);
}

.user-avatar {
  border: 2px solid rgba(99, 102, 241, 0.3);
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
  color: var(--color-text-muted);
  transition: transform 0.2s ease;
}

.user-dropdown:hover .dropdown-icon {
  transform: rotate(180deg);
}

/* Main Content */
.main-content {
  flex: 1;
  padding: 100px 24px 24px;
  max-width: 1400px;
  width: 100%;
  margin: 0 auto;
  overflow-y: auto;
}

/* Dropdown Styles */
:deep(.glass-dropdown) {
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border: 1px solid rgba(255, 255, 255, 0.3);
  border-radius: 12px;
  box-shadow: 0 20px 60px rgba(99, 102, 241, 0.2);
  padding: 8px;
}

:deep(.dropdown-item) {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px;
  border-radius: 8px;
  transition: all 0.2s ease;
  cursor: pointer;
}

:deep(.dropdown-item:hover) {
  background: rgba(99, 102, 241, 0.1);
}

:deep(.dropdown-item-danger:hover) {
  background: rgba(239, 68, 68, 0.1);
  color: #EF4444;
}

/* Responsive */
@media (max-width: 768px) {
  .glass-nav {
    top: 8px;
    left: 8px;
    right: 8px;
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

  .main-content {
    padding: 80px 16px 16px;
  }
}
</style>
