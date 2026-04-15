<template>
  <SimpleLayout>
    <div class="profile-container">
      <!-- Background Elements -->
      <div class="mesh-blob blob-1"></div>
      <div class="mesh-blob blob-2"></div>

      <div class="glass-card profile-card">
        <div class="card-header">
          <h2 class="title">个人资料</h2>
          <el-tag :type="getUserTypeTag(userStore.userInfo?.userType)" effect="dark" round>
            {{ getUserTypeText(userStore.userInfo?.userType) }}
          </el-tag>
        </div>

        <div class="profile-content">
          <div class="avatar-section">
            <el-upload
              class="avatar-uploader"
              :show-file-list="false"
              :http-request="handleUploadAvatar"
              accept="image/*"
            >
              <div class="avatar-wrapper">
                <el-avatar :size="120" :src="userStore.userInfo?.avatarUrl || ''" class="user-avatar">
                  {{ userStore.userInfo?.username?.charAt(0).toUpperCase() || 'U' }}
                </el-avatar>
                <div class="avatar-overlay">
                  <el-icon><Camera /></el-icon>
                </div>
              </div>
            </el-upload>
            <p class="username">@{{ userStore.userInfo?.username }}</p>
            <el-upload
              class="avatar-uploader-btn"
              :show-file-list="false"
              :http-request="handleUploadAvatar"
              accept="image/*"
            >
               <el-button class="change-avatar-btn" text bg size="small">更换头像</el-button>
            </el-upload>
          </div>

          <div class="divider"></div>

          <el-form
            ref="formRef"
            :model="form"
            :rules="rules"
            label-position="top"
            class="profile-form"
            size="large"
          >
            <div class="form-row">
              <el-form-item label="用户名" class="form-item-half">
                <el-input v-model="userStore.userInfo!.username" disabled :prefix-icon="User" />
              </el-form-item>

              <el-form-item label="电子邮箱" class="form-item-half">
                <el-input v-model="userStore.userInfo!.email" disabled :prefix-icon="Message" />
              </el-form-item>
            </div>

            <div class="form-row">
              <el-form-item label="真实姓名" prop="realName" class="form-item-half">
                <el-input v-model="form.realName" placeholder="请输入真实姓名" :prefix-icon="UserFilled" />
              </el-form-item>

              <el-form-item label="手机号码" prop="phone" class="form-item-half">
                <el-input v-model="form.phone" placeholder="请输入手机号" maxlength="11" :prefix-icon="Iphone" />
              </el-form-item>
            </div>

            <el-form-item label="注册时间">
              <div class="info-display">
                <el-icon><Calendar /></el-icon>
                <span>{{ formatDate(userStore.userInfo?.createdAt) }}</span>
              </div>
            </el-form-item>

            <div class="form-actions">
              <el-button type="primary" :loading="loading" @click="handleSave" class="save-btn" round>
                保存修改
              </el-button>
              <el-button @click="resetForm" class="reset-btn" round>重置</el-button>
            </div>
          </el-form>
        </div>
      </div>
    </div>
  </SimpleLayout>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { dayjs } from 'element-plus'
import { User, Message, UserFilled, Iphone, Calendar, Camera } from '@element-plus/icons-vue'
import SimpleLayout from '@/components/SimpleLayout.vue'
import { useUserStore } from '@/stores/user'
import { userApi, fileApi } from '@/api'
import type { UserType } from '@/types'

const userStore = useUserStore()
const formRef = ref<FormInstance>()
const loading = ref(false)

const form = reactive({
  phone: '',
  realName: ''
})

const rules: FormRules = {
  phone: [
    { required: true, message: '请输入手机号码', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入有效的手机号码', trigger: 'blur' }
  ],
  realName: [
    { required: true, message: '请输入真实姓名', trigger: 'blur' },
    { min: 2, max: 20, message: '长度在 2 到 20 个字符', trigger: 'blur' }
  ]
}

const formatDate = (date: string | undefined) => {
  return date ? dayjs(date).format('YYYY-MM-DD HH:mm') : '未知'
}

const getUserTypeText = (type: UserType | undefined) => {
  const map: Record<string, string> = {
    STUDENT: '学生',
    TEACHER: '教师',
    ADMIN: '管理员',
    SUPER_ADMIN: '超级管理员'
  }
  return type ? map[type] : '未知'
}

const getUserTypeTag = (type: UserType | undefined) => {
  const map: Record<string, string> = {
    STUDENT: '',
    TEACHER: 'warning',
    ADMIN: 'danger',
    SUPER_ADMIN: 'danger'
  }
  return type ? map[type] : ''
}

const initForm = () => {
  form.phone = userStore.userInfo?.phone || ''
  form.realName = userStore.userInfo?.realName || ''
}

const resetForm = () => {
  initForm()
}

const handleUploadAvatar = async (options: any) => {
  const { file } = options
  try {
    const res = await fileApi.uploadAvatar(file)
    if (res.code === 200 && res.data) {
      // Update store immediately to reflect change
      if (userStore.userInfo) {
        userStore.userInfo.avatarUrl = res.data
      }
      ElMessage.success('头像上传成功')
    } else {
      ElMessage.error(res.message || '头像上传失败')
    }
  } catch (error) {
    console.error('头像上传失败', error)
    ElMessage.error('头像上传失败')
  }
}

const handleSave = async () => {
  if (!formRef.value || !userStore.userInfo) return

  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        await userApi.updateUser({
          id: userStore.userInfo.id,
          phone: form.phone || undefined,
          realName: form.realName || undefined
        })

        // 更新本地用户信息
        userStore.updateUserInfo({
          phone: form.phone,
          realName: form.realName
        })

        ElMessage.success('个人资料已更新')
      } catch (error) {
        // 错误已在拦截器中处理
      } finally {
        loading.value = false
      }
    }
  })
}

