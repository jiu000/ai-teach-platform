<template>
  <div class="dashboard-layout">
    <!-- Left Sidebar -->
    <aside class="sidebar">
      <div class="sidebar-header">
        <el-icon :size="24" color="#6366F1"><Reading /></el-icon>
        <span class="sidebar-logo">AI教学平台</span>
      </div>

      <nav class="sidebar-tree">
        <!-- 课程分类（一级目录，可展开） -->
        <div class="tree-group">
          <div 
            class="tree-item tree-parent" 
            :class="{ active: activeKey === 'subjects', expanded: subjectsExpanded }"
            @click="toggleSubjects"
          >
            <el-icon class="tree-arrow">
              <ArrowRight v-if="!subjectsExpanded" />
              <ArrowDown v-else />
            </el-icon>
            <el-icon><Sunny /></el-icon>
            <span>课程分类</span>
          </div>
          
          <!-- 子菜单：学科列表 -->
          <div v-show="subjectsExpanded" class="tree-children">
            <div 
              v-for="subject in subjects" 
              :key="subject.id"
              class="tree-item tree-child"
              :class="{ active: activeSubjectId === subject.id }"
              @click="handleSubjectSelect(subject.id)"
            >
              <el-icon><Folder /></el-icon>
              <span>{{ subject.subjectName }}</span>
            </div>
            <!-- 全部推荐选项 -->
            <div 
              class="tree-item tree-child"
              :class="{ active: !activeSubjectId }"
              @click="handleSubjectSelect(null)"
            >
              <el-icon><Grid /></el-icon>
              <span>全部推荐</span>
            </div>
          </div>
        </div>

        <!-- 学习中心（一级目录，可展开） -->
        <div class="tree-group">
          <div 
            class="tree-item tree-parent" 
            :class="{ active: isLearningActive, expanded: learningExpanded }"
            @click="toggleLearning"
          >
            <el-icon class="tree-arrow">
              <ArrowRight v-if="!learningExpanded" />
              <ArrowDown v-else />
            </el-icon>
            <el-icon><Reading /></el-icon>
            <span>学习中心</span>
          </div>
          
          <!-- 子菜单：学习功能 -->
          <div v-show="learningExpanded" class="tree-children">
            <div 
              class="tree-item tree-child"
              :class="{ active: activeKey === 'articles' }"
              @click="handleNav({ key: 'articles', label: '文章学习' })"
            >
              <el-icon><Document /></el-icon>
              <span>文章学习</span>
            </div>
            <div 
              class="tree-item tree-child"
              :class="{ active: activeKey === 'videos' }"
              @click="handleNav({ key: 'videos', label: '视频学习' })"
            >
              <el-icon><VideoCamera /></el-icon>
              <span>视频学习</span>
            </div>
          </div>
        </div>

        <!-- 管理中心（一级目录，仅管理员） -->
        <div v-if="isAdmin" class="tree-group">
          <div 
            class="tree-item tree-parent" 
            :class="{ active: isAdminActive, expanded: adminExpanded }"
            @click="toggleAdmin"
          >
            <el-icon class="tree-arrow">
              <ArrowRight v-if="!adminExpanded" />
              <ArrowDown v-else />
            </el-icon>
            <el-icon><Setting /></el-icon>
            <span>管理中心</span>
          </div>
          
          <!-- 子菜单：管理功能 -->
          <div v-show="adminExpanded" class="tree-children">
            <div 
              v-for="item in adminItems"
              :key="item.key"
              class="tree-item tree-child"
              :class="{ active: activeKey === item.key }"
              @click="handleNav(item)"
            >
              <el-icon>
                <component :is="item.icon" />
              </el-icon>
              <span>{{ item.label }}</span>
            </div>
          </div>
        </div>

        <!-- 设置（一级目录） -->
        <div class="tree-group">
          <div class="tree-group-title">设置</div>
          <div class="tree-children">
            <div 
              class="tree-item tree-child"
              :class="{ active: activeKey === 'settings' }"
              @click="handleSettings"
            >
              <el-icon><User /></el-icon>
              <span>个人资料</span>
            </div>
            <div 
              class="tree-item tree-child"
              :class="{ active: activeKey === 'password' }"
              @click="handlePassword"
            >
              <el-icon><Lock /></el-icon>
              <span>修改密码</span>
            </div>
            <div 
              class="tree-item tree-child"
              @click="handleLogout"
            >
              <el-icon><SwitchButton /></el-icon>
              <span>退出登录</span>
            </div>
          </div>
        </div>
      </nav>
    </aside>

    <!-- Right Content Area -->
    <div class="content-area">
      <header class="content-header">
        <h1 class="content-title">{{ currentTitle }}</h1>
        <div class="header-actions">
          <slot name="header-actions" />
        </div>
      </header>

      <main class="content-body">
        <slot />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import {
  Reading,
  Folder,
  Document,
  VideoCamera,
  User,
  Setting,
  Lock,
  SwitchButton,
  Sunny,
  ArrowRight,
  ArrowDown,
  Grid
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { subjectApi } from '@/api'
import type { Subject } from '@/types'

const router = useRouter()
const userStore = useUserStore()

const isAdmin = computed(() => userStore.isAdmin)

// 学科数据
const subjects = ref<Subject[]>([])
const activeSubjectId = ref<number | null>(null)

// 展开/折叠状态
const subjectsExpanded = ref(false)
const adminExpanded = ref(false)
const learningExpanded = ref(true)

// 加载学科数据
const loadSubjects = async () => {
  try {
    const res = await subjectApi.getActiveSubjects()
    if (res.code === 200 && res.data && res.data.length > 0) {
      subjects.value = res.data
    } else {
      subjects.value = []
    }
  } catch (error) {
    console.error('Failed to load subjects', error)
    subjects.value = []
  }
}

// 展开/折叠切换
const toggleSubjects = () => {
  subjectsExpanded.value = !subjectsExpanded.value
  if (subjectsExpanded.value && subjects.value.length === 0) {
    loadSubjects()
  }
}

const toggleAdmin = () => {
  adminExpanded.value = !adminExpanded.value
}

const toggleLearning = () => {
  learningExpanded.value = !learningExpanded.value
}

// 学科选择
const handleSubjectSelect = (subjectId: number | null) => {
  activeSubjectId.value = subjectId
  router.push('/home')
}

const activeKey = computed(() => {
  const path = router.currentRoute.value.path
  if (path === '/home') return 'subjects'
  if (path === '/articles') return 'articles'
  if (path === '/videos') return 'videos'
  if (path === '/profile') return 'settings'
  if (path === '/change-password') return 'password'
  if (path.startsWith('/admin/users')) return 'admin-users'
  if (path.startsWith('/admin/articles')) return 'admin-articles'
  if (path.startsWith('/admin/videos')) return 'admin-videos'
  if (path.startsWith('/admin/subjects')) return 'admin-subjects'
  return ''
})

// 判断是否在管理中心页面
const isAdminActive = computed(() => {
  const path = router.currentRoute.value.path
  return path.startsWith('/admin/')
})

// 判断是否在学习中心页面
const isLearningActive = computed(() => {
  const path = router.currentRoute.value.path
  return path === '/articles' || path === '/videos'
})

const currentTitle = computed(() => {
  const key = activeKey.value
  const titles: Record<string, string> = {
    subjects: '学科列表',
    articles: '文章学习',
    videos: '视频学习',
    'admin-users': '用户管理',
    'admin-articles': '文章管理',
    'admin-videos': '视频管理',
    'admin-subjects': '学科管理',
    settings: '个人资料',
    password: '修改密码'
  }
  return titles[key] || 'AI教学平台'
})

const adminItems = [
  { key: 'admin-users', label: '用户管理', icon: 'User' },
  { key: 'admin-articles', label: '文章管理', icon: 'Document' },
  { key: 'admin-videos', label: '视频管理', icon: 'VideoCamera' },
  { key: 'admin-subjects', label: '学科管理', icon: 'Folder' }
]

const handleNav = (item: { key: string; label: string; icon?: string }) => {
  const routes: Record<string, string> = {
    subjects: '/home',
    articles: '/articles',
    videos: '/videos',
    'admin-users': '/admin/users',
    'admin-articles': '/admin/articles',
    'admin-videos': '/admin/videos',
    'admin-subjects': '/admin/subjects'
  }
  const route = routes[item.key]
  if (route) {
    router.push(route)
  }
}

const handleSettings = () => {
  router.push('/profile')
}

const handlePassword = () => {
  router.push('/change-password')
}

const handleLogout = async () => {
  await userStore.logout()
  router.push('/login')
}
</script>

<style scoped>
@import url('@/styles/dashboard.css');
</style>