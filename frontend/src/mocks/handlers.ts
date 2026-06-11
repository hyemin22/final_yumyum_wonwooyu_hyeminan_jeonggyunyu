/**
 * MSW handlers for /me/* onboarding + /auth/token/refresh endpoints.
 *
 * Goal preview formula (to document for backend alignment):
 *   BMR (Mifflin-St Jeor female/avg): 10 * weight_kg + 6.25 * height_cm - 5 * 30
 *   TDEE = BMR * 1.4 (light activity)
 *   daily deficit = (target_weight_kg - weight_kg) * 7700 / 30  (negative = cut)
 *   target_kcal = clamp(round(TDEE + deficit), 800, 5000)
 *   default macro ratio: carb 50 / protein 25 / fat 25
 *   macro_g: carb = target_kcal * 0.50 / 4, protein = / 4, fat = / 9
 */
import { http, HttpResponse } from 'msw'
import { currentUser } from './db'
import type { DbUser } from './db'

const BASE = import.meta.env.VITE_API_BASE_URL

function problemDetail(code: string, detail: string, status = 422) {
  return HttpResponse.json({ code, detail }, { status })
}

function validateNickname(nickname: unknown): string | null {
  if (typeof nickname !== 'string') return null
  const trimmed = nickname.trim()
  if (trimmed.length < 2 || trimmed.length > 16) return 'nickname은 2~16자여야 합니다.'
  return null
}

function calcPreview(height_cm: number, weight_kg: number, target_weight_kg: number) {
  const bmr = 10 * weight_kg + 6.25 * height_cm - 5 * 30
  const tdee = bmr * 1.4
  const deficit = ((target_weight_kg - weight_kg) * 7700) / 30
  const target_kcal = Math.max(800, Math.min(5000, Math.round(tdee + deficit)))
  const macro_carb_pct = 50
  const macro_protein_pct = 25
  const macro_fat_pct = 25
  return {
    target_kcal,
    macro_carb_pct,
    macro_protein_pct,
    macro_fat_pct,
    macro_g: {
      carb: Math.round((target_kcal * 0.5) / 4),
      protein: Math.round((target_kcal * 0.25) / 4),
      fat: Math.round((target_kcal * 0.25) / 9),
    },
  }
}

export const handlers = [
  // 기본은 refresh 성공(회전 — 새 access·refresh 쌍 반환). 실패 등 변형은 테스트에서 server.use()로 오버라이드
  http.post(`${BASE}/auth/token/refresh`, async ({ request }) => {
    const body = (await request.json()) as { refresh?: string }
    if (typeof body?.refresh !== 'string' || body.refresh.length === 0) {
      return problemDetail('INVALID_REFRESH', 'refresh 토큰이 유효하지 않습니다.', 401)
    }
    return HttpResponse.json({ access: 'refreshed-access-token', refresh: 'rotated-refresh-token' })
  }),

  http.get(`${BASE}/me`, () => {
    return HttpResponse.json({ ...currentUser })
  }),

  http.patch(`${BASE}/me`, async ({ request }) => {
    const body = (await request.json()) as Partial<DbUser>
    if ('nickname' in body) {
      const err = validateNickname(body.nickname)
      if (err) return problemDetail('INVALID_NICKNAME', err)
      currentUser.nickname = (body.nickname as string).trim()
    }
    if ('avatar_url' in body) currentUser.avatar_url = body.avatar_url ?? null
    return HttpResponse.json({ ...currentUser })
  }),

  http.patch(`${BASE}/me/body`, async ({ request }) => {
    const body = (await request.json()) as Partial<DbUser>
    if (body.height_cm !== undefined) currentUser.height_cm = body.height_cm
    if (body.weight_kg !== undefined) currentUser.weight_kg = body.weight_kg
    if (body.target_weight_kg !== undefined) currentUser.target_weight_kg = body.target_weight_kg
    return HttpResponse.json({ ...currentUser })
  }),

  http.post(`${BASE}/me/goal/preview`, async ({ request }) => {
    const body = (await request.json()) as {
      height_cm: number
      weight_kg: number
      target_weight_kg: number
    }
    const preview = calcPreview(body.height_cm, body.weight_kg, body.target_weight_kg)
    return HttpResponse.json(preview)
  }),

  http.put(`${BASE}/me/goal`, async ({ request }) => {
    const body = (await request.json()) as Partial<DbUser>
    if (body.target_kcal !== undefined) currentUser.target_kcal = body.target_kcal
    if (body.macro_carb_pct !== undefined) currentUser.macro_carb_pct = body.macro_carb_pct
    if (body.macro_protein_pct !== undefined)
      currentUser.macro_protein_pct = body.macro_protein_pct
    if (body.macro_fat_pct !== undefined) currentUser.macro_fat_pct = body.macro_fat_pct
    return HttpResponse.json({ ...currentUser })
  }),

  // 실서버(ResponseEntity<Void>)와 동일하게 204 No Content
  http.post(`${BASE}/me/onboarding/complete`, () => {
    currentUser.is_onboarded = true
    return new HttpResponse(null, { status: 204 })
  }),
]