onMounted(() => {
  if (!userStore.userInfo) {
    userStore.fetchUserInfo()
  }
  initForm()
})
</script>

<style scoped>
.profile-container {
  max-width: 1000px;
  margin: -20px auto 40px;
  padding: 0 20px;
  position: relative;
}

.mesh-blob {
  position: absolute;
  filter: blur(80px);
  opacity: 0.4;
  z-index: -1;
  border-radius: 50%;
}

.blob-1 {
  top: -50px;
  right: -50px;
  width: 300px;
  height: 300px;
  background: radial-gradient(circle, #818CF8, #C7D2FE);
}

.blob-2 {
  bottom: -50px;
  left: -50px;
  width: 250px;
  height: 250px;
  background: radial-gradient(circle, #F472B6, #FECDD3);
}

.profile-card {
  background: rgba(30, 30, 50, 0.3);
  border: 1px solid rgba(167, 139, 250, 0.2);
  border-radius: 24px;
  padding: 40px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.2);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 40px;
  padding-bottom: 20px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.title {
  font-size: 24px;
  font-weight: 700;
  color: #FFFFFF;
  margin: 0;
}

.profile-content {
  display: flex;
  gap: 60px;
}

/* Avatar Section */
.avatar-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  min-width: 200px;
}

.avatar-wrapper {
  position: relative;
  cursor: pointer;
  transition: transform 0.3s ease;
}

.avatar-wrapper:hover {
  transform: scale(1.05);
}

.avatar-wrapper:hover .avatar-overlay {
  opacity: 1;
}

.user-avatar {
  border: 4px solid rgba(255, 255, 255, 0.2);
  box-shadow: 0 8px 20px rgba(167, 139, 250, 0.3);
}

.avatar-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.4);
  display: flex;
  justify-content: center;
  align-items: center;
  opacity: 0;
  transition: opacity 0.3s ease;
  color: white;
  font-size: 24px;
}

.username {
  font-size: 18px;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.8);
  margin: 16px 0 12px;
}

/* Upload Styles */
.avatar-uploader .el-upload {
  border-radius: 50%;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  transition: opacity 0.3s;
}

.avatar-uploader .el-upload:hover .avatar-overlay {
  opacity: 1;
}

.avatar-uploader-btn {
  display: inline-block;
  margin-top: 8px;
}

.change-avatar-btn {
  color: #818CF8;
  font-weight: 600;
  padding: 4px 12px;
  border-radius: 12px;
  background: rgba(129, 140, 248, 0.1);
  border: 1px solid rgba(129, 140, 248, 0.2);
  transition: all 0.2s;
}

.divider {
  width: 1px;
  background: linear-gradient(to bottom, transparent, rgba(0,0,0,0.1), transparent);
}

/* Form Section */
.profile-form {
  flex: 1;
}

.form-row {
  display: flex;
  gap: 20px;
}

.form-item-half {
  flex: 1;
}

:deep(.el-form-item__label) {
  font-weight: 500;
  color: rgba(255, 255, 255, 0.8);
}

:deep(.el-input__wrapper) {
  background-color: rgba(255, 255, 255, 0.08);
  box-shadow: none !important;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 12px;
  padding: 8px 12px;
  transition: all 0.3s ease;
}

:deep(.el-input__wrapper:hover),
:deep(.el-input__wrapper.is-focus) {
  background-color: rgba(255, 255, 255, 0.15);
  border-color: #A78BFA;
  box-shadow: 0 0 0 4px rgba(167, 139, 250, 0.2) !important;
}

:deep(.el-input.is-disabled .el-input__wrapper) {
  background-color: rgba(255, 255, 255, 0.05);
  border-color: rgba(255, 255, 255, 0.1);
}

:deep(.el-input__input) {
  color: #FFFFFF;
}

:deep(.el-input__input::placeholder) {
  color: rgba(255, 255, 255, 0.5);
}

.info-display {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  background: rgba(255, 255, 255, 0.08);
  border-radius: 12px;
  color: rgba(255, 255, 255, 0.7);
  width: 100%;
}

.form-actions {
  margin-top: 30px;
  display: flex;
  gap: 16px;
}

.save-btn {
  background: linear-gradient(135deg, #A78BFA 0%, #8B5CF6 100%);
  border: none;
  padding: 12px 32px;
  height: auto;
  font-weight: 600;
  transition: transform 0.2s;
  color: white;
}

.save-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 16px rgba(167, 139, 250, 0.4);
}

.reset-btn {
  padding: 12px 32px;
  height: auto;
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.2);
  color: rgba(255, 255, 255, 0.8);
}

.reset-btn:hover {
  background: rgba(255, 255, 255, 0.15);
  border-color: rgba(255, 255, 255, 0.3);
}

@media (max-width: 768px) {
  .profile-content {
    flex-direction: column;
    align-items: center;
    gap: 40px;
  }
  
  .divider {
    width: 100%;
    height: 1px;
    background: linear-gradient(to right, transparent, rgba(0,0,0,0.1), transparent);
  }
  
  .form-row {
    flex-direction: column;
    gap: 0;
  }
  
  .avatar-section {
    width: 100%;
  }
}
</style>
