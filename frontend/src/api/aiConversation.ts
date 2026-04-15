import request from '@/utils/request'

export interface AiConversationVO {
  id: number
  title: string
  createdAt: string
  updatedAt: string
}

export interface AiMessageVO {
  id: number
  role: 'user' | 'assistant'
  content: string
  createdAt: string
}

// 获取会话列表
export const getConversations = () => {
  return request<AiConversationVO[]>({
    url: '/ai/conversations',
    method: 'get'
  })
}

// 创建新会话
export const createConversation = (title?: string) => {
  return request<number>({
    url: '/ai/conversations',
    method: 'post',
    data: { title }
  })
}

// 获取会话消息列表
export const getMessages = (conversationId: number) => {
  return request<AiMessageVO[]>({
    url: `/ai/conversations/${conversationId}/messages`,
    method: 'get'
  })
}

// 删除会话
export const deleteConversation = (conversationId: number) => {
  return request<string>({
    url: `/ai/conversations/${conversationId}`,
    method: 'delete'
  })
}

// 修改会话标题
export const updateConversationTitle = (conversationId: number, title: string) => {
  return request<string>({
    url: `/ai/conversations/${conversationId}/title`,
    method: 'put',
    data: { title }
  })
}
