import request from '@/utils/request'
import type { 
  ApiResponse, 
  PageResponse, 
  Video, 
  VideoQuery, 
  VideoCreateRequest, 
  VideoUpdateRequest,
  VideoAuditRequest,
  WatchProgressRequest,
  VideoStatistics
} from '@/types'

/**
 * 视频API
 */
export const videoApi = {
  /**
   * 分页查询视频
   * @param params 查询参数（current, size, keyword, subjectId）
   */
  getVideos(params: VideoQuery): Promise<ApiResponse<PageResponse<Video>>> {
    return request({
      url: '/videos/page',
      method: 'POST',
      data: params
    })
  },

  /**
   * 获取视频详情
   * @param id 视频ID
   */
  getVideoDetail(id: number): Promise<ApiResponse<Video>> {
    return request({
      url: `/videos/${id}`,
      method: 'GET'
    })
  },

  /**
   * 增加播放量
   * @param id 视频ID
   */
  incrementViewCount(id: number): Promise<ApiResponse<void>> {
    return request({
      url: `/videos/${id}/view`,
      method: 'POST'
    })
  },

  /**
   * 创建视频
   * @param data 视频信息
   */
  createVideo(data: VideoCreateRequest): Promise<ApiResponse<number>> {
    return request({
      url: '/videos',
      method: 'POST',
      data
    })
  },

  /**
   * 更新视频
   * @param id 视频ID
   * @param data 视频信息
   */
  updateVideo(id: number, data: VideoUpdateRequest): Promise<ApiResponse<void>> {
    return request({
      url: `/videos/${id}`,
      method: 'PUT',
      data
    })
  },

  /**
   * 删除视频
   * @param id 视频ID
   */
  deleteVideo(id: number): Promise<ApiResponse<void>> {
    return request({
      url: `/videos/${id}`,
      method: 'DELETE'
    })
  },

  /**
   * 审核视频
   */
  auditVideo(data: VideoAuditRequest): Promise<ApiResponse<void>> {
    return request({
      url: '/videos/audit',
      method: 'POST',
      data
    })
  },

  /**
   * 点赞视频
   */
  likeVideo(id: number): Promise<ApiResponse<void>> {
    return request({
      url: `/videos/${id}/like`,
      method: 'POST'
    })
  },

  /**
   * 取消点赞
   */
  unlikeVideo(id: number): Promise<ApiResponse<void>> {
    return request({
      url: `/videos/${id}/unlike`,
      method: 'POST'
    })
  },

  /**
   * 查询是否点赞
   */
  hasLiked(id: number): Promise<ApiResponse<boolean>> {
    return request({
      url: `/videos/${id}/is-liked`,
      method: 'GET'
    })
  },

  /**
   * 收藏视频
   */
  collectVideo(id: number): Promise<ApiResponse<void>> {
    return request({
      url: `/videos/${id}/collect`,
      method: 'POST'
    })
  },

  /**
   * 取消收藏
   */
  cancelCollectVideo(id: number): Promise<ApiResponse<void>> {
    return request({
      url: `/videos/${id}/cancel-collect`,
      method: 'POST'
    })
  },

  /**
   * 记录观看进度
   */
  recordWatchProgress(data: WatchProgressRequest): Promise<ApiResponse<void>> {
    return request({
      url: '/videos/progress',
      method: 'POST',
      data
    })
  },

  /**
   * 获取上次观看进度
   */
  getLastWatchProgress(id: number): Promise<ApiResponse<number>> {
    return request({
      url: `/videos/${id}/progress`,
      method: 'GET'
    })
  },

  /**
   * 获取观看历史
   */
  getUserWatchHistory(params: { current: number; size: number }): Promise<ApiResponse<PageResponse<Video>>> {
    return request({
      url: '/videos/history',
      method: 'GET',
      params
    })
  },

  /**
   * 获取热门视频
   */
  getHotVideos(limit: number = 10): Promise<ApiResponse<Video[]>> {
    return request({
      url: '/videos/hot',
      method: 'GET',
      params: { limit }
    })
  },

  /**
   * 获取相关推荐视频
   */
  getRelatedVideos(id: number): Promise<ApiResponse<Video[]>> {
    return request({
      url: `/videos/${id}/related`,
      method: 'GET'
    })
  },

  /**
   * 获取视频统计数据
   */
  getVideoStatistics(id: number): Promise<ApiResponse<VideoStatistics>> {
    return request({
      url: `/videos/${id}/statistics`,
      method: 'GET'
    })
  }
}
