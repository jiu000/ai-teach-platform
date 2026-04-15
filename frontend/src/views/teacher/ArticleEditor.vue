<template>
  <div class="article-editor">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>{{ isEdit ? '编辑文章' : '发布文章' }}</span>
        </div>
      </template>
      
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="80px"
        class="editor-form"
      >
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入文章标题" maxlength="100" show-word-limit />
        </el-form-item>
        
        <el-form-item label="学科" prop="subjectId">
          <el-select v-model="form.subjectId" placeholder="请选择学科" style="width: 100%">
            <el-option
              v-for="item in subjects"
              :key="item.id"
              :label="item.subjectName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        
        <el-form-item label="封面" prop="coverUrl">
          <FileUpload
            module="article-cover"
            :initial-value="form.coverUrl"
            @success="handleCoverSuccess"
            @delete="handleCoverRemove"
            accept="image/*"
            tip="建议尺寸 16:9，支持 JPG, PNG"
          />
        </el-form-item>
        
        <el-form-item label="摘要" prop="summary">
          <el-input
            v-model="form.summary"
            type="textarea"
            :rows="3"
            placeholder="请输入文章摘要"
            maxlength="200"
            show-word-limit
          />
        </el-form-item>
        
        <el-form-item label="内容" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="15"
            placeholder="请输入文章内容（支持 Markdown 格式）"
          />
        </el-form-item>
        
        <el-form-item label="标签" prop="tags">
          <el-select
            v-model="form.tags"
            multiple
            filterable
            allow-create
            default-first-option
            placeholder="请输入标签"
            style="width: 100%"
          >
            <el-option
              v-for="item in tagOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        
        <el-form-item>
          <el-button type="primary" @click="handleSubmit(false)" :loading="submitting">
            发布
          </el-button>
          <el-button type="info" @click="handleSubmit(true)" :loading="submitting">
            存为草稿
          </el-button>
          <el-button @click="$router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance } from 'element-plus'
import { articleApi, subjectApi } from '@/api'
import type { Subject } from '@/types'
import { ArticleStatus } from '@/types'
import FileUpload from '@/components/FileUpload.vue'

const route = useRoute()
const router = useRouter()
const formRef = ref<FormInstance>()

const isEdit = computed(() => !!route.params.id)
const submitting = ref(false)
const subjects = ref<Subject[]>([])
const tagOptions = ref<{ label: string; value: string }[]>([])

const form = reactive({
  title: '',
  subjectId: undefined as number | undefined,
  content: '',
  summary: '',
  coverUrl: '',
  tags: [] as string[]
})

const rules = {
  title: [
    { required: true, message: '请输入文章标题', trigger: 'blur' },
    { min: 2, max: 100, message: '长度在 2 到 100 个字符', trigger: 'blur' }
  ],
  subjectId: [
    { required: true, message: '请选择学科', trigger: 'change' }
  ],
  content: [
    { required: true, message: '请输入文章内容', trigger: 'blur' }
  ]
}

// 获取学科列表
const fetchSubjects = async () => {
  try {
    const res = await subjectApi.getActiveSubjects()
    if (res.code === 200) {
      subjects.value = res.data
    }
  } catch (error) {
    console.error('获取学科失败', error)
  }
}

// 获取文章详情
const fetchArticle = async (id: number) => {
  try {
    const res = await articleApi.getArticleDetail(id)
    if (res.code === 200) {
      const data = res.data
      form.title = data.title
      form.subjectId = data.subjectId
      form.content = data.content || ''
      form.summary = data.summary
      form.coverUrl = data.coverUrl || ''
      form.tags = data.tags || []
    }
  } catch (error) {
    ElMessage.error('获取文章详情失败')
  }
}

// 处理封面上传
const handleCoverSuccess = (url: string) => {
  form.coverUrl = url
}

const handleCoverRemove = () => {
  form.coverUrl = ''
}

// 提交表单
const handleSubmit = async (isDraft: boolean) => {
  if (!formRef.value) return

  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitting.value = true
      try {
        const data = {
          ...form,
          subjectId: form.subjectId!,
          status: isDraft ? ArticleStatus.DRAFT : ArticleStatus.PUBLISHED
        }

        if (isEdit.value) {
          await articleApi.updateArticle(Number(route.params.id), data)
          ElMessage.success(isDraft ? '已存为草稿' : '文章上传成功，等待审核中')
        } else {
          await articleApi.createArticle(data)
          ElMessage.success(isDraft ? '已存为草稿' : '文章上传成功，等待审核中')
        }

        router.push('/teacher/articles')
      } catch (error: any) {
        // 处理 AI 审核不通过的错误信息
        const msg = error?.response?.data?.message
            || error?.message
            || (isEdit.value ? '更新失败' : '发布失败')
        ElMessage.error(msg)
      } finally {
        submitting.value = false
      }
    }
  })
}

onMounted(() => {
  fetchSubjects()
  if (isEdit.value) {
    fetchArticle(Number(route.params.id))
  }
})
</script>

<style scoped>
.article-editor {
  padding: 0;
}

.card-header {
  font-weight: 600;
}

.editor-form {
  max-width: 800px;
}

.cover-uploader {
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  width: 320px;
  height: 180px;
  display: flex;
  justify-content: center;
  align-items: center;
  transition: border-color 0.3s;
}

.cover-uploader:hover {
  border-color: #409eff;
}

.cover-uploader-icon {
  font-size: 28px;
  color: #8c939d;
}

.cover-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.upload-tip {
  font-size: 12px;
  color: #909399;
  margin-top: 8px;
}
</style>