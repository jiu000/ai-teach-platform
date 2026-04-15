import request from '@/utils/request'
import type { ApiResponse, NotificationVO, NotificationQuery, PageResponse, SystemNoticeCreateDTO } from '@/types'

export const notificationApi = {
  getPage(data: NotificationQuery): Promise<ApiResponse<PageResponse<NotificationVO>>> {
    return request({
      url: '/notification/page',
      method: 'POST',
      data
    })
  },

  getUnreadCount(): Promise<ApiResponse<number>> {
    return request({
      url: '/notification/unread-count',
      method: 'GET'
    })
  },

  read(id: number): Promise<ApiResponse<void>> {
    return request({
      url: `/notification/read/${id}`,
      method: 'POST'
    })
  },

  readAll(): Promise<ApiResponse<void>> {
    return request({
      url: '/notification/read-all',
      method: 'POST'
    })
  },

  delete(id: number): Promise<ApiResponse<void>> {
    return request({
      url: `/notification/${id}`,
      method: 'DELETE'
    })
  },

  /** 管理员发布系统公告 */
  sendSystemNotice(data: SystemNoticeCreateDTO): Promise<ApiResponse<void>> {
    return request({
      url: '/admin/notification/system-notice',
      method: 'POST',
      data
    })
  }
}
