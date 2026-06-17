import { http } from '@/shared/services/http'

export const CHAT_CONTENT_MAX_LENGTH = 2000

export type ChatRole = 'user' | 'assistant'

export interface ChatMessage {
  role: ChatRole
  content: string
  created_at: string
}

export interface ChatSession {
  id: number
  recipe_id: number
  created_at: string
}

export interface ChatMessageListResponse {
  items: ChatMessage[]
  next_cursor: string | null
}

export interface SendMessageRequest {
  content: string
}

export type SendMessageResponse = ChatMessage

export const chatbotService = {
  getOrCreateSession: (recipeId: number) =>
    http.post<ChatSession>(`/recipes/${recipeId}/chat`).then((r) => r.data),

  getMessages: (sessionId: number, params?: { cursor?: string; limit?: number }) =>
    http
      .get<ChatMessageListResponse>(`/chat/sessions/${sessionId}/messages`, { params })
      .then((r) => r.data),

  sendMessage: (sessionId: number, content: string) =>
    http
      .post<SendMessageResponse>(`/chat/sessions/${sessionId}/messages`, { content })
      .then((r) => r.data),
}
