<template>
  <div class="file-upload">
    <el-upload
        :action="uploadUrl"
        :headers="headers"
        :on-success="handleSuccess"
        :on-error="handleError"
        :before-upload="beforeUpload"
        :show-file-list="false"
        :accept="accept"
        :disabled="uploading"
    >
      <el-button type="primary" :loading="uploading">
        {{ uploading ? '上传中...' : buttonText }}
      </el-button>
      <template #tip>
        <div class="el-upload__tip">
          {{ tip }}
        </div>
      </template>
    </el-upload>
    
    <div v-if="fileUrl" class="uploaded-preview">
      <img 
        v-if="isImage" 
        :src="fileUrl" 
        class="preview-image" 
        alt="预览图片"
      />
      <div v-else-if="isVideo" class="preview-video-container">
        <video 
          :src="fileUrl" 
          controls 
          class="preview-video"
          @loadedmetadata="onVideoLoad"
        ></video>
        <div class="video-info" v-if="videoInfo.duration">
          时长: {{ formatDuration(videoInfo.duration) }}
        </div>
      </div>
      <div v-else class="file-info">
        <el-icon><Document /></el-icon>
        <span>{{ fileName }}</span>
      </div>
      
      <div class="preview-actions">
        <el-button 
          type="danger" 
          @click="deleteFile" 
          size="small"
          :loading="deleting"
        >
          删除
        </el-button>
        <el-button 
          type="primary" 
          @click="copyUrl" 
          size="small"
        >
          复制链接
        </el-button>
      </div>
    </div>
    
    <!-- 上传进度条 -->
    <el-progress 
      v-if="uploading && uploadProgress > 0" 
      :percentage="uploadProgress" 
      :stroke-width="6"
      class="upload-progress"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { Document } from '@element-plus/icons-vue'
import { fileApi } from '@/api'
import type { UploadProps } from 'element-plus'

const props = defineProps({
  module: {
    type: String,
    required: true,
    validator: (value: string) => ['avatar', 'article-cover', 'video'].includes(value)
  },
  moduleId: {
    type: Number,
    default: null
  },
  initialValue: {
    type: String,
    default: ''
  },
  buttonText: {
    type: String,
    default: '点击上传'
  }
})

const emit = defineEmits(['success', 'delete', 'update:modelValue'])

// 状态管理
const fileUrl = ref(props.initialValue)
const uploading = ref(false)
const deleting = ref(false)
const uploadProgress = ref(0)
const fileName = ref('')
const videoInfo = reactive({
  duration: 0,
  width: 0,
  height: 0
})

// 计算属性
const uploadUrl = computed(() => {
  switch (props.module) {
    case 'avatar': return '/api/file/upload/avatar'
    case 'article-cover': return '/api/file/upload/article-cover'
    case 'video': return '/api/file/upload/video'
    default: return ''
  }
})

const accept = computed(() => {
  switch (props.module) {
    case 'avatar':
    case 'article-cover':
      return 'image/jpeg,image/png,image/gif,image/webp'
    case 'video':
      return 'video/mp4,video/avi,video/quicktime,video/x-ms-wmv,video/x-flv'
    default:
      return '*'
  }
})

const tip = computed(() => {
  switch (props.module) {
    case 'avatar':
      return '只能上传jpg/png/gif/webp文件，且不超过5MB'
    case 'article-cover':
      return '只能上传jpg/png文件，且不超过5MB'
    case 'video':
      return '只能上传mp4/avi/mov/wmv/flv文件，且不超过100MB'
    default:
      return ''
  }
})

const isImage = computed(() => props.module === 'avatar' || props.module === 'article-cover')
const isVideo = computed(() => props.module === 'video')

const headers = computed(() => {
  const token = localStorage.getItem('token') || sessionStorage.getItem('token')
  return token ? { Authorization: `Bearer ${token}` } : {}
})

