import request from '@/utils/request'
import type {
  ApiResponse,
  SendCodeRequest,
  UserRegisterRequest,
  LoginRequest,
  ResetPasswordRequest,
  TokenResponse
} from '@/types'

/**
 * 认证API
 * 说明：此模块的接口无需认证即可访问
 */
export const authApi = {
  /**
   * 发送验证码
   * 向指定邮箱发送验证码，支持注册和找回密码两种业务场景
   * 业务规则：每个邮箱每60秒内只能发送一次验证码，验证码有效期为5分钟
   * @param data 包含 email 和 type (REGISTRATION | FORGOT_PASSWORD)
   */
  sendCode(data: SendCodeRequest): Promise<ApiResponse<void>> {
    return request({
      url: '/auth/code/send',
      method: 'POST',
      data
    })
  },

  /**
   * 用户注册
   * 使用邮箱验证码完成用户注册
   * 新注册用户默认为STUDENT角色
   * @param data 注册信息
   */
  register(data: UserRegisterRequest): Promise<ApiResponse<void>> {
    return request({
      url: '/auth/register',
      method: 'POST',
      data
    })
  },

  /**
   * 用户登录
   * 验证用户名密码并返回JWT访问令牌和刷新令牌
   * 业务规则：登录失败5次后账号会被锁定5分钟
   * @param data 登录信息
   */
  login(data: LoginRequest): Promise<ApiResponse<TokenResponse>> {
    return request({
      url: '/auth/login',
      method: 'POST',
      data
    })
  },

  /**
   * 重置密码
   * 通过邮箱验证码重置用户密码，用于用户忘记密码时的密码找回
   * @param data 重置密码信息
   */
  resetPassword(data: ResetPasswordRequest): Promise<ApiResponse<void>> {
    return request({
      url: '/auth/reset-password',
      method: 'POST',
      data
    })
  }
}
