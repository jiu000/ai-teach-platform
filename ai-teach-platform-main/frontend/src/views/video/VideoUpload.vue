<template>
  <MainLayout>
    <div class="page-container">
      <div class="glass-container">
        <div class="page-header">
          <div class="header-content">
            <h1 class="page-title">发布视频</h1>
            <p class="page-subtitle">分享你的知识与见解</p>
          </div>
          <el-button @click="$router.back()">返回</el-button>
        </div>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-width="100px"
          class="upload-form"
        >
          <!-- Video File Upload -->
          <el-form-item label="视频文件" prop="videoUrl">
            <FileUpload
              module="video"
              :on-success="handleVideoSuccess"
              :on-remove="handleVideoRemove"
              accept="video/*"
              tip="支持 MP4, AVI, MOV 等格式，最大 500MB"
            />
            <div v-if="form.videoUrl" class="upload-success-tip">
              <el-icon color="#67C23A"><CircleCheckFilled /></el-icon> 视频已上传
            </div>
          </el-form-item>

          <!-- Cover Image Upload -->
          <el-form-item label="封面图片" prop="coverUrl">
             <FileUpload
              module="article-cover"
              :on-success="handleCoverSuccess"
              :on-remove="handleCoverRemove"
              accept="image/*"
              tip="建议尺寸 16:9，支持 JPG, PNG"
            />
            <div v-if="form.coverUrl" class="preview-cover">
               <img :src="form.coverUrl" alt="Cover Preview" />
            </div>
          </el-form-item>

          <el-form-item label="视频标题" prop="title">
            <el-input v-model="form.title" placeholder="请输入引人注目的标题" class="glass-input" />
          </el-form-item>

          <el-form-item label="学科分类" prop="subjectId">
            <el-select v-model="form.subjectId" placeholder="请选择学科" class="glass-select">
              <el-option
                v-for="subject in subjects"
                :key="subject.id"
                :label="subject.subjectName"
                :value="subject.id"
              />
            </el-select>
          </el-form-item>

          <el-form-item label="视频简介" prop="description">
            <el-input
              v-model="form.description"
              type="textarea"
              :rows="4"
              placeholder="简要描述视频内容、知识点..."
              class="glass-input"
            />
          </el-form-item>
          
          <el-form-item label="标签" prop="tags">
             <el-select
              v-model="form.tags"
              multiple
              filterable
              allow-create
              default-first-option
              placeholder="添加标签 (回车确认)"
              class="glass-select"
            >
            </el-select>
          </el-form-item>

          <el-form-item>
            <el-button type="primary" :loading="submitting" @click="submitForm">
              立即发布
            </el-button>
            <el-button @click="$router.back()">取消</el-button>
          </el-form-item>
        </el-form>
      </div>
    </div>
  </MainLayout>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { CircleCheckFilled } from '@element-plus/icons-vue'
import MainLayout from '@/components/MainLayout.vue'
import FileUpload from '@/components/FileUpload.vue'
import { videoApi } from '@/api/video'
import { subjectApi } from '@/api/subject'
import type { Subject, VideoCreateRequest } from '@/types'
import type { FormInstance, FormRules } from 'element-plus'

const router = useRouter()
const formRef = ref<FormInstance>()
const submitting = ref(false)
const subjects = ref<Subject[]>([])

const form = reactive<VideoCreateRequest>({
  title: '',
  description: '',
  videoUrl: '',
  coverUrl: '',
  subjectId: undefined as any,
  tags: [],
  duration: 0
})

const rules = reactive<FormRules>({
  title: [
    { required: true, message: '请输入视频标题', trigger: 'blur' },
    { min: 2, max: 100, message: '长度在 2 到 100 个字符', trigger: 'blur' }
  ],
  subjectId: [
    { required: true, message: '请选择学科分类', trigger: 'change' }
  ],
  videoUrl: [
    { required: true, message: '请上传视频文件', trigger: 'change' }
  ],
  description: [
    { max: 500, message: '描述不能超过 500 个字符', trigger: 'blur' }
  ]
})

const fetchSubjects = async () => {
  try {
    const res = await subjectApi.getActiveSubjects()
    if (res.code === 200) {
      subjects.value = res.data
    }
  } catch (error) {
    console.error('Failed to fetch subjects', error)
  }
}

const handleVideoSuccess = (url: string) => {
  form.videoUrl = url
  // Try to get duration if possible (e.g. from response or by loading video metadata)
  // For simplicity, we skip precise duration here or handle it in FileUpload component
}

const handleVideoRemove = () => {
  form.videoUrl = ''
}

const handleCoverSuccess = (url: string) => {
  form.coverUrl = url
}

const handleCoverRemove = () => {
  form.coverUrl = ''
}

const submitForm = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid, fields) => {
    if (valid) {
      submitting.value = true
      try {
        const res = await videoApi.createVideo(form)
        if (res.code === 200) {
          ElMessage.success('发布成功，正在转码中...')
          router.push('/videos')
        } else {
          ElMessage.error(res.message || '发布失败')
        }
      } catch (error: any) {
        ElMessage.error(error.message || '发布失败')
      } finally {
        submitting.value = false
      }
    } else {
      console.log('error submit!', fields)
    }
  })
}

onMounted(() => {
  fetchSubjects()
})
</script>

<style scoped>
.page-container {
  min-height: 100vh;
  padding: 2rem;
  max-width: 900px;
  margin: 0 auto;
}

.glass-container {
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(20px);
  border-radius: 24px;
  border: 1px solid rgba(255, 255, 255, 0.5);
  padding: 3rem;
  box-shadow: 0 8px 32px rgba(31, 38, 135, 0.1);
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 2rem;
}

.page-title {
  font-size: 2rem;
  font-weight: 700;
  color: #1a1a1a;
  margin: 0;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.page-subtitle {
  color: #64748b;
  margin-top: 0.5rem;
}

.upload-form {
  max-width: 700px;
}

.upload-success-tip {
  margin-top: 0.5rem;
  color: #67C23A;
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-size: 0.9rem;
}

.preview-cover {
  margin-top: 1rem;
  width: 200px;
  aspect-ratio: 16/9;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid #ddd;
}

.preview-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

/* Glass Inputs */
:deep(.glass-input .el-input__wrapper),
:deep(.glass-input .el-textarea__inner),
:deep(.glass-select .el-input__wrapper) {
  background: rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(4px);
  border: 1px solid rgba(255, 255, 255, 0.3);
  box-shadow: none;
  border-radius: 8px;
}

:deep(.glass-input .el-input__wrapper.is-focus),
:deep(.glass-input .el-textarea__inner:focus),
:deep(.glass-select .el-input__wrapper.is-focus) {
  background: rgba(255, 255, 255, 0.8);
  border-color: #667eea;
  box-shadow: 0 0 0 1px #667eea;
}
</style>
