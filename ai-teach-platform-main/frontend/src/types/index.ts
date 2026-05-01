/**
 * ==================== 通用类型 ====================
 */

/**
 * API响应包装器
 */
export interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
  timestamp?: number
}

/**
 * 分页响应结构
 */
export interface PageResponse<T> {
  records: T[]
  total: number
  size: number
  current: number
  pages: number
}

/**
 * ==================== 用户相关类型 ====================
 */

/**
 * 用户类型枚举
 */
export enum UserType {
  STUDENT = 'STUDENT',
  TEACHER = 'TEACHER',
  ADMIN = 'ADMIN',
  SUPER_ADMIN = 'SUPER_ADMIN'
}

/**
 * 用户状态枚举
 */
export enum UserStatus {
  ACTIVE = 'ACTIVE',       // 正常
  SUSPENDED = 'SUSPENDED', // 已禁用
  LOCKED = 'LOCKED',       // 已锁定
  INACTIVE = 'INACTIVE'    // 待审核
}

/**
 * 用户信息响应
 */
export interface UserInfo {
  id: number
  username: string
  email: string
  phone: string | null
  realName: string | null
  avatarUrl: string | null
  userType: UserType
  status: UserStatus
  lastLoginAt: string | null
  lastLoginIp: string | null
  createdAt: string
  updatedAt: string
}

/**
 * 用户查询参数
 */
export interface UserQuery {
  page?: number
  size?: number
  keyword?: string
}

/**
 * 更新用户请求
 */
export interface UserUpdateRequest {
  id: number
  avatarUrl?: string
  phone?: string
  realName?: string
}

/**
 * 修改密码请求
 */
export interface ChangePasswordRequest {
  oldPassword: string
  newPassword: string
  confirmPassword: string
}

/**
 * 禁用用户请求
 */
export interface DisableUserRequest {
  reason?: string
}

/**
 * 设置用户类型请求
 */
export interface SetUserTypeRequest {
  userType: UserType
}

/**
 * ==================== 认证相关类型 ====================
 */

/**
 * 验证码类型枚举
 */
export enum VerificationCodeType {
  REGISTRATION = 'REGISTRATION',
  FORGOT_PASSWORD = 'FORGOT_PASSWORD'
}

/**
 * 发送验证码请求
 */
export interface SendCodeRequest {
  email: string
  type: VerificationCodeType
}

/**
 * 用户注册请求
 */
export interface UserRegisterRequest {
  username: string
  email: string
  password: string
  confirmPassword: string
  verificationCode: string
}

/**
 * 用户登录请求
 */
export interface LoginRequest {
  username: string
  password: string
  rememberMe?: boolean
}

/**
 * 重置密码请求
 */
export interface ResetPasswordRequest {
  email: string
  newPassword: string
  confirmPassword: string
  verificationCode: string
}

/**
 * 令牌响应
 */
export interface TokenResponse {
  accessToken: string
  refreshToken: string
  tokenType: string
  expiresIn: number
}

/**
 * ==================== 学科相关类型 ====================
 */

/**
 * 学科信息
 */
export interface Subject {
  id?: number
  subjectName: string
  subjectCode: string
  description?: string
  coverUrl?: string
  status?: string
  sort?: number
  createTime?: string
  updateTime?: string
}

/**
 * 学科查询参数
 */
export interface SubjectQuery {
  page?: number
  size?: number
  keyword?: string
}

/**
 * 创建学科请求
 */
export interface SubjectCreateRequest {
  subjectName: string
  subjectCode: string
  description?: string
}

/**
 * 更新学科请求
 */
export interface SubjectUpdateRequest extends SubjectCreateRequest {
  id: number
}

/**
 * ==================== 文章相关类型 ====================
 */

/**
 * 文章状态枚举
 */
export enum ArticleStatus {
  DRAFT = 'DRAFT',
  REVIEWING = 'REVIEWING',
  PUBLISHED = 'PUBLISHED',
  OFFLINE = 'OFFLINE'
}

/**
 * 文章统计信息
 */
export interface ArticleStats {
  subjectId: number
  subjectName: string
  articleCount: number
  totalViews: number
}

/**
 * 标签信息
 */
export interface TagVO {
  tagName: string
  count: number
  weight: number
}

/**
 * 搜索标签请求
 */
export interface TagSearchRequest {
  keyword: string
  limit?: number
}

/**
 * 文章查询参数
 */
export interface ArticleQuery {
  current?: number
  size?: number
  keyword?: string
  subjectId?: number
  status?: ArticleStatus
  authorId?: number
  startTime?: string
  endTime?: string
}

/**
 * 文章信息（列表/热门）
 */
