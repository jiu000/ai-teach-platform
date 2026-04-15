<template>
  <div class="file-upload-demo">
    <el-card class="demo-card">
      <template #header>
        <div class="card-header">
          <span>文件上传组件演示</span>
        </div>
      </template>
      
      <el-tabs v-model="activeTab" class="demo-tabs">
        <!-- 用户头像上传 -->
        <el-tab-pane label="用户头像" name="avatar">
          <div class="demo-section">
            <h3>头像上传</h3>
            <p class="demo-description">支持JPG/PNG/GIF/WEBP格式，最大5MB</p>
            
            <div class="upload-demo">
              <FileUpload 
                v-model="avatarUrl"
                module="avatar"
                button-text="上传头像"
                @success="onAvatarUploadSuccess"
                @delete="onAvatarDelete"
              />
              
              <div class="result-display" v-if="avatarUrl">
                <h4>上传结果：</h4>
                <el-input v-model="avatarUrl" readonly>
                  <template #append>
                    <el-button @click="copyToClipboard(avatarUrl)">复制</el-button>
                  </template>
                </el-input>
              </div>
            </div>
          </div>
        </el-tab-pane>
        
        <!-- 文章封面上传 -->
        <el-tab-pane label="文章封面" name="article">
          <div class="demo-section">
            <h3>文章封面上传</h3>
            <p class="demo-description">支持JPG/PNG格式，最大5MB</p>
            
            <div class="upload-demo">
              <FileUpload 
                v-model="coverUrl"
                module="article-cover"
                :module-id="1"
                button-text="上传封面"
                @success="onCoverUploadSuccess"
              />
              
              <div class="result-display" v-if="coverUrl">
                <h4>上传结果：</h4>
                <el-input v-model="coverUrl" readonly>
                  <template #append>
                    <el-button @click="copyToClipboard(coverUrl)">复制</el-button>
                  </template>
                </el-input>
              </div>
            </div>
          </div>
        </el-tab-pane>
        
        <!-- 视频上传 -->
        <el-tab-pane label="视频文件" name="video">
          <div class="demo-section">
            <h3>视频上传</h3>
            <p class="demo-description">支持MP4/AVI/MOV/WMV/FLV格式，最大100MB</p>
            
            <div class="upload-demo">
              <FileUpload 
                v-model="videoUrl"
                module="video"
                :module-id="1"
                button-text="上传视频"
                @success="onVideoUploadSuccess"
              />
              
              <div class="result-display" v-if="videoUrl">
                <h4>上传结果：</h4>
                <el-input v-model="videoUrl" readonly>
                  <template #append>
                    <el-button @click="copyToClipboard(videoUrl)">复制</el-button>
                  </template>
                </el-input>
              </div>
            </div>
          </div>
        </el-tab-pane>
        
        <!-- 头像裁剪 -->
        <el-tab-pane label="头像裁剪" name="cropper">
          <div class="demo-section">
            <h3>头像裁剪</h3>
            <p class="demo-description">上传图片后可进行正方形裁剪</p>
            
            <div class="upload-demo">
              <el-button @click="triggerImageSelect" type="primary">
                选择图片进行裁剪
              </el-button>
              
              <input 
                ref="fileInput"
                type="file" 
                accept="image/*" 
                @change="onImageSelect"
                style="display: none"
              />
              
              <ImageCropper 
                v-model="showCropper"
                :image-url="cropperImageUrl"
                @crop="onImageCropped"
              />
              
              <div class="result-display" v-if="croppedAvatarUrl">
                <h4>裁剪结果：</h4>
                <img :src="croppedAvatarUrl" class="cropped-preview" alt="裁剪预览">
                <el-input v-model="croppedAvatarUrl" readonly>
                  <template #append>
                    <el-button @click="copyToClipboard(croppedAvatarUrl)">复制</el-button>
                  </template>
                </el-input>
              </div>
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>
    
    <!-- API调用示例 -->
    <el-card class="api-card">
      <template #header>
        <div class="card-header">
          <span>API调用示例</span>
        </div>
      </template>
      
      <div class="api-examples">
        <el-collapse v-model="activeApiPanels">
          <el-collapse-item title="上传头像API调用" name="1">
            <pre><code class="language-javascript">{{ avatarApiExample }}</code></pre>
          </el-collapse-item>
          
          <el-collapse-item title="上传文章封面API调用" name="2">
            <pre><code class="language-javascript">{{ coverApiExample }}</code></pre>
          </el-collapse-item>
          
          <el-collapse-item title="上传视频API调用" name="3">
            <pre><code class="language-javascript">{{ videoApiExample }}</code></pre>
          </el-collapse-item>
        </el-collapse>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import FileUpload from '@/components/FileUpload.vue'
