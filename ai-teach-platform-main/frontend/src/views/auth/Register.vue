<template>
  <div class="register-container">
    <div class="register-content">
      <div class="register-header">
        <div class="logo-container">
          <el-icon :size="40" color="#6366F1"><Reading /></el-icon>
          <span class="app-name">智能教学平台</span>
        </div>
        <p class="app-slogan">开启您的智能化学习之旅</p>
      </div>

      <div class="glass-card register-card">
        <h2 class="card-title">创建账号</h2>
        <p class="card-subtitle">填写以下信息完成注册</p>
        
        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          class="auth-form"
          @submit.prevent="handleRegister"
        >
          <el-form-item prop="username">
            <el-input
              v-model="form.username"
              placeholder="用户名 (3-50位字母数字)"
              :prefix-icon="User"
              @blur="checkUsername"
            />
          </el-form-item>

          <el-form-item prop="email">
            <el-input
              v-model="form.email"
              placeholder="电子邮箱"
              :prefix-icon="Message"
              @blur="checkEmail"
            />
          </el-form-item>

          <el-form-item prop="verificationCode">
            <el-input
              v-model="form.verificationCode"
              placeholder="验证码"
              :prefix-icon="Key"
            >
              <template #append>
                <el-button
                  class="code-btn"
                  :disabled="sendingCode || countdown > 0"
                  @click="sendVerificationCode"
                >
                  {{ countdown > 0 ? `${countdown}s` : '获取验证码' }}
                </el-button>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="密码 (8-100位)"
              :prefix-icon="Lock"
              show-password
            />
          </el-form-item>

          <el-form-item prop="confirmPassword">
            <el-input
              v-model="form.confirmPassword"
              type="password"
              placeholder="确认密码"
              :prefix-icon="Lock"
              show-password
              @keyup.enter="handleRegister"
            />
          </el-form-item>

          <el-form-item>
            <el-button
              type="primary"
              :loading="loading"
              @click="handleRegister"
              class="submit-btn"
            >
              立即注册
            </el-button>
          </el-form-item>

          <div class="auth-footer">
            <span>已有账号？</span>
            <router-link to="/login" class="link-text">立即登录</router-link>
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { User, Message, Lock, Key, Reading } from '@element-plus/icons-vue'
import { authApi, userApi } from '@/api'
import type { UserRegisterRequest } from '@/types'

const router = useRouter()

const formRef = ref<FormInstance>()
const loading = ref(false)
const sendingCode = ref(false)
const countdown = ref(0)

const form = reactive<UserRegisterRequest>({
  username: '',
  email: '',
  password: '',
  confirmPassword: '',
  verificationCode: ''
})

const validatePasswordConfirm = (_rule: any, value: string, callback: any) => {
  if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const rules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 50, message: '用户名长度为3-50位', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]+$/, message: '用户名只能包含字母、数字和下划线', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
  ],
  verificationCode: [
    { required: true, message: '请输入验证码', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 8, max: 100, message: '密码长度为8-100位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: validatePasswordConfirm, trigger: 'blur' }
  ]
}

const checkUsername = async () => {
  if (!form.username) return

  try {
    const res = await userApi.checkUsername(form.username)
    if (res.code === 200 && res.data) {
      ElMessage.warning('用户名已存在')
    }
  } catch (error) {
    // 忽略错误
  }
}

const checkEmail = async () => {
  if (!form.email) return

  try {
    const res = await userApi.checkEmail(form.email)
    if (res.code === 200 && res.data) {
      ElMessage.warning('邮箱已被注册')
    }
  } catch (error) {
    // 忽略错误
  }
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
      type: 'REGISTRATION'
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

const handleRegister = async () => {
  if (!formRef.value) return

  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        await authApi.register(form)
        ElMessage.success('注册成功，请登录')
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
.register-container {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  position: relative;
  padding: 20px;
  overflow: hidden;
}

.register-content {
  position: relative;
  z-index: 1;
  width: 100%;
  max-width: 440px;
}

.register-header {
  text-align: center;
  animation: slideDown 0.8s ease-out;
  margin-bottom: 16px;
}

.logo-container {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  margin-bottom: 6px;
}

.app-name {
  font-size: 28px;
  font-weight: 700;
  color: #FFFFFF;
}

.app-slogan {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.7);
  letter-spacing: 0;
  margin: 0;
}

.glass-card {
  width: 100%;
  background: rgba(255, 255, 255, 0.1);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 16px;
  padding: 32px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.2);
  animation: slideUp 0.8s ease-out;
}

.card-title {
  font-size: 22px;
  font-weight: 700;
  color: #FFFFFF;
  margin: 0 0 6px 0;
  text-align: center;
}

.card-subtitle {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.7);
  margin: 0 0 20px 0;
  text-align: center;
}

/* Form Styles */
:deep(.el-form) {
  margin-bottom: 0;
}

:deep(.el-form-item) {
  margin-bottom: 15px;
}

:deep(.el-form-item:last-child) {
  margin-bottom: 0;
}

:deep(.el-input__wrapper) {
  background-color: rgba(255, 255, 255, 0.05);
  box-shadow: none !important;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 12px;
  padding: 4px 12px;
  transition: all 0.3s ease;
}

:deep(.el-input__wrapper:hover),
:deep(.el-input__wrapper.is-focus) {
  background-color: rgba(255, 255, 255, 0.1);
  border-color: #6366F1;
  box-shadow: 0 0 0 1px #6366F1 !important;
}

:deep(.el-input__inner) {
  height: 40px;
  font-size: 14px;
  color: #FFFFFF;
}

:deep(.el-input__inner::placeholder) {
  color: rgba(255, 255, 255, 0.6);
}

:deep(.el-input__prefix) {
  color: rgba(255, 255, 255, 0.6);
}

:deep(.el-input-group__append) {
  background-color: transparent;
  border: none;
  padding: 0;
  box-shadow: none;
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
  font-size: 13px;
  padding: 0 12px;
}

.code-btn:hover {
  background-color: rgba(167, 139, 250, 0.1);
}

.submit-btn {
  height: 42px;
  font-size: 15px;
  font-weight: 600;
  background: linear-gradient(135deg, #6366F1 0%, #4F46E5 100%);
  border: none;
  border-radius: 12px;
  transition: all 0.3s ease;
  color: white;
  width: 100%;
}

.submit-btn:hover {
  opacity: 0.9;
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(99, 102, 241, 0.3);
}

.auth-footer {
  margin-top: 16px;
  text-align: center;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.6);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
}

.link-text {
  color: #818CF8;
  font-weight: 600;
  text-decoration: none;
  transition: color 0.2s;
}

.link-text:hover {
  color: #A5B4FC;
  text-decoration: none;
}

@keyframes slideDown {
  from { opacity: 0; transform: translateY(-20px); }
  to { opacity: 1; transform: translateY(0); }
}

@keyframes slideUp {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}

/* Responsive */
@media (max-width: 640px) {
  .register-content {
    max-width: 100%;
  }
  
  .glass-card {
    padding: 24px;
  }
}
</style>