// 上传前校验
const beforeUpload: UploadProps['beforeUpload'] = (file) => {
  fileName.value = file.name
  
  // 文件大小校验
  const maxSize = props.module === 'video' ? 100 : 5 // MB
  const isLtMaxSize = file.size / 1024 / 1024 < maxSize
  if (!isLtMaxSize) {
    ElMessage.error(`文件大小不能超过${maxSize}MB!`)
    return false
  }

  // 文件类型校验
  const allowedTypes = accept.value.split(',')
  const isAllowedType = allowedTypes.some(type => 
    file.type === type.replace('image/', 'image/').replace('video/', 'video/')
  )
  
  if (!isAllowedType) {
    ElMessage.error('文件类型不支持!')
    return false
  }

  uploading.value = true
  uploadProgress.value = 0
  return true
}

// 上传成功处理
const handleSuccess = (response: any) => {
  uploading.value = false
  uploadProgress.value = 0
  
  if (response.code === 200) {
    fileUrl.value = response.data
    emit('success', response.data)
    emit('update:modelValue', response.data)
    ElMessage.success('上传成功')
  } else {
    ElMessage.error(response.message || '上传失败')
  }
}

// 上传失败处理
const handleError = (error: any) => {
  uploading.value = false
  uploadProgress.value = 0
  ElMessage.error('上传失败: ' + (error.message || '未知错误'))
}

// 删除文件
const deleteFile = async () => {
  if (!fileUrl.value) return
  
  try {
    deleting.value = true
    // 这里需要从URL中提取fileId，假设URL格式为包含ID的格式
    // 如果后端返回的是完整URL，需要额外的API来删除
    await fileApi.deleteFile(0) // 需要实际的fileId
    fileUrl.value = ''
    fileName.value = ''
    emit('delete')
    emit('update:modelValue', '')
    ElMessage.success('删除成功')
  } catch (error) {
    ElMessage.error('删除失败')
  } finally {
    deleting.value = false
  }
}

// 复制URL
const copyUrl = async () => {
  try {
    await navigator.clipboard.writeText(fileUrl.value)
    ElMessage.success('链接已复制到剪贴板')
  } catch (error) {
    ElMessage.error('复制失败')
  }
}

// 视频加载完成
const onVideoLoad = (e: Event) => {
  const video = e.target as HTMLVideoElement
  videoInfo.duration = video.duration
  videoInfo.width = video.videoWidth
  videoInfo.height = video.videoHeight
}

// 格式化时长
const formatDuration = (seconds: number) => {
  const h = Math.floor(seconds / 3600)
  const m = Math.floor((seconds % 3600) / 60)
  const s = Math.floor(seconds % 60)
  
  if (h > 0) {
    return `${h}:${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}`
  }
  return `${m}:${s.toString().padStart(2, '0')}`
}

// 暴露方法给父组件
defineExpose({
  fileUrl,
  clear: () => { 
    fileUrl.value = '' 
    fileName.value = ''
  }
})
</script>

<style scoped>
.file-upload {
  width: 100%;
}

.uploaded-preview {
  margin-top: 15px;
  padding: 10px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  background-color: #fafafa;
}

.preview-image {
  max-width: 100%;
  max-height: 300px;
  border-radius: 4px;
  display: block;
  margin: 0 auto;
}

.preview-video-container {
  position: relative;
}

.preview-video {
  max-width: 100%;
  max-height: 300px;
  border-radius: 4px;
  display: block;
  margin: 0 auto;
}

.video-info {
  text-align: center;
  margin-top: 8px;
  font-size: 12px;
  color: #606266;
}

.file-info {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px;
  background: white;
  border-radius: 4px;
  margin-bottom: 10px;
}

.file-info .el-icon {
  font-size: 20px;
  color: #409eff;
}

.preview-actions {
  display: flex;
  gap: 10px;
  justify-content: center;
  margin-top: 10px;
}

.upload-progress {
  margin-top: 10px;
}

.el-upload__tip {
  font-size: 12px;
  color: #606266;
  margin-top: 7px;
}
</style>