import ImageCropper from '@/components/ImageCropper.vue'
import { fileApi } from '@/api'

// 状态管理
const activeTab = ref('avatar')
const activeApiPanels = ref([])

// 文件URL状态
const avatarUrl = ref('')
const coverUrl = ref('')
const videoUrl = ref('')
const croppedAvatarUrl = ref('')

// 裁剪相关状态
const showCropper = ref(false)
const cropperImageUrl = ref('')
const fileInput = ref<HTMLInputElement | null>(null)

// API调用示例
const avatarApiExample = `// 上传用户头像
import { fileApi } from '@/api'

const uploadAvatar = async (file) => {
  try {
    const response = await fileApi.uploadAvatar(file)
    if (response.code === 200) {
      console.log('头像上传成功:', response.data)
      // 更新用户头像URL
      userStore.avatar = response.data
    }
  } catch (error) {
    console.error('上传失败:', error)
  }
}`

const coverApiExample = `// 上传文章封面
import { fileApi } from '@/api'

const uploadArticleCover = async (file, articleId) => {
  try {
    const response = await fileApi.uploadArticleCover(file, articleId)
    if (response.code === 200) {
      console.log('封面上传成功:', response.data)
      // 更新文章封面URL
      article.coverUrl = response.data
    }
  } catch (error) {
    console.error('上传失败:', error)
  }
}`

const videoApiExample = `// 上传视频文件
import { fileApi } from '@/api'

const uploadVideo = async (file, videoId) => {
  try {
    const response = await fileApi.uploadVideo(file, videoId)
    if (response.code === 200) {
      console.log('视频上传成功:', response.data)
      // 更新视频URL
      video.videoUrl = response.data
    }
  } catch (error) {
    console.error('上传失败:', error)
  }
}`

// 事件处理函数
const onAvatarUploadSuccess = (url: string) => {
  ElMessage.success('头像上传成功！')
  console.log('头像URL:', url)
}

const onAvatarDelete = () => {
  avatarUrl.value = ''
  ElMessage.info('头像已删除')
}

const onCoverUploadSuccess = (url: string) => {
  ElMessage.success('文章封面上传成功！')
  console.log('封面URL:', url)
}

const onVideoUploadSuccess = (url: string) => {
  ElMessage.success('视频上传成功！')
  console.log('视频URL:', url)
}

// 裁剪相关函数
const triggerImageSelect = () => {
  fileInput.value?.click()
}

const onImageSelect = (event: Event) => {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  
  if (file) {
    const reader = new FileReader()
    reader.onload = (e) => {
      cropperImageUrl.value = e.target?.result as string
      showCropper.value = true
    }
    reader.readAsDataURL(file)
  }
}

const onImageCropped = async (croppedFile: File) => {
  try {
    const response = await fileApi.uploadAvatar(croppedFile)
    if (response.code === 200) {
      croppedAvatarUrl.value = response.data
      ElMessage.success('裁剪头像上传成功！')
    }
  } catch (error) {
    ElMessage.error('上传失败')
  }
}

// 工具函数
const copyToClipboard = async (text: string) => {
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success('已复制到剪贴板')
  } catch (error) {
    ElMessage.error('复制失败')
  }
}
</script>

<style scoped>
.file-upload-demo {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
}

.demo-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.demo-section {
  padding: 20px 0;
}

.demo-description {
  color: #606266;
  margin-bottom: 20px;
  font-size: 14px;
}

.upload-demo {
  max-width: 500px;
}

.result-display {
  margin-top: 20px;
}

.result-display h4 {
  margin-bottom: 10px;
  color: #303133;
}

.cropped-preview {
  max-width: 200px;
  max-height: 200px;
  border-radius: 50%;
  display: block;
  margin: 10px 0;
  border: 1px solid #ebeef5;
}

.api-card {
  margin-top: 20px;
}

.api-examples pre {
  background: #f5f7fa;
  padding: 15px;
  border-radius: 4px;
  overflow-x: auto;
  margin: 0;
}

.api-examples code {
  font-family: 'Consolas', 'Monaco', monospace;
  font-size: 13px;
  line-height: 1.5;
}

.demo-tabs :deep(.el-tabs__content) {
  padding: 20px 0;
}

:deep(.el-collapse-item__header) {
  font-weight: 500;
}
</style>