<template>
  <SimpleLayout>
    <div class="page-container">
      <div class="glass-container">
        <div class="page-header">
          <h1 class="page-title">修改密码</h1>
          <p class="page-subtitle">定期修改密码可以提高账户安全性</p>
        </div>

        <div class="content-wrapper">
          <div class="glass-card form-card">
            <el-form
              ref="formRef"
              :model="form"
              :rules="rules"
              label-position="top"
              class="password-form"
              @submit.prevent="handleChangePassword"
            >
              <el-form-item label="当前密码" prop="oldPassword">
                <el-input
                  v-model="form.oldPassword"
                  type="password"
                  placeholder="请输入当前密码"
                  show-password
                  maxlength="20"
                  class="glass-input"
                  size="large"
                />
              </el-form-item>

              <el-form-item label="新密码" prop="newPassword">
                <el-input
                  v-model="form.newPassword"
                  type="password"
                  placeholder="请输入新密码（8-20位）"
                  show-password
                  maxlength="20"
                  class="glass-input"
                  size="large"
                />
                <div class="form-tip">密码长度为8-20位，建议包含字母、数字和特殊字符</div>
              </el-form-item>

              <el-form-item label="确认新密码" prop="confirmPassword">
                <el-input
                  v-model="form.confirmPassword"
                  type="password"
                  placeholder="请再次输入新密码"
                  show-password
                  maxlength="20"
                  class="glass-input"
                  size="large"
                  @keyup.enter="handleChangePassword"
                />
              </el-form-item>

              <div class="form-actions">
                <el-button 
                  type="primary" 
                  :loading="loading" 
                  @click="handleChangePassword"
                  size="large"
                  class="submit-btn"
                >
                  确认修改
                </el-button>
                <el-button @click="resetForm" size="large" class="reset-btn">重置</el-button>
              </div>
            </el-form>
          </div>
        </div>
      </div>
    </div>
  </SimpleLayout>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import SimpleLayout from '@/components/SimpleLayout.vue'
import { useUserStore } from '@/stores/user'
import { userApi } from '@/api'
import type { ChangePasswordRequest, UserType } from '@/types'

const router = useRouter()
const userStore = useUserStore()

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

const formRef = ref<FormInstance>()
const loading = ref(false)

const form = reactive<ChangePasswordRequest>({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const validatePasswordConfirm = (_rule: any, value: string, callback: any) => {
  if (value !== form.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else if (value === form.oldPassword) {
    callback(new Error('新密码不能与当前密码相同'))
  } else {
    callback()
  }
}

const rules: FormRules = {
  oldPassword: [
    { required: true, message: '请输入当前密码', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 8, max: 20, message: '密码长度为8-20位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { validator: validatePasswordConfirm, trigger: 'blur' }
  ]
}

const handleChangePassword = async () => {
  if (!formRef.value) return

  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        const res = await userApi.changePassword(form)
        if (res.code === 200) {
          ElMessage.success('密码修改成功，请重新登录')
          userStore.logout()
          router.push('/login')
        }
      } catch (error) {
        console.error(error)
      } finally {
        loading.value = false
      }
    }
  })
}

const resetForm = () => {
  if (!formRef.value) return
  formRef.value.resetFields()
}
</script>

<style scoped>
.page-container {
  position: relative;
  width: 100%;
  height: auto;
  padding: 0;
  background: transparent;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: visible;
  z-index: auto;
}

.glass-container {
  background: rgba(30, 30, 50, 0.3);
  border-radius: 24px;
  border: 1px solid rgba(167, 139, 250, 0.2);
  padding: 2rem;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.2);
  max-width: 800px;
  margin: 0 auto;
  max-height: 90vh;
  overflow: hidden;
}

.page-header {
  margin-bottom: 2rem;
  text-align: center;
}

.page-title {
  font-size: 2rem;
  font-weight: 700;
  color: #FFFFFF;
  margin: 0;
  background: linear-gradient(135deg, #A78BFA 0%, #8B5CF6 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.page-subtitle {
  color: rgba(255, 255, 255, 0.7);
  margin-top: 0.5rem;
}

.content-wrapper {
  display: flex;
  justify-content: center;
}

.form-card {
  width: 100%;
  max-width: 500px;
  background: rgba(255, 255, 255, 0.08);
  border-radius: 16px;
  padding: 2rem;
  border: 1px solid rgba(255, 255, 255, 0.1);
}

.form-tip {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.5);
  margin-top: 4px;
  line-height: 1.4;
}

.form-actions {
  display: flex;
  gap: 1rem;
  margin-top: 2rem;
}

.submit-btn {
  flex: 2;
  background: linear-gradient(135deg, #A78BFA 0%, #8B5CF6 100%);
  border: none;
  color: white;
}

.submit-btn:hover {
  opacity: 0.9;
  transform: translateY(-1px);
}

.reset-btn {
  flex: 1;
  background: rgba(255, 255, 255, 0.1) !important;
  border: 1px solid rgba(255, 255, 255, 0.2) !important;
  color: rgba(255, 255, 255, 0.8) !important;
}

.reset-btn:hover {
  background: rgba(255, 255, 255, 0.15) !important;
  border-color: rgba(255, 255, 255, 0.3) !important;
}

/* Glass Inputs */
:deep(.glass-input .el-input__wrapper) {
  background: rgba(255, 255, 255, 0.08);
  backdrop-filter: blur(4px);
  border: 1px solid rgba(255, 255, 255, 0.1);
  box-shadow: none;
  border-radius: 8px;
}

:deep(.glass-input .el-input__wrapper.is-focus) {
  background: rgba(255, 255, 255, 0.15);
  border-color: #A78BFA;
  box-shadow: 0 0 0 2px rgba(167, 139, 250, 0.3);
}

:deep(.glass-input .el-input__input) {
  color: #FFFFFF;
}

:deep(.glass-input .el-input__input::placeholder) {
  color: rgba(255, 255, 255, 0.5);
}
</style>
