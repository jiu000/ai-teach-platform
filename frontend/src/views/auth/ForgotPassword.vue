<template>
  <div class="auth-page">
    <div class="auth-container">
      <div class="glass-card auth-card">
        <div class="auth-header">
          <div class="logo-wrapper">
            <el-icon :size="40" color="#6366F1"><Key /></el-icon>
          </div>
          <h1 class="auth-title">重置密码</h1>
          <p class="auth-subtitle">找回您的账户访问权限</p>
        </div>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          class="auth-form"
          @submit.prevent="handleReset"
        >
          <el-form-item prop="email">
            <el-input
              v-model="form.email"
              placeholder="请输入邮箱"
              size="large"
              :prefix-icon="Message"
              class="glass-input"
            />
          </el-form-item>

          <el-form-item prop="verificationCode">
            <el-input
              v-model="form.verificationCode"
              placeholder="请输入验证码"
              size="large"
              :prefix-icon="Key"
              class="glass-input"
            >
              <template #append>
                <el-button
                  :disabled="sendingCode || countdown > 0"
                  @click="sendVerificationCode"
                  class="code-btn"
                >
                  {{ countdown > 0 ? `${countdown}s` : '发送验证码' }}
                </el-button>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item prop="newPassword">
            <el-input
              v-model="form.newPassword"
              type="password"
              placeholder="请输入新密码（8-100位）"
              size="large"
              :prefix-icon="Lock"
              show-password
              class="glass-input"
            />
          </el-form-item>

          <el-form-item prop="confirmPassword">
            <el-input
              v-model="form.confirmPassword"
              type="password"
              placeholder="请确认新密码"
              size="large"
              :prefix-icon="Lock"
              show-password
              class="glass-input"
              @keyup.enter="handleReset"
            />
          </el-form-item>

          <el-button
            type="primary"
            size="large"
            class="submit-btn"
            :loading="loading"
            @click="handleReset"
          >
            重置密码
          </el-button>
        </el-form>

        <div class="auth-footer">
          <span>想起密码了？</span>
          <router-link to="/login" class="link-primary">立即登录</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Message, Lock, Key } from '@element-plus/icons-vue'
import { authApi } from '@/api'
import type { ResetPasswordRequest } from '@/types'

const router = useRouter()

const formRef = ref<FormInstance>()
const loading = ref(false)
const sendingCode = ref(false)
const countdown = ref(0)

const form = reactive<ResetPasswordRequest>({
  email: '',
  newPassword: '',
  confirmPassword: '',
  verificationCode: ''
})

const validatePasswordConfirm = (_rule: any, value: string, callback: any) => {
  if (value !== form.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const rules: FormRules = {
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
  ],
  verificationCode: [
    { required: true, message: '请输入验证码', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 8, max: 100, message: '密码长度为8-100位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { validator: validatePasswordConfirm, trigger: 'blur' }
  ]
}

const sendVerificationCode = async () => {
  if (!form.email) {
    ElMessage.warning('请先输入邮箱')
    return
  }

  const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
  if (!emailRegex.test(form.email)) {
    ElMessage.warning('请输入正确的邮箱格式')
    return
  }

  sendingCode.value = true
  try {
    await authApi.sendCode({
      email: form.email,
      type: 'FORGOT_PASSWORD'
    })
    ElMessage.success('验证码已发送，请查收邮件')

    // 开始倒计时
    countdown.value = 60
    const timer = setInterval(() => {
      countdown.value--
      if (countdown.value <= 0) {
        clearInterval(timer)
      }
    }, 1000)
  } catch (error) {
    // 错误已在拦截器中处理
  } finally {
    sendingCode.value = false
  }
}

const handleReset = async () => {
  if (!formRef.value) return

  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        await authApi.resetPassword(form)
        ElMessage.success('密码重置成功，请使用新密码登录')
        router.push('/login')
      } catch (error) {
        // 错误已在拦截器中处理
      } finally {
        loading.value = false
      }
    }
  })
}
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  overflow: hidden;
}

.auth-container {
  width: 100%;
  max-width: 440px;
}

.auth-card {
  padding: 48px;
  background: rgba(255, 255, 255, 0.1);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border: 1px solid rgba(255, 255, 255, 0.1);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.2);
  border-radius: 16px;
}

.auth-header {
  text-align: center;
  margin-bottom: 40px;
}

.logo-wrapper {
  width: 64px;
  height: 64px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 24px;
  border: 1px solid rgba(255, 255, 255, 0.2);
}

.auth-title {
  font-size: 28px;
  font-weight: 700;
  color: #FFFFFF;
  margin-bottom: 8px;
}

.auth-subtitle {
  color: rgba(255, 255, 255, 0.7);
  font-size: 16px;
}

.auth-form {
  margin-bottom: 24px;
}

.link-primary {
  color: #818CF8;
  text-decoration: none;
  font-size: 14px;
  font-weight: 500;
  transition: color 0.2s;
}

.link-primary:hover {
  color: #A5B4FC;
}

.submit-btn {
  width: 100%;
  height: 48px;
  font-size: 16px;
  font-weight: 600;
  background: linear-gradient(135deg, #6366F1 0%, #4F46E5 100%);
  border: none;
  border-radius: 12px;
}

.submit-btn:hover {
  opacity: 0.9;
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(99, 102, 241, 0.3);
}

.auth-footer {
  text-align: center;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.6);
}

.auth-footer span {
  margin-right: 8px;
}

/* Glass Input Overrides */
:deep(.glass-input .el-input__wrapper) {
  background: rgba(255, 255, 255, 0.05) !important;
  box-shadow: none !important;
  border: 1px solid rgba(255, 255, 255, 0.1) !important;
}

:deep(.glass-input .el-input__wrapper.is-focus) {
  background: rgba(255, 255, 255, 0.1) !important;
  border-color: #6366F1 !important;
  box-shadow: 0 0 0 1px #6366F1 !important;
}

:deep(.glass-input .el-input__inner) {
  color: white !important;
}

:deep(.glass-input .el-input__prefix) {
  color: rgba(255, 255, 255, 0.6);
}

:deep(.el-input-group__append) {
  background: transparent;
  box-shadow: none;
  border: none;
  padding: 0;
}

.code-btn {
  border-top-left-radius: 0;
  border-bottom-left-radius: 0;
  border-top-right-radius: 12px;
  border-bottom-right-radius: 12px;
  height: 100%;
  margin-left: -1px;
  color: #818CF8;
  font-weight: 600;
  background-color: transparent;
}

.code-btn:hover {
  background-color: rgba(167, 139, 250, 0.1);
}
</style>
