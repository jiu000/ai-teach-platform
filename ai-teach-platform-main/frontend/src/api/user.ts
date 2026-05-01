import request from '@/utils/request'
import type {
  ApiResponse,
  PageResponse,
  UserInfo,
  UserQuery,
  UserUpdateRequest,
  ChangePasswordRequest,
  DisableUserRequest,
  SetUserTypeRequest
} from '@/types'

/**
 * 用户API
 */
export const userApi = {
  /**
   * 获取当前用户信息
   * 需要认证
   */
  getCurrentUserInfo(): Promise<ApiResponse<UserInfo>> {
    return request({
      url: '/user/info',
      method: 'GET'
    })
  },

  /**
   * 根据ID获取用户信息
   * 需要权限检查，只有用户自己或管理员可以查看
   * @param userId 用户ID
   */
  getUserById(userId: number): Promise<ApiResponse<UserInfo>> {
    return request({
      url: `/user/${userId}`,
      method: 'GET'
    })
  },

  /**
   * 更新用户信息
   * 用户只能修改自己的信息
   * @param data 用户信息
   */
  updateUser(data: UserUpdateRequest): Promise<ApiResponse<void>> {
    return request({
      url: '/user/update',
      method: 'POST',
      data
    })
  },

  /**
   * 修改密码
   * 需要验证旧密码
   * @param data 密码信息
   */
  changePassword(data: ChangePasswordRequest): Promise<ApiResponse<void>> {
    return request({
      url: '/user/change-password',
      method: 'POST',
      data
    })
  },

  /**
   * 退出登录
   * 清除登录状态和令牌
   */
  logout(): Promise<ApiResponse<void>> {
    return request({
      url: '/user/logout',
      method: 'POST'
    })
  },

  /**
   * 分页获取用户列表
   * 仅管理员可调用
   * @param params 查询参数
   */
  getUsers(params: UserQuery): Promise<ApiResponse<PageResponse<UserInfo>>> {
    return request({
      url: '/user/page',
      method: 'POST',
      data: params
    })
  },

  /**
   * 检查用户名是否存在
   * 用于前端实时验证
   * @param username 用户名
   */
  checkUsername(username: string): Promise<ApiResponse<boolean>> {
    return request({
      url: '/user/check-username',
      method: 'GET',
      params: { username }
    })
  },

  /**
   * 检查邮箱是否存在
   * 用于前端实时验证
   * @param email 邮箱
   */
  checkEmail(email: string): Promise<ApiResponse<boolean>> {
    return request({
      url: '/user/check-email',
      method: 'GET',
      params: { email }
    })
  },

  /**
   * 删除用户
   * 管理员删除用户账号（软删除）
   * @param userId 用户ID
   */
  deleteUser(userId: number): Promise<ApiResponse<void>> {
    return request({
      url: `/user/${userId}`,
      method: 'DELETE'
    })
  },

  /**
   * 禁用用户
   * 禁用用户账号，使其无法登录
   * @param userId 用户ID
   * @param data 禁用原因（可选）
   */
  disableUser(userId: number, data?: DisableUserRequest): Promise<ApiResponse<void>> {
    return request({
      url: `/user/${userId}/disable`,
      method: 'POST',
      data: data || {}
    })
  },

  /**
   * 启用用户
   * 启用已禁用的用户账户，使其可以正常登录
   * @param userId 用户ID
   */
  enableUser(userId: number): Promise<ApiResponse<void>> {
    return request({
      url: `/user/${userId}/enable`,
      method: 'POST'
    })
  },

  /**
   * 设置用户类型
   * 修改用户的职位类型（user_type）
   * @param userId 用户ID
   * @param data 用户类型信息
   */
  setUserType(userId: number, data: SetUserTypeRequest): Promise<ApiResponse<void>> {
    return request({
      url: `/user/${userId}/set-type`,
      method: 'POST',
      data
    })
  }
}
