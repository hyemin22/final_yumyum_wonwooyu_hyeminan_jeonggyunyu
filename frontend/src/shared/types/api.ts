export interface Me {
  id: number
  nickname: string | null
  avatar_url: string | null
  height_cm: number | null
  weight_kg: number | null
  target_weight_kg: number | null
  target_kcal: number | null
  macro_carb_pct: number | null
  macro_protein_pct: number | null
  macro_fat_pct: number | null
  is_onboarded: boolean
}

export interface GoalPreview {
  target_kcal: number
  macro_carb_pct: number
  macro_protein_pct: number
  macro_fat_pct: number
  macro_g: { carb: number; protein: number; fat: number }
}

export interface ProblemDetail {
  code: string
  detail: string
}

export interface AuthResponse {
  access: string
  refresh: string
  is_onboarded: boolean
}

export interface PatchMeBody {
  nickname?: string
  avatar_url?: string
}

/** POST /me/avatar 응답 — 서버가 S3 키 저장 후 60분짜리 표시용 presigned URL을 반환 */
export interface AvatarResponse {
  url: string
}

export interface PatchBodyBody {
  height_cm?: number
  weight_kg?: number
  target_weight_kg?: number
}

export interface GoalPreviewRequest {
  height_cm: number
  weight_kg: number
  target_weight_kg: number
}

export interface PutGoalBody {
  target_kcal: number
  macro_carb_pct: number
  macro_protein_pct: number
  macro_fat_pct: number
}

export interface PasswordForgotBody {
  email: string
}

export interface PasswordResetBody {
  reset_token: string
  new_password: string
}
