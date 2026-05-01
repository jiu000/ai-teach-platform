import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import type { RouteMetaCustom, UserType } from '@/types'

const routes: RouteRecordRaw[] = [
  {
    path: '/',
    redirect: '/home'
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/auth/Login.vue'),
    meta: { title: '登录' } as RouteMetaCustom
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/auth/Register.vue'),
    meta: { title: '注册' } as RouteMetaCustom
  },
  {
    path: '/forgot-password',
    name: 'ForgotPassword',
    component: () => import('@/views/auth/ForgotPassword.vue'),
    meta: { title: '忘记密码' } as RouteMetaCustom
  },
  {
    path: '/home',
    name: 'Home',
    component: () => import('@/views/FrontendHome.vue'),
    meta: { title: '首页', requiresAuth: true } as RouteMetaCustom
  },
  {
    path: '/articles',
    name: 'Articles',
    component: () => import('@/views/Articles.vue'),
    meta: { title: '文章学习', requiresAuth: true, layout: 'frontend' } as RouteMetaCustom
  },
  {
    path: '/videos',
    name: 'Videos',
    component: () => import('@/views/Videos.vue'),
    meta: { title: '视频学习', requiresAuth: true, layout: 'frontend' } as RouteMetaCustom
  },
  {
    path: '/videos/upload',
    name: 'VideoUpload',
    component: () => import('@/views/video/VideoUpload.vue'),
    meta: { title: '发布视频', requiresAuth: true, layout: 'frontend' } as RouteMetaCustom
  },
  {
    path: '/videos/:id',
    name: 'VideoDetail',
    component: () => import('@/views/VideoDetail.vue'),
    meta: { title: '视频详情', requiresAuth: true, layout: 'frontend' } as RouteMetaCustom
  },
  {
    path: '/courses',
    name: 'Courses',
    component: () => import('@/views/Courses.vue'),
    meta: { title: '课程中心', requiresAuth: true, layout: 'frontend' } as RouteMetaCustom
  },
  {
    path: '/course/:id',
    name: 'CourseDetail',
    component: () => import('@/views/CourseDetail.vue'),
    meta: { title: '课程详情', requiresAuth: true, layout: 'frontend' } as RouteMetaCustom
  },
  {
    path: '/profile',
    name: 'Profile',
    component: () => import('@/views/user/Profile.vue'),
    meta: { title: '个人资料', requiresAuth: true } as RouteMetaCustom
  },
  {
    path: '/change-password',
    name: 'ChangePassword',
    component: () => import('@/views/user/ChangePassword.vue'),
    meta: { title: '修改密码', requiresAuth: true } as RouteMetaCustom
  },
  {
    path: '/notifications',
    name: 'NotificationCenter',
    component: () => import('@/views/user/NotificationCenter.vue'),
    meta: { title: '站内信中心', requiresAuth: true } as RouteMetaCustom
  },
  {
    path: '/ai-chat',
    name: 'AiChat',
    redirect: () => {
      // 将 activeTab 设置为 ai-chat，然后重定向到首页
      sessionStorage.setItem('activeTab', 'ai-chat')
      return '/home'
    },
    meta: { title: 'AI 学习助手', requiresAuth: true } as RouteMetaCustom
  },
  {
    path: '/admin',
    name: 'Admin',
    component: () => import('@/views/admin/Layout.vue'),
    meta: { title: '管理后台', requiresAuth: true, roles: ['ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom,
    children: [
      {
        path: 'users',
        name: 'UserManagement',
        component: () => import('@/views/admin/UserManagement.vue'),
        meta: { title: '用户管理', requiresAuth: true, roles: ['ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      },
      {
        path: 'articles',
        name: 'ArticleManagement',
        component: () => import('@/views/admin/ArticleManagement.vue'),
        meta: { title: '文章管理', requiresAuth: true, roles: ['ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      },
      {
        path: 'videos',
        name: 'VideoManagement',
        component: () => import('@/views/admin/VideoManagement.vue'),
        meta: { title: '视频管理', requiresAuth: true, roles: ['ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      },
      {
        path: 'video-audit',
        name: 'VideoAudit',
        component: () => import('@/views/admin/VideoAudit.vue'),
        meta: { title: '审核管理', requiresAuth: true, roles: ['ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      },
      {
        path: 'audit/:id',
        name: 'VideoAuditDetail',
        component: () => import('@/views/admin/VideoAuditDetail.vue'),
        meta: { title: '视频审核详情', requiresAuth: true, roles: ['ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      },
      {
        path: 'subjects',
        name: 'SubjectManagement',
        component: () => import('@/views/admin/SubjectManagement.vue'),
        meta: { title: '学科管理', requiresAuth: true, roles: ['ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      },
      {
        path: 'courses',
        name: 'CourseManagement',
        component: () => import('@/views/admin/CourseManagement.vue'),
        meta: { title: '课程管理', requiresAuth: true, roles: ['ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      },
      {
        path: 'course/create',
        name: 'AdminCourseCreate',
        component: () => import('@/views/admin/AdminCourseEditor.vue'),
        meta: { title: '创建课程', requiresAuth: true, roles: ['ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      },
      {
        path: 'course/edit/:id',
        name: 'AdminCourseEdit',
        component: () => import('@/views/admin/AdminCourseEditor.vue'),
        meta: { title: '编辑课程', requiresAuth: true, roles: ['ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      },
      {
        path: 'enrollments',
        name: 'AdminEnrollmentManagement',
        component: () => import('@/views/teacher/EnrollmentManagement.vue'),
        meta: { title: '申请审批', requiresAuth: true, roles: ['ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      },
      {
        path: 'question-bank',
        name: 'QuestionBankManagement',
        component: () => import('@/views/admin/QuestionBankManagement.vue'),
        meta: { title: '题库管理', requiresAuth: true, roles: ['ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      }
    ]
  },
  {
    path: '/teacher',
    name: 'Teacher',
    component: () => import('@/views/teacher/TeacherLayout.vue'),
    meta: { title: '教师工作台', requiresAuth: true, roles: ['TEACHER', 'ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom,
    redirect: '/teacher/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'TeacherDashboard',
        component: () => import('@/views/teacher/Dashboard.vue'),
        meta: { title: '工作台', requiresAuth: true, roles: ['TEACHER', 'ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      },
      {
        path: 'articles',
        name: 'TeacherArticles',
        component: () => import('@/views/teacher/MyArticles.vue'),
        meta: { title: '我的文章', requiresAuth: true, roles: ['TEACHER', 'ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      },
      {
        path: 'article/create',
        name: 'CreateArticle',
        component: () => import('@/views/teacher/ArticleEditor.vue'),
        meta: { title: '发布文章', requiresAuth: true, roles: ['TEACHER', 'ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      },
      {
        path: 'article/edit/:id',
        name: 'EditArticle',
        component: () => import('@/views/teacher/ArticleEditor.vue'),
        meta: { title: '编辑文章', requiresAuth: true, roles: ['TEACHER', 'ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      },
      {
        path: 'videos',
        name: 'TeacherVideos',
        component: () => import('@/views/teacher/MyVideos.vue'),
        meta: { title: '我的视频', requiresAuth: true, roles: ['TEACHER', 'ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      },
      {
        path: 'video/upload',
        name: 'UploadVideo',
        component: () => import('@/views/teacher/VideoUpload.vue'),
        meta: { title: '发布视频', requiresAuth: true, roles: ['TEACHER', 'ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      },
      {
        path: 'courses',
        name: 'TeacherCourses',
        component: () => import('@/views/teacher/MyCourses.vue'),
        meta: { title: '我的课程', requiresAuth: true, roles: ['TEACHER', 'ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      },
      {
        path: 'course/create',
        name: 'CreateCourse',
        component: () => import('@/views/teacher/CourseEditor.vue'),
        meta: { title: '创建课程', requiresAuth: true, roles: ['TEACHER', 'ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      },
      {
        path: 'course/edit/:id',
        name: 'EditCourse',
        component: () => import('@/views/teacher/CourseEditor.vue'),
        meta: { title: '编辑课程', requiresAuth: true, roles: ['TEACHER', 'ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      },
      {
        path: 'enrollments',
        name: 'EnrollmentManagement',
        component: () => import('@/views/teacher/EnrollmentManagement.vue'),
        meta: { title: '选课审批', requiresAuth: true, roles: ['TEACHER', 'ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      },
      {
        path: 'question-bank',
        name: 'TeacherQuestionBank',
        component: () => import('@/views/admin/QuestionBankManagement.vue'),
        meta: { title: '题库管理', requiresAuth: true, roles: ['TEACHER', 'ADMIN', 'SUPER_ADMIN'] } as RouteMetaCustom
      }
    ]
  },
  {
    path: '/article/:id',
    name: 'ArticleDetail',
    component: () => import('@/views/ArticleDetail.vue'),
    meta: { title: '文章详情', requiresAuth: true, layout: 'frontend' } as RouteMetaCustom
  },
  {
    path: '/exercise/:id',
    name: 'ExerciseDetail',
    component: () => import('@/views/ExerciseDetail.vue'),
    meta: { title: '题目详情', requiresAuth: true, layout: 'frontend' } as RouteMetaCustom
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/NotFound.vue'),
    meta: { title: '页面不存在' } as RouteMetaCustom
  }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes
})

// Navigation Guard
router.beforeEach(async (to, from, next) => {
  const userStore = useUserStore()

  // Set page title
  document.title = `${(to.meta as RouteMetaCustom).title || '智能教学平台'}`

  // Check if authentication is required
  if ((to.meta as RouteMetaCustom).requiresAuth && !userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    next('/login')
    return
  }

  // Check role permissions - 静默拦截，无提示
  const requiredRoles = (to.meta as RouteMetaCustom).roles
  if (requiredRoles) {
    // 等待用户信息加载
    if (!userStore.userInfo && userStore.isLoggedIn) {
      await userStore.fetchUserInfo()
    }
    
    // 检查权限
    if (!userStore.userInfo || !requiredRoles.includes(userStore.userInfo.userType)) {
      next('/home')
      return
    }
  }

  next()
})

export default router
