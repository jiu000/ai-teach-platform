import request from '@/utils/request'
import type {
  ApiResponse,
  PageResponse,
  CourseEnrollment,
  EnrollmentApplyRequest,
  EnrollmentReviewRequest,
  EnrollmentQuery
} from '@/types'

/**
 * 选课申请API
 */
export const courseEnrollmentApi = {
  /**
   * 学生提交选课申请
   */
  apply(data: EnrollmentApplyRequest): Promise<ApiResponse<CourseEnrollment>> {
    return request({ url: '/course-enrollments', method: 'POST', data })
  },

  /**
   * 教师/管理员审批选课申请
   */
  review(id: number, data: EnrollmentReviewRequest): Promise<ApiResponse<void>> {
    return request({ url: `/course-enrollments/${id}/review`, method: 'PUT', data })
  },

  /**
   * 学生取消选课申请
   */
  cancel(id: number): Promise<ApiResponse<void>> {
    return request({ url: `/course-enrollments/${id}`, method: 'DELETE' })
  },

  /**
   * 查询选课申请列表（教师/管理员）
   */
  getEnrollments(query: EnrollmentQuery): Promise<ApiResponse<PageResponse<CourseEnrollment>>> {
    return request({ url: '/course-enrollments', method: 'GET', params: query })
  },

  /**
   * 学生查询自己的选课申请列表
   */
  getMyEnrollments(query: EnrollmentQuery): Promise<ApiResponse<PageResponse<CourseEnrollment>>> {
    return request({ url: '/course-enrollments/my', method: 'GET', params: query })
  },

  /**
   * 查询当前学生对某课程的申请状态
   */
  getEnrollmentStatus(courseId: number): Promise<ApiResponse<CourseEnrollment | null>> {
    return request({ url: '/course-enrollments/status', method: 'GET', params: { courseId } })
  }
}
