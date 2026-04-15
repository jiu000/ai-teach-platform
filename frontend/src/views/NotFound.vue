<template>
  <div class="not-found-page">
    <div class="not-found-content">
      <div class="error-visual">
        <div class="error-number">404</div>
        <div class="error-icon">
          <el-icon :size="80"><Warning /></el-icon>
        </div>
      </div>

      <h1 class="error-title text-gradient">页面不存在</h1>
      <p class="error-description">
        抱歉，您访问的页面不存在或已被删除
      </p>

      <div class="error-actions">
        <router-link to="/home" class="glass-btn">
          <el-icon><HomeFilled /></el-icon>
          <span>返回首页</span>
        </router-link>
        <button class="glass-btn glass-btn-outline" @click="goBack">
          <el-icon><ArrowLeft /></el-icon>
          <span>返回上一页</span>
        </button>
      </div>
    </div>

    <!-- Floating Decorations -->
    <div class="orb orb-1"></div>
    <div class="orb orb-2"></div>
    <div class="orb orb-3"></div>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { Warning, HomeFilled, ArrowLeft } from '@element-plus/icons-vue'

const router = useRouter()

const goHome = () => {
  router.push('/home')
}

const goBack = () => {
  router.back()
}
</script>

<style scoped>
.not-found-page {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 20px;
  position: relative;
  overflow: hidden;
}

.not-found-content {
  text-align: center;
  max-width: 480px;
  animation: fadeInUp 0.6s ease-out;
}

@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.error-visual {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 24px;
  margin-bottom: 32px;
}

.error-number {
  font-size: 120px;
  font-weight: 700;
  background: linear-gradient(135deg, #6366F1 0%, #8B5CF6 50%, #A78BFA 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  line-height: 1;
}

.error-icon {
  width: 120px;
  height: 120px;
  background: rgba(255, 255, 255, 0.6);
  backdrop-filter: blur(12px);
  border: 1px solid rgba(255, 255, 255, 0.4);
  border-radius: 30px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 8px 32px rgba(99, 102, 241, 0.15);
  animation: pulse 2s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.05);
  }
}

.error-icon .el-icon {
  color: #EF4444;
}

.error-title {
  font-size: 32px;
  font-weight: 700;
  margin-bottom: 12px;
}

.error-description {
  font-size: 16px;
  color: var(--color-text-secondary);
  margin-bottom: 32px;
  line-height: 1.6;
}

.error-actions {
  display: flex;
  gap: 12px;
  justify-content: center;
  flex-wrap: wrap;
}

.glass-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 14px 28px;
  border-radius: 12px;
  font-size: 15px;
  font-weight: 600;
  transition: all 0.3s ease;
}

/* Floating Orbs */
.orb {
  position: fixed;
  border-radius: 50%;
  filter: blur(40px);
  opacity: 0.5;
  pointer-events: none;
  z-index: -1;
  animation: float 20s ease-in-out infinite;
}

.orb-1 {
  width: 300px;
  height: 300px;
  top: 10%;
  right: 5%;
  background: radial-gradient(circle, rgba(99, 102, 241, 0.3) 0%, transparent 70%);
  animation-delay: 0s;
}

.orb-2 {
  width: 250px;
  height: 250px;
  bottom: 15%;
  left: 10%;
  background: radial-gradient(circle, rgba(139, 92, 246, 0.25) 0%, transparent 70%);
  animation-delay: -7s;
}

.orb-3 {
  width: 200px;
  height: 200px;
  top: 50%;
  left: 50%;
  background: radial-gradient(circle, rgba(167, 139, 250, 0.2) 0%, transparent 70%);
  animation-delay: -14s;
}

@keyframes float {
  0%, 100% {
    transform: translate(0, 0) scale(1);
  }
  25% {
    transform: translate(30px, -30px) scale(1.05);
  }
  50% {
    transform: translate(-20px, 20px) scale(0.95);
  }
  75% {
    transform: translate(-30px, -20px) scale(1.02);
  }
}

/* Responsive */
@media (max-width: 768px) {
  .error-visual {
    flex-direction: column;
    gap: 16px;
  }

  .error-number {
    font-size: 80px;
  }

  .error-icon {
    width: 100px;
    height: 100px;
  }

  .error-icon .el-icon {
    font-size: 48px;
  }

  .error-title {
    font-size: 24px;
  }

  .error-actions {
    flex-direction: column;
  }

  .glass-btn {
    width: 100%;
    justify-content: center;
  }

  .orb {
    display: none;
  }
}
</style>
