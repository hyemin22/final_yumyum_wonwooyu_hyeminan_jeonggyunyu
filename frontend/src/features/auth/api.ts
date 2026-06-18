import { http } from '@/shared/services/http'
import type { AuthResponse } from '@/shared/types/api'

export interface EmailSignupBody {
  email: string
  password: string
  agree_terms: boolean
}

export interface EmailLoginBody {
  email: string
  password: string
}

export interface KakaoLoginBody {
  code: string
  redirect_uri: string
}

export const authService = {
  postEmailSignup: (body: EmailSignupBody) =>
    http.post<AuthResponse>('/auth/email/signup', body).then((r) => r.data),
  postEmailLogin: (body: EmailLoginBody) =>
    http.post<AuthResponse>('/auth/email/login', body).then((r) => r.data),
  postKakaoLogin: (body: KakaoLoginBody) =>
    http.post<AuthResponse>('/auth/kakao', body).then((r) => r.data),
  // 백엔드는 refresh 토큰을 폐기하고 204(본문 없음)를 반환한다 → void
  postLogout: (refresh: string) =>
    http.post<void>('/auth/logout', { refresh }).then(() => undefined),
}
