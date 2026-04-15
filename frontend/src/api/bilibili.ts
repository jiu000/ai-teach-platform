import request from '@/utils/request'
import type { ApiResponse } from '@/types'

export interface BilibiliVideoInfo {
  index: number
  title: string
  duration: number
  url: string
}

export interface BilibiliListResponse {
  success: boolean
  total: number
  videos: BilibiliVideoInfo[]
  error: string
}

export interface BilibiliBatchImportRequest {
  courseId: number
  url: string
  videoIndexes: number[]
  videoTitles: string[]
}

export interface CrawlTaskProgress {
  taskId: string
  total: number
  completed: number
  failed: number
  currentTitle: string
  status: string  // RUNNING, COMPLETED, FAILED, NOT_FOUND
  errorMessage: string
}

/**
 * Bilibili 爬虫 API
 */
export const bilibiliApi = {
  /** 获取 Bilibili 合集视频列表 */
  listVideos(url: string): Promise<ApiResponse<BilibiliListResponse>> {
    return request({ url: '/bilibili/list', method: 'POST', data: { url } })
  },

  /** 批量导入视频到课程 */
  batchImport(data: BilibiliBatchImportRequest): Promise<ApiResponse<string>> {
    return request({ url: '/bilibili/import', method: 'POST', data })
  },

  /** 查询导入进度 */
  getProgress(taskId: string): Promise<ApiResponse<CrawlTaskProgress>> {
    return request({ url: `/bilibili/progress/${taskId}`, method: 'GET' })
  },

  /** 取消导入任务 */
  cancelTask(taskId: string): Promise<ApiResponse<void>> {
    return request({ url: `/bilibili/cancel/${taskId}`, method: 'POST' })
  }
}
