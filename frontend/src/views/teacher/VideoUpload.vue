<template>
  <div class="video-upload">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>发布视频</span>
        </div>
      </template>
      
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
            @success="handleVideoSuccess"
            @delete="handleVideoRemove"
          />
          <div v-if="form.videoUrl" class="upload-success-tip">
            <el-icon color="#67C23A"><CircleCheckFilled /></el-icon> 视频已上传
          </div>
        </el-form-item>

        <!-- Cover Image Upload -->
        <el-form-item label="封面图片" prop="coverUrl">
           <FileUpload
            module="article-cover"
            @success="handleCoverSuccess"
            @delete="handleCoverRemove"
          />
          <div v-if="form.coverUrl" class="preview-cover">
             <img :src="form.coverUrl" alt="Cover Preview" />
          </div>
        </el-form-item>

        <el-form-item label="视频标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入引人注目的标题" />
        </el-form-item>

        <el-form-item label="学科分类" prop="subjectId">
          <el-select v-model="form.subjectId" placeholder="请选择学科" style="width: 100%">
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
            style="width: 100%"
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
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { CircleCheckFilled } from '@element-plus/icons-vue'
import FileUpload from '@/components/FileUpload.vue'
import { videoApi, subjectApi } from '@/api'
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
    { required: true, message: '请上传视频文件', trigger: 'blur' }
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
  formRef.value?.clearValidate('videoUrl')
}

const handleVideoRemove = () => {
  form.videoUrl = ''
}

const handleCoverSuccess = (url: string) => {
  form.coverUrl = url
  formRef.value?.clearValidate('coverUrl')
}

const handleCoverRemove = () => {
  form.coverUrl = ''
}

const submitForm = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitting.value = true
      try {
        const res = await videoApi.createVideo(form)
        if (res.code === 200) {
          ElMessage.success('发布成功，正在转码中...')
          router.push('/teacher/videos')
        } else {
          ElMessage.error(res.message || '发布失败')
        }
      } catch (error: any) {
        ElMessage.error(error.message || '发布失败')
      } finally {
        submitting.value = false
      }
    }
  })
}

onMounted(() => {
  fetchSubjects()
})
</script>

<style scoped>
.video-upload {
  padding: 0;
}

.card-header {
  font-weight: 600;
}

.upload-form {
  max-width: 800px;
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
</style>