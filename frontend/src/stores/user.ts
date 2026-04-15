import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi, userApi } from '@/api'
import type { UserInfo, LoginRequest } from '@/types'
import { ElMessage } from 'element-plus'

export const useUserStore = defineStore('user', () => {
  // 状态
  const token = ref<string>('')
  const refreshToken = ref<string>('')
  const userInfo = ref<UserInfo | null>(null)

  // 计算属性
  const isLoggedIn = computed(() => !!token.value)
  const isAdmin = computed(() => userInfo.value?.userType === 'ADMIN' || userInfo.value?.userType === 'SUPER_ADMIN')
  const isSuperAdmin = computed(() => userInfo.value?.userType === 'SUPER_ADMIN')

  /**
   * 登录
   */
  const login = async (loginData: LoginRequest) => {
    try {
      const res = await authApi.login(loginData)
      if (res.code === 200 && res.data) {
        token.value = res.data.accessToken
        refreshToken.value = res.data.refreshToken

        // 保存到本地存储
        if (loginData.rememberMe) {
          localStorage.setItem('token', res.data.accessToken)
          localStorage.setItem('refreshToken', res.data.refreshToken)
        } else {
          sessionStorage.setItem('token', res.data.accessToken)
          sessionStorage.setItem('refreshToken', res.data.refreshToken)
        }

        // 获取用户信息
        await fetchUserInfo()
        ElMessage.success('登录成功')
        return true
      }
      return false
    } catch (error) {
      return false
    }
  }

  /**
   * 获取用户信息
   */
  const fetchUserInfo = async () => {
    try {
      const res = await userApi.getCurrentUserInfo()
      if (res.code === 200 && res.data) {
        userInfo.value = res.data
        return true
      }
      return false
    } catch (error) {
      return false
    }
  }

  /**
   * 退出登录
   */
  const logout = async () => {
    try {
      await userApi.logout()
    } catch (error) {
      // 忽略错误，继续清理本地状态
    } finally {
      // 清理状态
      token.value = ''
      refreshToken.value = ''
      userInfo.value = null

      // 清理本地存储
      localStorage.removeItem('token')
      localStorage.removeItem('refreshToken')
      sessionStorage.removeItem('token')
      sessionStorage.removeItem('refreshToken')
    }
  }

  /**
   * 初始化（从本地存储恢复状态）
   */
  const init = async () => {
    const savedToken = localStorage.getItem('token') || sessionStorage.getItem('token')
    const savedRefreshToken = localStorage.getItem('refreshToken') || sessionStorage.getItem('refreshToken')

    if (savedToken && savedRefreshToken) {
      token.value = savedToken
      refreshToken.value = savedRefreshToken
      await fetchUserInfo()
    }
  }

  /**
   * 更新用户信息
   */
  const updateUserInfo = (data: Partial<UserInfo>) => {
    if (userInfo.value) {
      userInfo.value = { ...userInfo.value, ...data }
    }
  }

  return {
    // 状态
    token,
    refreshToken,
    userInfo,
    // 计算属性
    isLoggedIn,
    isAdmin,
    isSuperAdmin,
    // 方法
    login,
    logout,
    fetchUserInfo,
    init,
    updateUserInfo
  }
})
