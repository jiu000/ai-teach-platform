<template>
  <div class="subject-management glass-panel fade-in">
    <div class="page-header">
      <h2>学科管理</h2>
      <div class="header-actions">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索学科名称/代码"
          clearable
          class="glass-input search-input"
          @clear="handleSearch"
          @keyup.enter="handleSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-button type="primary" class="glass-button" @click="handleSearch">
          搜索
        </el-button>
        <el-button type="success" class="glass-button success" @click="handleAdd">
          <el-icon><Plus /></el-icon>
          添加学科
        </el-button>
      </div>
    </div>

    <div class="table-container">
      <el-table 
        :data="subjects" 
        v-loading="loading" 
        style="width: 100%"
        class="glass-table"
        :header-cell-style="getTableHeaderStyle()"
        :row-style="{ background: 'transparent' }"
      >
        <el-table-column type="index" label="#" width="60" />
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="subjectName" label="学科名称" min-width="150" />
        <el-table-column prop="subjectCode" label="学科代码" min-width="120">
          <template #default="{ row }">
            <el-tag effect="dark" class="glass-tag">{{ row.subjectCode }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" min-width="300" show-overflow-tooltip />
        <el-table-column prop="createdAt" label="创建时间" width="170">
          <template #default="{ row }">
            {{ formatDate(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <div class="action-buttons">
              <el-button link type="primary" size="small" @click="handleEdit(row)">
                编辑
              </el-button>
              <el-popconfirm
                title="确定要删除该学科吗？"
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
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.size"
        :page-sizes="[10, 20, 50]"
        :total="pagination.total"
        layout="total, sizes, prev, pager, next, jumper"
        background
        @size-change="fetchSubjects"
        @current-change="fetchSubjects"
      />
    </div>

    <!-- 添加/编辑学科对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="500px"
      class="glass-dialog"
      append-to-body
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="80px"
        class="glass-form"
      >
        <el-form-item label="学科名称" prop="subjectName">
          <el-input v-model="form.subjectName" placeholder="请输入学科名称" class="glass-input" />
        </el-form-item>
        <el-form-item label="学科代码" prop="subjectCode">
          <el-input v-model="form.subjectCode" placeholder="请输入学科代码（如：MATH101）" class="glass-input" />
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="4"
            placeholder="请输入学科描述"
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
import { reactive, ref, computed, onMounted, watch } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { subjectApi } from '@/api'
import type { Subject } from '@/types'
import dayjs from 'dayjs'

const loading = ref(false)
const dialogVisible = ref(false)
const isEdit = ref(false)
const currentSubjectId = ref<number | undefined>(undefined)
const subjects = ref<Subject[]>([])
const searchKeyword = ref('')

// 组件挂载时加载数据
onMounted(() => {
  fetchSubjects()
})

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

const formRef = ref<FormInstance>()

const form = reactive<Subject>({
  subjectName: '',
  subjectCode: '',
  description: ''
})

const dialogTitle = computed(() => isEdit.value ? '编辑学科' : '添加学科')

const rules: FormRules = {
  subjectName: [
    { required: true, message: '请输入学科名称', trigger: 'blur' }
  ],
  subjectCode: [
    { required: true, message: '请输入学科代码', trigger: 'blur' },
    { pattern: /^[A-Z0-9]+$/, message: '学科代码只能包含大写字母和数字', trigger: 'blur' }
  ],
  description: [
    { required: true, message: '请输入学科描述', trigger: 'blur' }
  ]
}

const getTableHeaderStyle = () => {
  return { 
    background: 'rgba(255, 255, 255, 0.05)', /* More transparent for starry background */
    color: '#fff',
    fontWeight: '600'
  }
}

const formatDate = (date: string) => {
  return date ? dayjs(date).format('YYYY-MM-DD HH:mm') : '-'
}

const fetchSubjects = async () => {
  loading.value = true
  try {
    const res = await subjectApi.getSubjects({
      page: pagination.page,
      size: pagination.size,
      keyword: searchKeyword.value
    })
    if (res.code === 200 && res.data) {
      subjects.value = res.data.records
      pagination.total = res.data.total
    }
  } catch (error) {
    console.error('获取学科列表失败', error)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.page = 1
  fetchSubjects()
}

const resetForm = () => {
  form.subjectName = ''
  form.subjectCode = ''
  form.description = ''
  formRef.value?.clearValidate()
}

const handleAdd = () => {
  isEdit.value = false
  currentSubjectId.value = undefined
  resetForm()
  dialogVisible.value = true
}

const handleEdit = (subject: Subject) => {
  isEdit.value = true
  currentSubjectId.value = subject.id
  form.subjectName = subject.subjectName
  form.subjectCode = subject.subjectCode
  form.description = subject.description
  dialogVisible.value = true
}

const handleSave = async () => {
  if (!formRef.value) return

  await formRef.value.validate(async (valid) => {
    if (valid) {
      try {
        if (isEdit.value && currentSubjectId.value) {
          // 编辑
          await subjectApi.updateSubject(currentSubjectId.value, form)
          ElMessage.success('更新成功')
        } else {
          // 新增
          await subjectApi.createSubject(form)
          ElMessage.success('添加成功')
        }

        dialogVisible.value = false
        fetchSubjects()
      } catch (error) {
        // 错误已在拦截器中处理
      }
    }
  })
}

const handleDelete = async (subject: Subject) => {
  if (!subject.id) {
    ElMessage.warning('无法删除，学科ID不存在')
    return
  }

  try {
    // Assuming delete API is available now
    await requestDelete(subject.id)
    ElMessage.success('学科已删除')
    fetchSubjects()
  } catch (error) {
    // ...
  }
}

// Temporary delete helper until added to api/subject.ts properly or if I missed it
import request from '@/utils/request'
const requestDelete = (id: number) => {
  return request({
    url: `/subjects/${id}`,
    method: 'DELETE'
  })
}

onMounted(() => {
  fetchSubjects()
})
</script>

<style scoped>
.subject-management {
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
}

.search-input {
  width: 300px;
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
</style>
