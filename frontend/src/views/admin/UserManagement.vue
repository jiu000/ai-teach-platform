<template>
  <div class="user-management glass-panel fade-in">
    <div class="page-header">
      <h2>用户管理</h2>
      <div class="header-actions">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索用户名/姓名/邮箱"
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
      </div>
    </div>

    <div class="table-container">
      <el-table 
        :data="users" 
        v-loading="loading" 
        style="width: 100%" 
        class="glass-table"
        :header-cell-style="getTableHeaderStyle()"
        :row-style="{ background: 'transparent' }"
      >
        <el-table-column type="index" label="#" width="60" />
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="username" label="用户名" min-width="120" />
        <el-table-column prop="realName" label="真实姓名" min-width="100">
          <template #default="{ row }">
            {{ row.realName || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="email" label="邮箱" min-width="180" />
        <el-table-column prop="userType" label="角色" width="100">
          <template #default="{ row }">
            <el-tag :type="getUserTypeTag(row.userType)" effect="dark" size="small" class="glass-tag">
              {{ getUserTypeText(row.userType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'danger'" effect="dark" size="small" class="glass-tag">
              {{ row.status === 'ACTIVE' ? '正常' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="注册时间" width="170">
          <template #default="{ row }">
            {{ formatDate(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <div class="action-buttons">
              <el-button link type="primary" size="small" @click="handleEditType(row)">
                角色
              </el-button>
              <el-button
                v-if="row.status === 'ACTIVE'"
                link
                type="warning"
                size="small"
                @click="handleDisable(row)"
              >
                禁用
              </el-button>
              <el-button
                v-else
                link
                type="success"
                size="small"
                @click="handleEnable(row)"
              >
                启用
              </el-button>
              <el-popconfirm
                title="确定要删除该用户吗？"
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
        @size-change="fetchUsers"
        @current-change="fetchUsers"
      />
    </div>

    <!-- 设置用户类型对话框 -->
    <el-dialog
      v-model="typeDialogVisible"
      title="设置用户角色"
      width="400px"
      class="glass-dialog"
      append-to-body
    >
      <el-form :model="typeForm" label-width="80px" class="glass-form">
        <el-form-item label="用户">
          <span class="dialog-text">{{ currentUser?.username }}</span>
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="typeForm.userType" style="width: 100%" class="glass-select">
            <el-option label="学生" value="STUDENT" />
            <el-option label="教师" value="TEACHER" />
            <el-option label="管理员" value="ADMIN" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="typeDialogVisible = false" class="glass-button">取消</el-button>
          <el-button type="primary" @click="handleConfirmType" class="glass-button primary">确定</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 禁用用户对话框 -->
    <el-dialog
      v-model="disableDialogVisible"
      title="禁用用户"
      width="400px"
      class="glass-dialog"
      append-to-body
    >
      <el-form :model="disableForm" label-width="80px" class="glass-form">
        <el-form-item label="用户">
          <span class="dialog-text">{{ currentUser?.username }}</span>
        </el-form-item>
        <el-form-item label="原因">
          <el-input
            v-model="disableForm.reason"
            type="textarea"
            :rows="3"
            placeholder="请输入禁用原因"
            class="glass-input"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="disableDialogVisible = false" class="glass-button">取消</el-button>
          <el-button type="danger" @click="handleConfirmDisable" class="glass-button danger">禁用</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { userApi } from '@/api'
import type { UserInfo, UserType } from '@/types'
import dayjs from 'dayjs'

const loading = ref(false)
const searchKeyword = ref('')
const users = ref<UserInfo[]>([])

// 组件挂载时加载数据
onMounted(() => {
  fetchUsers()
})

// 组件卸载时移除监听器
// 注意：在实际项目中需要在 onUnmounted 中移除事件监听器

const getTableHeaderStyle = () => {
  return { 
    background: 'rgba(255, 255, 255, 0.05)', /* More transparent for starry background */
    color: '#fff',
    fontWeight: '600'
  }
}

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

const typeDialogVisible = ref(false)
const disableDialogVisible = ref(false)
const currentUser = ref<UserInfo | null>(null)

const typeForm = reactive({
  userType: 'STUDENT' as UserType
})

const disableForm = reactive({
  reason: ''
})

const getUserTypeText = (type: UserType) => {
  const typeMap: Record<UserType, string> = {
    STUDENT: '学生',
    TEACHER: '教师',
    ADMIN: '管理员',
    SUPER_ADMIN: '超级管理员'
  }
  return typeMap[type] || type
}

const getUserTypeTag = (type: UserType) => {
  const map: Record<UserType, string> = {
    STUDENT: 'info',
    TEACHER: 'warning',
    ADMIN: 'primary',
    SUPER_ADMIN: 'danger'
  }
  return map[type] || 'info'
}

const formatDate = (date: string) => {
  return dayjs(date).format('YYYY-MM-DD HH:mm')
}

const fetchUsers = async () => {
  loading.value = true
  try {
    const res = await userApi.getUsers({
      page: pagination.page,
      size: pagination.size,
      keyword: searchKeyword.value
    })
    if (res.code === 200 && res.data) {
      users.value = res.data.records
      pagination.total = res.data.total
    }
  } catch (error) {
    console.error('获取用户列表失败', error)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.page = 1
  fetchUsers()
}

const handleEditType = (row: UserInfo) => {
  currentUser.value = row
  typeForm.userType = row.userType
  typeDialogVisible.value = true
}

const handleConfirmType = async () => {
  if (!currentUser.value) return
  
  try {
    await userApi.setUserType(currentUser.value.id, {
      userType: typeForm.userType
    })
    
    ElMessage.success('角色设置成功')
    typeDialogVisible.value = false
    fetchUsers()
  } catch (error) {
    // Error handled by request interceptor
  }
}

const handleDisable = (row: UserInfo) => {
  currentUser.value = row
  disableForm.reason = ''
  disableDialogVisible.value = true
}

const handleConfirmDisable = async () => {
  if (!currentUser.value) return
  try {
    await userApi.disableUser(currentUser.value.id, {
      reason: disableForm.reason
    })
    ElMessage.success('用户已禁用')
    disableDialogVisible.value = false
    fetchUsers()
  } catch (error) {
    // Error handled by request interceptor
  }
}

const handleEnable = async (row: UserInfo) => {
  try {
    await userApi.enableUser(row.id)
    ElMessage.success('用户已启用')
    fetchUsers()
  } catch (error) {
    // ...
  }
}

const handleDelete = async (row: UserInfo) => {
  try {
    await userApi.deleteUser(row.id)
    ElMessage.success('用户已删除')
    fetchUsers()
  } catch (error) {
    // ...
  }
}

onMounted(() => {
  fetchUsers()
})
</script>

<style scoped>
.user-management {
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

.dialog-text {
  color: #333; /* Dialog is usually white based, need to check global.css for glass-dialog */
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
  display: none; /* Remove bottom border */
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