export interface Article {
  id: number
  title: string
  summary: string
  coverUrl: string | null
  authorName: string
  subjectName: string
  viewCount: number
  likeCount?: number
  tags: string[]
  createdAt: string
  updatedAt?: string
  content?: string         // 详情时包含
  subjectId?: number       // 创建/更新时需要
  authorId?: number        // 创建/更新时需要
  status?: ArticleStatus   // 创建/更新时需要
  reviewReason?: string    // AI审核不通过原因
}

/**
 * 文章详情（完整信息）
 */
export interface ArticleDetail extends Article {
  content: string
  authorId: number
  status: ArticleStatus
}

/**
 * 创建文章请求
 */
export interface ArticleCreateRequest {
  title: string
  content: string
  summary?: string
  coverUrl?: string
  subjectId: number
  tags?: string[]
  status: ArticleStatus
}

/**
 * 更新文章请求
 */
export interface ArticleUpdateRequest {
  title?: string
  content?: string
  summary?: string
  coverUrl?: string
  subjectId?: number
  tags?: string[]
  status?: ArticleStatus
}

/**
 * ==================== 视频相关类型 ====================
 */

/**
 * 视频状态枚举
 */
export enum VideoStatus {
  PENDING = 'PENDING',
  PUBLISHED = 'PUBLISHED',
  REJECTED = 'REJECTED',
  ARCHIVED = 'ARCHIVED'
}

/**
 * 视频信息
 */
export interface Video {
  id: number
  title: string
  description: string
  videoUrl: string
  coverUrl: string
  uploaderName: string
  subjectName: string
  viewCount: number
  duration: number
  status: VideoStatus
  createdAt: string
  updatedAt?: string
  subjectId?: number       // 创建/更新时需要
  uploaderId?: number      // 创建/更新时需要
}

/**
 * 视频详情
 */
export interface VideoDetail extends Video {
  subjectId: number
  uploaderId: number
}

/**
 * 视频统计信息
 */
export interface VideoStatistics {
  videoId: number
  viewCount: number
  likeCount: number
  collectCount: number
  commentCount: number
}

/**
 * 视频查询参数
 */
export interface VideoQuery {
  current?: number
  size?: number
  keyword?: string
  subjectId?: number
}

/**
 * 创建视频请求
 */
export interface VideoCreateRequest {
  title: string
  description: string
  videoUrl: string
  coverUrl?: string
  subjectId: number
  tags?: string[]
  duration?: number
}

/**
 * 更新视频请求
 */
export interface VideoUpdateRequest extends VideoCreateRequest {
  id: number
}

/**
 * 视频审核请求
 */
export interface VideoAuditRequest {
  videoId: number
  pass: boolean
  reason?: string
}

/**
 * 观看进度请求
 */
export interface WatchProgressRequest {
  videoId: number
  progressSeconds: number
}

/**
 * ==================== 课程相关类型 ====================
 */

/**
 * 课程状态枚举
 */
export enum CourseStatus {
  DRAFT = 'DRAFT',
  PUBLISHED = 'PUBLISHED',
  ARCHIVED = 'ARCHIVED'
}

/**
 * 课程集数信息
 */
export interface CourseEpisode {
  id: number
  courseId: number
  videoId: number
  episodeNumber: number
  episodeTitle: string | null
  sortOrder: number
  isFree: boolean
  videoTitle: string
  videoUrl: string
  coverUrl: string | null
  duration: number
  viewCount: number
}

/**
 * 课程信息
 */
export interface Course {
  id: number
  courseCode: string
  courseName: string
  description: string | null
  subject: string
  coverImage: string | null
  episodeCount: number
  totalDuration: number
  teacherId: number
  teacherName: string
  status: CourseStatus
  createdAt: string
  updatedAt: string
  episodes?: CourseEpisode[]
  accessGranted?: boolean
}

/**
 * 课程查询参数
 */
export interface CourseQuery {
  keyword?: string
  subject?: string
  status?: CourseStatus
  teacherId?: number
  pageNum?: number
  pageSize?: number
}

/**
 * 创建课程请求
 */
export interface CourseCreateRequest {
  courseCode: string
  courseName: string
  description?: string
  subject: string
  coverImage?: string
}

/**
 * 更新课程请求
 */
export interface CourseUpdateRequest {
  courseName?: string
  description?: string
  subject?: string
  coverImage?: string
  status?: CourseStatus
}

/**
 * 添加集数请求（同时上传视频）
 */
export interface EpisodeAddRequest {
  title: string
  videoUrl: string
  coverUrl?: string
  description?: string
  duration?: number
  episodeNumber: number
  episodeTitle?: string
  isFree?: boolean
}

/**
 * 更新集数请求
 */
export interface EpisodeUpdateRequest {
  episodeTitle?: string
  episodeNumber?: number
  isFree?: boolean
}

/**
 * ==================== 站内信相关类型 ====================
 */

/**
 * 站内信展示对象
 */
