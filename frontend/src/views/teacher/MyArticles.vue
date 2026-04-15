<template>
  <div class="my-articles">
    <!-- 搜索栏 -->
    <el-card class="search-card">
      <el-form :inline="true" :model="searchForm" class="search-form">
        <el-form-item label="标题">
          <el-input v-model="searchForm.keyword" placeholder="请输入文章标题" clearable @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchForm.status" placeholder="全部状态" clearable>
            <el-option label="草稿" value="DRAFT" />
            <el-option label="审核中" value="REVIEWING" />
            <el-option label="已发布" value="PUBLISHED" />
            <el-option label="已下架" value="OFFLINE" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>
            搜索
          </el-button>
          <el-button @click="resetSearch">
            <el-icon><Refresh /></el-icon>
            重置
          </el-button>
          <el-button type="success" @click="$router.push('/teacher/article/create')">
            <el-icon><Plus /></el-icon>
            发布文章
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 文章列表 -->
    <el-card class="list-card">
      <el-table
        v-loading="loading"
        :data="articles"
        style="width: 100%"
        border
      >
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column prop="subjectName" label="学科" width="120" />
        <el-table-column prop="viewCount" label="浏览量" width="100" align="center" />
        <el-table-column prop="status" label="状态" width="140" align="center">
          <template #default="{ row }">
            <el-tooltip
              v-if="row.status === 'DRAFT' && row.reviewReason"
              :content="'审核不通过：' + row.reviewReason"
              placement="top"
              effect="dark"
            >
              <el-tag type="danger" effect="plain">
                审核不通过
              </el-tag>
            </el-tooltip>
            <el-tag v-else :type="getStatusType(row.status)" effect="plain">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="发布时间" width="180" align="center">
          <template #default="{ row }">
            {{ formatTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right" align="center">
          <template #default="{ row }">
            <el-button
              type="primary"
              link
              size="small"
              :disabled="row.status === 'REVIEWING'"
              @click="handleEdit(row)"
            >
              编辑
            </el-button>
            <el-button
              v-if="row.status === 'DRAFT' || row.status === 'OFFLINE'"
              type="success"
              link
              size="small"
              @click="handlePublish(row)"
            >
              发布
            </el-button>
            <el-button
              v-if="row.status === 'PUBLISHED'"
              type="warning"
              link
              size="small"
              @click="handleOffline(row)"
            >
              下架
            </el-button>
            <el-button
              type="danger"
              link
              size="small"
              :disabled="row.status === 'REVIEWING'"
              @click="handleDelete(row)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-container">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { articleApi } from '@/api'
import type { Article, ArticleStatus } from '@/types'
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import dayjs from 'dayjs'

const router = useRouter()

// 搜索表单
const searchForm = reactive({
  keyword: '',
  status: '' as ArticleStatus | ''
})

// 列表数据
const loading = ref(false)
const articles = ref<Article[]>([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

// 获取文章列表
const fetchArticles = async () => {
  loading.value = true
  try {
    const res = await articleApi.getMyArticles(
      currentPage.value,
      pageSize.value,
      searchForm.status || undefined
    )
    if (res.code === 200) {
      articles.value = res.data.records
      total.value = res.data.total
    }
  } catch (error) {
    ElMessage.error('获取文章列表失败')
  } finally {
    loading.value = false
  }
}

// 搜索
const handleSearch = () => {
  currentPage.value = 1
  fetchArticles()
}

// 重置
const resetSearch = () => {
  searchForm.keyword = ''
  searchForm.status = ''
  handleSearch()
}

// 分页大小改变
const handleSizeChange = (val: number) => {
  pageSize.value = val
  fetchArticles()
}

// 页码改变
const handleCurrentChange = (val: number) => {
  currentPage.value = val
  fetchArticles()
}

// 编辑文章
const handleEdit = (row: Article) => {
  router.push(`/teacher/article/edit/${row.id}`)
}

// 发布文章
const handlePublish = async (row: Article) => {
  try {
    await ElMessageBox.confirm('确定要发布这篇文章吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    await articleApi.publishArticle(row.id)
    ElMessage.success('文章已提交，等待审核中')
    fetchArticles()
  } catch (error: any) {
    if (error !== 'cancel') {
      const msg = error?.response?.data?.message || '发布失败'
      ElMessage.error(msg)
    }
  }
}

// 下架文章
const handleOffline = async (row: Article) => {
  try {
    await ElMessageBox.confirm('确定要下架这篇文章吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    await articleApi.offlineArticle(row.id)
    ElMessage.success('下架成功')
    fetchArticles()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('下架失败')
    }
  }
}

// 删除文章
const handleDelete = async (row: Article) => {
  try {
    await ElMessageBox.confirm('确定要删除这篇文章吗？删除后无法恢复！', '警告', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'error'
    })
    
    await articleApi.deleteArticle(row.id)
    ElMessage.success('删除成功')
    fetchArticles()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

// 格式化时间
const formatTime = (time: string) => {
  return dayjs(time).format('YYYY-MM-DD HH:mm')
}

// 获取状态类型
const getStatusType = (status: string) => {
  const types: Record<string, string> = {
    'DRAFT': 'info',
    'REVIEWING': '',
    'PUBLISHED': 'success',
    'OFFLINE': 'warning'
  }
  return types[status] || 'info'
}

// 获取状态标签
const getStatusLabel = (status: string) => {
  const labels: Record<string, string> = {
    'DRAFT': '草稿',
    'REVIEWING': '审核中',
    'PUBLISHED': '已发布',
    'OFFLINE': '已下架'
  }
  return labels[status] || status
}

onMounted(() => {
  fetchArticles()
})
</script>

<style scoped>
.my-articles {
  padding: 0;
}

.search-card {
  margin-bottom: 20px;
}

.search-form :deep(.el-input) {
  width: 220px;
}

.search-form :deep(.el-select) {
  width: 180px;
}

.list-card {
  min-height: 500px;
}

.pagination-container {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}
</style>