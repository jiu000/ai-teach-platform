import request from '@/utils/request'
import type {
  ApiResponse,
  PageResponse,
  Course,
  CourseQuery,
  CourseCreateRequest,
  CourseUpdateRequest,
  CourseEpisode,
  EpisodeAddRequest,
  EpisodeUpdateRequest
} from '@/types'

/**
 * 课程API
 */
export const courseApi = {
  // ==================== 课程 CRUD ====================

  getCourses(query: CourseQuery): Promise<ApiResponse<PageResponse<Course>>> {
    return request({ url: '/courses', method: 'GET', params: query })
  },

  getCourseDetail(id: number): Promise<ApiResponse<Course>> {
    return request({ url: `/courses/${id}`, method: 'GET' })
  },

  createCourse(data: CourseCreateRequest): Promise<ApiResponse<Course>> {
    return request({ url: '/courses', method: 'POST', data })
  },

  updateCourse(id: number, data: CourseUpdateRequest): Promise<ApiResponse<Course>> {
    return request({ url: `/courses/${id}`, method: 'PUT', data })
  },

  deleteCourse(id: number): Promise<ApiResponse<void>> {
    return request({ url: `/courses/${id}`, method: 'DELETE' })
  },

  // ==================== 状态管理 ====================

  publishCourse(id: number): Promise<ApiResponse<void>> {
    return request({ url: `/courses/${id}/publish`, method: 'PUT' })
  },

  archiveCourse(id: number): Promise<ApiResponse<void>> {
    return request({ url: `/courses/${id}/archive`, method: 'PUT' })
  },

  // ==================== 集数管理 ====================

  getEpisodes(courseId: number): Promise<ApiResponse<CourseEpisode[]>> {
    return request({ url: `/courses/${courseId}/episodes`, method: 'GET' })
  },

  getEpisodeDetail(courseId: number, episodeId: number): Promise<ApiResponse<CourseEpisode>> {
    return request({ url: `/courses/${courseId}/episodes/${episodeId}`, method: 'GET' })
  },

  addEpisode(courseId: number, data: EpisodeAddRequest): Promise<ApiResponse<CourseEpisode>> {
    return request({ url: `/courses/${courseId}/episodes`, method: 'POST', data })
  },

  updateEpisode(courseId: number, episodeId: number, data: EpisodeUpdateRequest): Promise<ApiResponse<CourseEpisode>> {
    return request({ url: `/courses/${courseId}/episodes/${episodeId}`, method: 'PUT', data })
  },

  removeEpisode(courseId: number, episodeId: number): Promise<ApiResponse<void>> {
    return request({ url: `/courses/${courseId}/episodes/${episodeId}`, method: 'DELETE' })
  }
}