export interface NotificationVO {
  id: number
  notificationId: number
  title: string
  content: string
  level: 'LOW' | 'NORMAL' | 'IMPORTANT' | 'URGENT'
  bizType: string
  bizId: number | null
  bizStatus: string | null
  actionUrl: string | null
  isRead: boolean
  readAt: string | null
  createdAt: string
}

/**
 * 站内信查询参数
 */
export interface NotificationQuery {
  current?: number
  size?: number
  isRead?: number
  bizType?: string
}

/**
 * 发布系统公告请求参数
 */
export interface SystemNoticeCreateDTO {
  title: string
  content: string
  level: 'LOW' | 'NORMAL' | 'IMPORTANT' | 'URGENT'
  targetType: 'USER' | 'ROLE' | 'ALL'
  targetRoleCode?: string
  actionUrl?: string
}

/**
 * ==================== 选课申请相关类型 ====================
 */

/**
 * 选课申请状态枚举
 */
export enum CourseEnrollmentStatus {
  PENDING = '待审批',
  APPROVED = '已通过',
  REJECTED = '已拒绝'
}

/**
 * 选课申请信息
 */
export interface CourseEnrollment {
  id: number
  courseId: number
  courseName: string
  courseCoverImage: string | null
  studentId: number
  studentName: string
  status: CourseEnrollmentStatus
  applyReason: string | null
  rejectReason: string | null
  reviewedBy: number | null
  reviewerName: string | null
  reviewedAt: string | null
  createdAt: string
}

/**
 * 提交选课申请请求
 */
export interface EnrollmentApplyRequest {
  courseId: number
  applyReason?: string
}

/**
 * 审批选课申请请求
 */
export interface EnrollmentReviewRequest {
  approved: boolean
  rejectReason?: string
}

/**
 * 选课申请查询参数
 */
export interface EnrollmentQuery {
  courseId?: number
  studentId?: number
  status?: CourseEnrollmentStatus
  pageNum?: number
  pageSize?: number
}

/**
 * ==================== 题库相关类型 ====================
 */

/**
 * 题目类型枚举
 */
export enum QuestionType {
  SINGLE = 'SINGLE',
  MULTIPLE = 'MULTIPLE',
  FILL = 'FILL',
  ESSAY = 'ESSAY'
}

/**
 * 题目难度枚举
 */
export enum QuestionDifficulty {
  EASY = 'EASY',
  MEDIUM = 'MEDIUM',
  HARD = 'HARD',
  VERY_HARD = 'VERY_HARD'
}

/**
 * 难度显示名称映射
 */
export const DifficultyLabel: Record<string, string> = {
  EASY: '简单',
  MEDIUM: '中等',
  HARD: '困难',
  VERY_HARD: '极难'
}

/**
 * 题型显示名称映射
 */
export const QuestionTypeLabel: Record<string, string> = {
  SINGLE: '单选题',
  MULTIPLE: '多选题',
  FILL: '填空题',
  ESSAY: '问答题'
}

/**
 * 练习题信息
 */
export interface ExerciseQuestion {
  id: number
  subjectId: number
  subjectName: string
  title: string
  content: string
  questionType: QuestionType
  options: string[]
  answer?: string
  analysis?: string
  difficulty: string
  status?: string
  reviewReason?: string
  creatorId: number
  creatorName: string
  createdAt: string
  updatedAt: string
}

/**
 * 创建练习题请求
 */
export interface ExerciseQuestionCreateRequest {
  subjectId: number
  title: string
  content: string
  questionType: QuestionType
  options?: string[]
  answer?: string
  analysis?: string
  difficulty: string
}

/**
 * 更新练习题请求
 */
export interface ExerciseQuestionUpdateRequest {
  subjectId?: number
  title?: string
  content?: string
  questionType?: QuestionType
  options?: string[]
  answer?: string
  analysis?: string
  difficulty?: string
}

/**
 * 练习题查询参数
 */
export interface ExerciseQuestionQuery {
  current?: number
  size?: number
  keyword?: string
  subjectId?: number
  questionType?: QuestionType
  difficulty?: string
  status?: string
}

/**
 * 练习提交请求
 */
export interface ExerciseSubmitRequest {
  questionId: number
  userAnswer: string
}

/**
 * 练习提交结果
 */
export interface ExerciseSubmissionResult {
  id: number
  userId: number
  questionId: number
  questionTitle: string
  userAnswer: string
  correctAnswer: string
  isCorrect: boolean
  score: number
  analysis: string
  aiFeedback?: string
  submittedAt: string
}

/**
 * 做题统计
 */
export interface ExerciseStats {
  totalSubmissions: number
  correctCount: number
  incorrectCount: number
  correctRate: number
}

/**
 * ==================== 路由元信息 ====================
 */

/**
 * 路由元信息
 */
export interface RouteMetaCustom {
  title?: string
  requiresAuth?: boolean
  public?: boolean
  roles?: UserType[]
  layout?: 'frontend' | 'dashboard'
}
