<template>
  <el-container class="admin-layout">
    <el-aside width="240px" class="admin-aside glass-panel">
      <div class="aside-header">
        <div class="logo-icon">
          <el-icon><Monitor /></el-icon>
        </div>
        <h2>管理后台</h2>
      </div>
      <el-menu
        :default-active="activeMenu"
        router
        class="admin-menu glass-menu"
        :collapse-transition="false"
      >
        <el-menu-item index="/admin/users">
          <el-icon><User /></el-icon>
          <span>用户管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/subjects">
          <el-icon><Collection /></el-icon>
          <span>学科管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/articles">
          <el-icon><Document /></el-icon>
          <span>文章管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/videos">
          <el-icon><VideoCamera /></el-icon>
          <span>视频管理</span>
        </el-menu-item>
        <el-sub-menu index="/admin/courses-group">
          <template #title>
            <el-icon><Reading /></el-icon>
            <span>课程管理</span>
          </template>
          <el-menu-item index="/admin/courses">
            <span>课程列表</span>
          </el-menu-item>
          <el-menu-item index="/admin/enrollments">
            <span>申请审批</span>
          </el-menu-item>
        </el-sub-menu>
        <el-menu-item index="/admin/video-audit">
          <el-icon><Stamp /></el-icon>
          <span>审核管理</span>
        </el-menu-item>
      </el-menu>
      
      <div class="aside-footer">
        <el-button class="back-home-btn" @click="handleBackToHome">
          <el-icon><HomeFilled /></el-icon>
          <span>返回首页</span>
        </el-button>
      </div>
    </el-aside>
    
    <el-main class="admin-main">
      <div class="admin-content-wrapper">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </div>
    </el-main>
  </el-container>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { User, Collection, Document, VideoCamera, Monitor, HomeFilled, Stamp, Reading } from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()

const activeMenu = computed(() => route.path)

const handleBackToHome = () => {
  router.push('/home')
}
</script>

<style scoped>
.admin-layout {
  height: 100vh;
  /* Background handled by global body style (mesh gradient) */
}

.admin-aside {
  background: rgba(30, 30, 50, 0.15);
  /* backdrop-filter: blur(8px); */
  /* -webkit-backdrop-filter: blur(0px); */
  border-right: 1px solid var(--color-border);
  display: flex;
  flex-direction: column;
  transition: all 0.3s ease;
  z-index: 10;
}

.aside-header {
  padding: 24px;
  display: flex;
  align-items: center;
  gap: 12px;
  border-bottom: 1px solid var(--color-border);
}

.logo-icon {
  width: 32px;
  height: 32px;
  background: linear-gradient(135deg, #6366F1 0%, #8B5CF6 100%);
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
}

.aside-header h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: var(--color-text-primary);
  letter-spacing: 0.5px;
}

.admin-menu {
  flex: 1;
  border: none;
  background: transparent;
  padding: 16px 0;
}

.admin-menu :deep(.el-menu-item) {
  height: 50px;
  line-height: 50px;
  margin: 4px 16px;
  border-radius: 12px;
  color: var(--color-text-primary);
  border: 1px solid transparent;
  background: transparent;
}

.admin-menu :deep(.el-menu-item:hover) {
  background: var(--color-bg-glass-dark);
  color: var(--color-primary);
}

.admin-menu :deep(.el-menu-item.is-active) {
  background: var(--color-bg-glass);
  color: var(--color-primary);
  border-color: var(--color-primary);
  font-weight: 600;
}

.admin-menu :deep(.el-icon) {
  font-size: 18px;
  margin-right: 10px;
}

/* Sub-menu (课程管理 dropdown) */
.admin-menu :deep(.el-sub-menu__title) {
  height: 50px;
  line-height: 50px;
  margin: 4px 16px;
  border-radius: 12px;
  color: var(--color-text-primary);
  background: transparent;
}

.admin-menu :deep(.el-sub-menu__title:hover) {
  background: var(--color-bg-glass-dark);
  color: var(--color-primary);
}

.admin-menu :deep(.el-sub-menu.is-active > .el-sub-menu__title) {
  color: var(--color-primary);
}

.admin-menu :deep(.el-sub-menu .el-menu) {
  background: transparent;
}

.admin-menu :deep(.el-sub-menu .el-menu .el-menu-item) {
  height: 44px;
  line-height: 44px;
  margin: 2px 16px 2px 32px;
  padding-left: 20px !important;
  font-size: 14px;
}

.admin-menu :deep(.el-sub-menu__icon-arrow) {
  color: var(--color-text-secondary);
}

.aside-footer {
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

.admin-main {
  padding: 24px;
  overflow-y: auto;
}

.admin-content-wrapper {
  background: rgba(30, 30, 50, 0.15);
  /* backdrop-filter: blur(8px); */
  /* -webkit-backdrop-filter: blur(8px); */
  border-radius: 24px;
  padding: 24px;
  border: 1px solid var(--color-border);
  min-height: 100%;
  box-shadow: var(--shadow-lg);
  transition: all 0.3s ease;
}

/* Transitions */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.3s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

/* ==================== 暗色透明组件（统一管理后台风格） ==================== */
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
