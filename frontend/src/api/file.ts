import request from '@/utils/request'
import type { ApiResponse } from '@/types'

export const fileApi = {
  /**
   * 上传用户头像
   */
  uploadAvatar(file: File): Promise<ApiResponse<string>> {
    const formData = new FormData()
    formData.append('file', file)
    return request({
      url: '/file/upload/avatar',
      method: 'POST',
      data: formData,
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },

  /**
   * 上传文章封面
   */
  uploadArticleCover(file: File, articleId?: number): Promise<ApiResponse<string>> {
    const formData = new FormData()
    formData.append('file', file)
    if (articleId) {
      formData.append('articleId', articleId.toString())
    }
    return request({
      url: '/file/upload/article-cover',
      method: 'POST',
      data: formData,
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },

  /**
   * 上传视频文件
   */
  uploadVideo(file: File, videoId: number): Promise<ApiResponse<string>> {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('videoId', videoId.toString())
    return request({
      url: '/file/upload/video',
      method: 'POST',
      data: formData,
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },

  /**
   * 删除文件
   */
  deleteFile(fileId: number): Promise<ApiResponse<void>> {
    return request({
      url: `/file/${fileId}`,
      method: 'DELETE'
    })
  }
}