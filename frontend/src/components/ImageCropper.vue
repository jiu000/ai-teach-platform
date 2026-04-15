<template>
  <div class="image-cropper">
    <el-dialog
      v-model="dialogVisible"
      title="裁剪头像"
      width="600px"
      @close="handleClose"
    >
      <div class="cropper-container">
        <img 
          ref="cropperImg" 
          :src="imageUrl" 
          alt="待裁剪图片"
          style="max-width: 100%; max-height: 400px;"
        />
      </div>
      
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="handleClose">取消</el-button>
          <el-button type="primary" @click="confirmCrop" :loading="cropping">
            确认裁剪
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import Cropper from 'cropperjs'
import 'cropperjs/dist/cropper.css'

const props = defineProps({
  modelValue: Boolean,
  imageUrl: {
    type: String,
    required: true
  }
})

const emit = defineEmits(['update:modelValue', 'crop'])

const dialogVisible = ref(false)
const cropperImg = ref<HTMLImageElement | null>(null)
const cropper = ref<Cropper | null>(null)
const cropping = ref(false)

// 监听modelValue变化
watch(() => props.modelValue, (val) => {
  dialogVisible.value = val
  if (val && cropperImg.value) {
    nextTick(() => {
      initCropper()
    })
  }
})

// 监听对话框关闭
watch(dialogVisible, (val) => {
  emit('update:modelValue', val)
  if (!val) {
    destroyCropper()
  }
})

// 初始化裁剪器
const initCropper = () => {
  if (cropperImg.value) {
    cropper.value = new Cropper(cropperImg.value, {
      aspectRatio: 1, // 正方形
      viewMode: 1,
      dragMode: 'move',
      autoCropArea: 0.8,
      restore: false,
      guides: true,
      center: true,
      highlight: true,
      cropBoxMovable: true,
      cropBoxResizable: true,
      toggleDragModeOnDblclick: false,
      ready() {
        // 裁剪器准备就绪
      }
    })
  }
}

// 销毁裁剪器
const destroyCropper = () => {
  if (cropper.value) {
    cropper.value.destroy()
    cropper.value = null
  }
}

// 确认裁剪
const confirmCrop = async () => {
  if (!cropper.value) return
  
  try {
    cropping.value = true
    
    // 获取裁剪后的canvas
    const canvas = cropper.value.getCroppedCanvas({
      width: 300,
      height: 300
    })
    
    // 转换为blob
    canvas.toBlob(async (blob) => {
      if (blob) {
        // 创建File对象
        const croppedFile = new File([blob], 'avatar.jpg', { 
          type: 'image/jpeg' 
        })
        
        // 发送裁剪结果
        emit('crop', croppedFile)
        handleClose()
        ElMessage.success('裁剪完成')
      }
      cropping.value = false
    }, 'image/jpeg', 0.9)
    
  } catch (error) {
    ElMessage.error('裁剪失败')
    cropping.value = false
  }
}

// 关闭对话框
const handleClose = () => {
  dialogVisible.value = false
}

// 暴露方法
defineExpose({
  showDialog: () => {
    dialogVisible.value = true
  }
})
</script>

<style scoped>
.cropper-container {
  text-align: center;
  margin-bottom: 20px;
}

.dialog-footer {
  text-align: right;
}

:deep(.cropper-view-box),
:deep(.cropper-face) {
  border-radius: 50%;
}
</style>