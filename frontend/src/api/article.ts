import request from '@/utils/request'
import type {
  ApiResponse,
  PageResponse,
  Article,
  ArticleDetail,
  ArticleQuery,
  ArticleCreateRequest,
  ArticleUpdateRequest,
  ArticleStats,
  TagVO,
  TagSearchRequest,
  ArticleStatus
} from '@/types'

/**
 * 文章API
 */
export const articleApi = {
  // ==================== 核心CRUD接口 ====================

  /**
   * 分页查询文章
   * @param query 查询参数
   */
  getArticles(query: ArticleQuery): Promise<ApiResponse<PageResponse<Article>>> {
    return request({
      url: '/articles/page',
      method: 'POST',
      data: query
    })
  },

  /**
   * 获取热门文章
   * @param limit 返回数量限制，默认10
   */
  getHotArticles(limit: number = 10): Promise<ApiResponse<Article[]>> {
    return request({
      url: '/articles/hot',
      method: 'GET',
      params: { limit }
    })
  },

  /**
   * 获取文章详情
   * @param id 文章ID
   */
  getArticleDetail(id: number): Promise<ApiResponse<ArticleDetail>> {
    return request({
      url: `/articles/${id}`,
      method: 'GET'
    })
  },

  /**
   * 创建文章
   * @param data 文章信息
   */
  createArticle(data: ArticleCreateRequest): Promise<ApiResponse<number>> {
    return request({
      url: '/articles',
      method: 'POST',
      data
    })
  },

  /**
   * 更新文章
   * @param id 文章ID
   * @param data 文章信息
   */
  updateArticle(id: number, data: ArticleUpdateRequest): Promise<ApiResponse<void>> {
    return request({
      url: `/articles/${id}`,
      method: 'PUT',
      data
    })
  },

  /**
   * 删除文章
   * @param id 文章ID
   */
  deleteArticle(id: number): Promise<ApiResponse<void>> {
    return request({
      url: `/articles/${id}`,
      method: 'DELETE'
    })
  },

  /**
   * 批量删除文章
   * @param ids 文章ID数组
   */
  batchDeleteArticles(ids: number[]): Promise<ApiResponse<void>> {
    return request({
      url: '/articles/batch',
      method: 'DELETE',
      data: ids
    })
  },

  // ==================== 搜索与推荐 ====================

  /**
   * 搜索文章
   * @param keyword 搜索关键词
   * @param current 当前页码，默认1
   * @param size 每页数量，默认10
   */
  searchArticles(keyword: string, current: number = 1, size: number = 10): Promise<ApiResponse<PageResponse<Article>>> {
    return request({
      url: '/articles/search',
      method: 'GET',
      params: { keyword, current, size }
    })
  },

  /**
   * 获取文章推荐
   * @param articleId 当前文章ID
   * @param limit 返回数量限制，默认5
   */
  getArticleRecommend(articleId: number, limit: number = 5): Promise<ApiResponse<Article[]>> {
    return request({
      url: `/articles/${articleId}/recommend`,
      method: 'GET',
      params: { limit }
    })
  },

  /**
   * 增加浏览量
   * @param id 文章ID
   */
  incrementViewCount(id: number): Promise<ApiResponse<void>> {
    return request({
      url: `/articles/${id}/view`,
      method: 'POST'
    })
  },

  // ==================== 状态管理 ====================

  /**
   * 更新文章状态
   * @param id 文章ID
   * @param status 新状态
   */
  updateArticleStatus(id: number, status: ArticleStatus): Promise<ApiResponse<void>> {
    return request({
      url: `/articles/${id}/status`,
      method: 'PUT',
      params: { status }
    })
  },

  /**
   * 发布文章
   * @param id 文章ID
   */
  publishArticle(id: number): Promise<ApiResponse<void>> {
    return request({
      url: `/articles/${id}/publish`,
      method: 'POST'
    })
  },

  /**
   * 下架文章
   * @param id 文章ID
   */
  offlineArticle(id: number): Promise<ApiResponse<void>> {
    return request({
      url: `/articles/${id}/offline`,
      method: 'POST'
    })
  },

  // ==================== 统计功能 ====================

  /**
   * 获取文章统计信息
   */
  getArticleStats(): Promise<ApiResponse<ArticleStats[]>> {
    return request({
      url: '/articles/stats',
      method: 'GET'
    })
  },

  /**
   * 获取指定用户的文章数量
   * @param authorId 用户ID
   */
  getUserArticleCount(authorId: number): Promise<ApiResponse<number>> {
    return request({
      url: '/articles/count',
      method: 'GET',
      params: { authorId }
    })
  },

  /**
   * 获取当前用户的文章数量
   */
  getMyArticleCount(): Promise<ApiResponse<number>> {
    return request({
      url: '/articles/my-count',
      method: 'GET'
    })
  },

  /**
   * 获取当前用户的文章列表
   * @param current 当前页码，默认1
   * @param size 每页数量，默认10
   * @param status 文章状态筛选
   */
  getMyArticles(current: number = 1, size: number = 10, status?: ArticleStatus): Promise<ApiResponse<PageResponse<Article>>> {
    return request({
      url: '/articles/my-articles',
      method: 'GET',
      params: { current, size, status }
    })
  },

  // ==================== 标签功能 ====================

  /**
   * 搜索标签
   * @param data 搜索参数
   */
  searchTags(data: TagSearchRequest): Promise<ApiResponse<TagVO[]>> {
    return request({
      url: '/articles/tags/search',
      method: 'POST',
      data
    })
  },

  /**
   * 获取热门标签
   * @param limit 返回数量限制，默认10
   */
  getHotTags(limit: number = 10): Promise<ApiResponse<TagVO[]>> {
    return request({
      url: '/articles/tags/hot',
      method: 'GET',
      params: { limit }
    })
  },

  /**
   * 获取文章标签
   * @param articleId 文章ID
   */
  getArticleTags(articleId: number): Promise<ApiResponse<string[]>> {
    return request({
      url: `/articles/${articleId}/tags`,
      method: 'GET'
    })
  },

  // ==================== 管理员接口 ====================

  /**
   * 清理文章缓存
   * @param id 文章ID
   */
  clearArticleCache(id: number): Promise<ApiResponse<void>> {
    return request({
      url: `/articles/${id}/clear-cache`,
      method: 'POST'
    })
  },

  /**
   * 清理所有文章缓存
   */
  clearAllCache(): Promise<ApiResponse<void>> {
    return request({
      url: '/articles/clear-all-cache',
      method: 'POST'
    })
  },

  /**
   * 同步浏览量
   */
  syncViewCount(): Promise<ApiResponse<void>> {
    return request({
      url: '/articles/sync-view-count',
      method: 'POST'
    })
  }
}
