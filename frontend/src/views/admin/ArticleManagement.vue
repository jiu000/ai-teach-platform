<template>
  <div class="article-management glass-panel fade-in">
    <div class="page-header">
      <h2>文章管理</h2>
      <div class="header-actions">
        <el-input
          v-model="queryParams.keyword"
          placeholder="搜索文章标题"
          clearable
          class="glass-input search-input"
          @clear="handleSearch"
          @keyup.enter="handleSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        
        <el-select
          v-model="queryParams.subjectId"
          placeholder="选择学科"
          clearable
          class="glass-select"
          @change="handleSearch"
          teleported
        >
          <el-option
            v-for="subject in subjects"
            :key="subject.id"
            :label="subject.subjectName"
            :value="subject.id"
          />
        </el-select>

        <el-button type="primary" class="glass-button" @click="handleSearch">
          搜索
        </el-button>
        <el-button type="success" class="glass-button success" @click="handleAdd">
          <el-icon><Plus /></el-icon>
          发布文章
        </el-button>
      </div>
    </div>

    <div class="table-container">
      <el-table 
        :data="articles" 
        v-loading="loading" 
        style="width: 100%"
        class="glass-table"
        :header-cell-style="{ background: 'rgba(255, 255, 255, 0.1)', color: '#fff' }"
        :row-style="{ background: 'transparent' }"
      >
        <el-table-column type="index" label="#" width="60" />
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column prop="subjectName" label="学科" width="120">
          <template #default="{ row }">
            <el-tag effect="dark" class="glass-tag">{{ row.subjectName || '-' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="authorName" label="作者" width="120" />
        <el-table-column prop="views" label="浏览量" width="100" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'PUBLISHED' ? 'success' : 'info'" effect="dark" size="small" class="glass-tag">
              {{ row.status === 'PUBLISHED' ? '已发布' : '草稿' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="170">
          <template #default="{ row }">
            {{ formatDate(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <div class="action-buttons">
              <el-button link type="primary" size="small" @click="handleEdit(row)">
                编辑
              </el-button>
              <el-popconfirm
                title="确定要删除这篇文章吗？"
                @confirm="handleDelete(row)"
                confirm-button-text="删除"
                cancel-button-text="取消"
                confirm-button-type="danger"
              >
                <template #reference>
                  <el-button link type="danger" size="small">删除</el-button>
                </template>
              </el-popconfirm>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="pagination-container">
      <el-pagination
        v-model:current-page="pagination.current"
        v-model:page-size="pagination.size"
        :page-sizes="[10, 20, 50]"
        :total="pagination.total"
        layout="total, sizes, prev, pager, next, jumper"
        background
        @size-change="fetchArticles"
        @current-change="fetchArticles"
      />
    </div>

    <!-- 添加/编辑文章对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑文章' : '发布文章'"
      width="800px"
      class="glass-dialog"
      append-to-body
      top="5vh"
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="80px"
        class="glass-form"
      >
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入文章标题" class="glass-input" />
        </el-form-item>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="学科" prop="subjectId">
              <el-select
                v-model="form.subjectId"
                placeholder="选择学科"
                style="width: 100%"
                class="glass-select"
                clearable
                filterable
                teleported
              >
                <el-option
                  v-for="subject in subjects"
                  :key="subject.id"
                  :label="subject.subjectName"
                  :value="subject.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-select v-model="form.status" placeholder="选择状态" style="width: 100%" class="glass-select">
                <el-option label="发布" value="PUBLISHED" />
                <el-option label="草稿" value="DRAFT" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="摘要" prop="summary">
          <el-input
            v-model="form.summary"
            type="textarea"
            :rows="3"
            placeholder="请输入文章摘要"
            class="glass-input"
          />
        </el-form-item>

        <el-form-item label="标签" prop="tagsStr">
          <el-input v-model="form.tagsStr" placeholder="多个标签用逗号分隔" class="glass-input" />
        </el-form-item>
        
        <el-form-item label="封面" prop="coverUrl">
          <el-upload
            class="cover-uploader"
            :show-file-list="false"
            :http-request="handleUploadCover"
            accept="image/*"
          >
            <img v-if="form.coverUrl" :src="form.coverUrl" class="cover-image" />
            <el-icon v-else class="cover-uploader-icon"><Plus /></el-icon>
          </el-upload>
        </el-form-item>

        <el-form-item label="内容" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="15"
            placeholder="请输入文章内容 (Markdown)"
            class="glass-input"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false" class="glass-button">取消</el-button>
          <el-button type="primary" @click="handleSave" class="glass-button primary">保存</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted, nextTick, watch } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { articleApi, subjectApi, fileApi } from '@/api'
import type { Article, Subject } from '@/types'
import dayjs from 'dayjs'

const loading = ref(false)
const dialogVisible = ref(false)
const isEdit = ref(false)
const currentArticleId = ref<number | undefined>(undefined)
const articles = ref<Article[]>([])
const subjects = ref<Subject[]>([])

// 组件挂载时加载数据
onMounted(() => {
  fetchSubjects()
})

const queryParams = reactive({
  keyword: '',
  subjectId: undefined as number | undefined
})

const pagination = reactive({
  current: 1,
  size: 10,
  total: 0
})

const formRef = ref<FormInstance>()

const form = reactive({
  title: '',
  content: '',
  summary: '',
  coverUrl: '',
  subjectId: undefined as number | undefined,
  tagsStr: '',
  status: 'PUBLISHED'
})

const rules: FormRules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入内容', trigger: 'blur' }],
  subjectId: [{ required: true, message: '请选择学科', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

const getTableHeaderStyle = () => {
  return { 
    background: 'rgba(255, 255, 255, 0.05)', /* More transparent */
    color: '#fff',
    fontWeight: '600'
  }
}

const formatDate = (date: string) => {
  return date ? dayjs(date).format('YYYY-MM-DD HH:mm') : '-'
}

const fetchSubjects = async () => {
  try {
    const res = await subjectApi.getActiveSubjects()
    if (res.code === 200 && res.data) {
      subjects.value = res.data
    }
  } catch (error) {
    console.error('获取学科列表失败', error)
  }
}

const fetchArticles = async () => {
  loading.value = true
  try {
    const res = await articleApi.getArticles({
      current: pagination.current,
      size: pagination.size,
      keyword: queryParams.keyword,
      subjectId: queryParams.subjectId
    })
    if (res.code === 200 && res.data) {
      articles.value = res.data.records
      pagination.total = res.data.total
    } else {
      articles.value = []
      pagination.total = 0
    }
  } catch (error) {
    console.error('获取文章列表失败', error)
    articles.value = []
    pagination.total = 0
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.current = 1
  fetchArticles()
}

const resetForm = () => {
  form.title = ''
  form.content = ''
  form.summary = ''
  form.coverUrl = ''
  form.subjectId = undefined
  form.tagsStr = ''
  form.status = 'PUBLISHED'
  formRef.value?.clearValidate()
}

const handleAdd = async () => {
  isEdit.value = false
  currentArticleId.value = undefined
  resetForm()
  // 确保学科数据已加载
  if (subjects.value.length === 0) {
    await fetchSubjects()
  }
  dialogVisible.value = true
}

const handleEdit = (row: any) => {
  isEdit.value = true
  currentArticleId.value = row.id
  form.title = row.title
  form.content = row.content
  form.summary = row.summary
  form.coverUrl = row.coverUrl
  form.subjectId = row.subjectId ? Number(row.subjectId) : undefined
  form.tagsStr = row.tags ? row.tags.join(',') : ''
  form.status = row.status
  dialogVisible.value = true
}

const handleSave = async () => {
  if (!formRef.value) return

  await formRef.value.validate(async (valid) => {
    if (valid) {
      try {
        const data = {
          ...form,
          tags: form.tagsStr ? form.tagsStr.split(',').map(t => t.trim()) : []
        }

        if (isEdit.value && currentArticleId.value) {
          await articleApi.updateArticle(currentArticleId.value, data)
          ElMessage.success('更新成功')
        } else {
          await articleApi.createArticle(data)
          ElMessage.success('发布成功')
        }

        dialogVisible.value = false
        fetchArticles()
      } catch (error) {
        // 错误处理
      }
    }
  })
}

const handleUploadCover = async (options: any) => {
  const { file } = options
  try {
    const res = await fileApi.uploadArticleCover(file, currentArticleId.value)
    if (res.code === 200 && res.data) {
      form.coverUrl = res.data
      ElMessage.success('封面上传成功')
    } else {
      ElMessage.error(res.message || '封面上传失败')
    }
  } catch (error) {
    console.error('封面上传失败', error)
    ElMessage.error('封面上传失败')
  }
}

const handleDelete = async (row: Article) => {
  try {
    await articleApi.deleteArticle(row.id)
    ElMessage.success('文章已删除')
    fetchArticles()
  } catch (error) {
    // ...
  }
}

onMounted(() => {
  fetchSubjects()
  fetchArticles()
})
</script>

<style scoped>
.article-management {
  padding: 24px;
  min-height: calc(100vh - 100px);
  display: flex;
  flex-direction: column;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.page-header h2 {
  color: var(--color-text-primary);
  margin: 0;
  font-size: 24px;
  font-weight: 500;
}

.header-actions {
  display: flex;
  gap: 12px;
  align-items: center;
}

.search-input {
  width: 250px;
}

.glass-select {
  width: 150px;
}

.table-container {
  flex: 1;
  border-radius: 12px;
  overflow: hidden;
  margin-bottom: 20px;
}

.pagination-container {
  display: flex;
  justify-content: flex-end;
  padding: 10px 0;
}

/* Glass table specific overrides */
:deep(.el-table) {
  background-color: transparent !important;
  --el-table-tr-bg-color: transparent;
  --el-table-header-bg-color: rgba(30, 30, 50, 0.3); /* More transparent for starry background */
  --el-table-row-hover-bg-color: rgba(30, 30, 50, 0.2); /* More transparent */
  color: var(--color-text-primary);
}

/* Dark Theme Table */
:root.dark :deep(.el-table) {
  --el-table-header-bg-color: rgba(255, 255, 255, 0.1);
  --el-table-row-hover-bg-color: rgba(255, 255, 255, 0.15);
  color: #F5F3FF;
}

:deep(.el-table__inner-wrapper::before) {
  display: none;
}

:deep(.el-table td.el-table__cell),
:deep(.el-table th.el-table__cell.is-leaf) {
  border-bottom: 1px solid var(--color-border);
}

:deep(.el-pagination.is-background .el-pager li:not(.is-disabled).is-active) {
  background-color: var(--color-primary);
}

:deep(.el-pagination.is-background .el-pager li) {
  background-color: var(--color-bg-glass);
  color: var(--color-text-primary);
  border: 1px solid var(--color-border);
}

:deep(.el-pagination.is-background .btn-prev),
:deep(.el-pagination.is-background .btn-next) {
  background-color: var(--color-bg-glass);
  color: var(--color-text-primary);
  border: 1px solid var(--color-border);
}

/* Dark Theme Pagination */
:root.dark :deep(.el-pagination.is-background .el-pager li) {
  background-color: rgba(255, 255, 255, 0.1);
  color: #F5F3FF;
  border: 1px solid rgba(255, 255, 255, 0.1);
}

:root.dark :deep(.el-pagination.is-background .btn-prev),
:root.dark :deep(.el-pagination.is-background .btn-next) {
  background-color: rgba(255, 255, 255, 0.1);
  color: #F5F3FF;
  border: 1px solid rgba(255, 255, 255, 0.1);
}

/* Select dropdown style override */
:deep(.el-select-dropdown__item) {
  color: #333; /* Make dropdown items readable */
}

.cover-uploader {
  border: 1px dashed rgba(255, 255, 255, 0.3);
  border-radius: 6px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  width: 178px;
  height: 100px;
  display: flex;
  justify-content: center;
  align-items: center;
  transition: border-color 0.3s;
}

.cover-uploader:hover {
  border-color: #6366F1;
}

.cover-uploader-icon {
  font-size: 28px;
  color: rgba(255, 255, 255, 0.6);
  width: 178px;
  height: 100px;
  text-align: center;
  line-height: 100px;
}

.cover-image {
  width: 178px;
  height: 100px;
  display: block;
  object-fit: cover;
}
</style>
