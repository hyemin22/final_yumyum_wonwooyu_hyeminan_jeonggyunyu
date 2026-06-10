import { http } from '@/shared/services/http'
import type { AuthResponse } from '@/shared/types/api'

export interface EmailSignupBody {
  email: string
  password: string
  agree_terms: boolean
}

export const authService = {
  postEmailSignup: (body: EmailSignupBody) =>
    http.post<AuthResponse>('/auth/email/signup', body).then((r) => r.data),
}
