import request from '@/utils/request'
import type { ApiResponse, Subject } from '@/types'

/**
 * 学科API
 */
export const subjectApi = {
  /**
   * 获取所有活跃学科
   */
  getActiveSubjects(): Promise<ApiResponse<Subject[]>> {
    return request({
      url: '/subjects/active',
      method: 'GET'
    })
  },

  /**
   * 根据代码获取学科详情
   */
  getSubjectByCode(code: string): Promise<ApiResponse<Subject>> {
    return request({
      url: `/subjects/code/${code}`,
      method: 'GET'
    })
  },

  /**
   * 分页获取学科列表（需要管理员权限）
   */
  getSubjects(data: { page: number; size: number; keyword?: string }): Promise<ApiResponse<{ records: Subject[]; total: number }>> {
    return request({
      url: '/subjects/page',
      method: 'POST',
      data
    })
  },

  /**
   * 创建学科（需要管理员权限）
   */
  createSubject(data: Subject): Promise<ApiResponse<number>> {
    return request({
      url: '/subjects',
      method: 'POST',
      data
    })
  },

  /**
   * 更新学科（需要管理员权限）
   */
  updateSubject(id: number, data: Subject): Promise<ApiResponse<void>> {
    return request({
      url: `/subjects/${id}`,
      method: 'PUT',
      data
    })
  },

  /**
   * 删除学科（需要管理员权限）
   */
  deleteSubject(id: number): Promise<ApiResponse<void>> {
    return request({
      url: `/subjects/${id}`,
      method: 'DELETE'
    })
  }
}
