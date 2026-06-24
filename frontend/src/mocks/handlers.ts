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
import {
  currentUser,
  createMeal,
  getMealRecord,
  getMealsByDate,
  getRecentDoneMeals,
  tickMealStatus,
  addMealItem,
  patchMealItem,
  deleteMealItem,
  searchFoodsDb,
  getOrCreateChatSession,
  getChatMessagesPage,
  addChatTurn,
  createImportDraft,
  tickImportStatus,
  getRecipeDraftDetail,
  listDrafts,
  hasActiveDraftWithUrl,
  updateDraftMeta,
  updateDraftNutrition,
  replaceDraftIngredients,
  replaceDraftSteps,
  publishDraft,
  buildMonthlySummary,
  buildTopFoods,
  buildMealTimes,
} from './db'
import type { DbUser } from './db'

const BASE = import.meta.env.VITE_API_BASE_URL

/** baseline reset 핸들러가 204를 돌려주는 유일한 mock 토큰 — 그 외 토큰은 INVALID_RESET_TOKEN */
const VALID_RESET_TOKEN = 'valid-reset-token'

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

const recommendationRecipes = [
  {
    id: 901,
    title: '닭가슴살 두부 샐러드',
    thumbnail_url: null,
    source: 'youtube',
    duration_sec: 510,
    cook_minutes: 15,
    difficulty: 'easy',
    kcal: 420,
    save_count: 128,
    tags: ['고단백', '저탄수', '간단'],
    created_at: '2026-06-18T08:00:00',
  },
  {
    id: 902,
    title: '연어 아보카도 덮밥',
    thumbnail_url: null,
    source: 'youtube',
    duration_sec: 720,
    cook_minutes: 20,
    difficulty: 'medium',
    kcal: 560,
    save_count: 214,
    tags: ['고단백', '한그릇'],
    created_at: '2026-06-17T08:00:00',
  },
  {
    id: 903,
    title: '시금치 계란 프리타타',
    thumbnail_url: null,
    source: 'youtube',
    duration_sec: 600,
    cook_minutes: 25,
    difficulty: 'easy',
    kcal: 380,
    save_count: 97,
    tags: ['고단백', '비타민'],
    created_at: '2026-06-16T08:00:00',
  },
  {
    id: 904,
    title: '버섯 현미 리조또',
    thumbnail_url: null,
    source: 'youtube',
    duration_sec: 900,
    cook_minutes: 35,
    difficulty: 'medium',
    kcal: 510,
    save_count: 165,
    tags: ['고섬유', '한그릇'],
    created_at: '2026-06-15T08:00:00',
  },
  {
    id: 905,
    title: '콩고기 야채 월남쌈',
    thumbnail_url: null,
    source: 'youtube',
    duration_sec: 840,
    cook_minutes: 30,
    difficulty: 'hard',
    kcal: 450,
    save_count: 142,
    tags: ['고섬유', '저탄수'],
    created_at: '2026-06-14T08:00:00',
  },
  {
    id: 906,
    title: '구운 채소 렌틸 스프',
    thumbnail_url: null,
    source: 'youtube',
    duration_sec: 780,
    cook_minutes: 40,
    difficulty: 'hard',
    kcal: 470,
    save_count: 88,
    tags: ['고섬유', '비타민'],
    created_at: '2026-06-13T08:00:00',
  },
  {
    id: 907,
    title: '두부면 바질 파스타',
    thumbnail_url: null,
    source: 'youtube',
    duration_sec: 660,
    cook_minutes: 20,
    difficulty: 'easy',
    kcal: 430,
    save_count: 176,
    tags: ['고단백', '간단'],
    created_at: '2026-06-12T08:00:00',
  },
  {
    id: 908,
    title: '밀푼유 베리 요거트 볼',
    thumbnail_url: null,
    source: 'youtube',
    duration_sec: 300,
    cook_minutes: 10,
    difficulty: 'easy',
    kcal: 330,
    save_count: 231,
    tags: ['고섬유', '간단'],
    created_at: '2026-06-11T08:00:00',
  },
]

// 내 영상 목록(GET /me/recipes) 시드 — 레시피 항목 + import status (API.md §8).
// status: live(게시) 다수 + processing(분석중) + failed(실패) 섞어 카드 배지 상태 재현.
// 분석중/실패 항목은 메타(kcal·분·난이도) 미확정이라 null.
const myVideoRecipes = [
  {
    id: 801,
    title: '닭가슴살 데리야끼 덮밥',
    thumbnail_url: null,
    source: 'youtube',
    duration_sec: 272,
    cook_minutes: 15,
    difficulty: 'easy',
    kcal: 480,
    save_count: 142,
    tags: ['한식', '고단백', '15분요리'],
    created_at: '2026-06-20T08:00:00',
    status: 'live',
  },
  {
    id: 802,
    title: '오늘 점심 비빔밥',
    thumbnail_url: null,
    source: 'youtube',
    duration_sec: 42,
    cook_minutes: 10,
    difficulty: 'easy',
    kcal: 650,
    save_count: 38,
    tags: ['한식', '한그릇'],
    created_at: '2026-06-19T20:00:00',
    status: 'live',
  },
  {
    id: 803,
    title: '에어프라이어 두부 스테이크',
    thumbnail_url: null,
    source: 'youtube',
    duration_sec: 372,
    cook_minutes: null,
    difficulty: null,
    kcal: null,
    save_count: 0,
    tags: [],
    created_at: '2026-06-19T09:00:00',
    status: 'processing',
  },
  {
    id: 804,
    title: '간장계란밥 초간단 버전',
    thumbnail_url: null,
    source: 'youtube',
    duration_sec: 188,
    cook_minutes: 5,
    difficulty: 'easy',
    kcal: 420,
    save_count: 77,
    tags: ['한식', '간단'],
    created_at: '2026-06-18T08:00:00',
    status: 'live',
  },
  {
    id: 805,
    title: '버터 갈릭 새우 파스타',
    thumbnail_url: null,
    source: 'youtube',
    duration_sec: 540,
    cook_minutes: 20,
    difficulty: 'medium',
    kcal: 720,
    save_count: 203,
    tags: ['양식', '파스타'],
    created_at: '2026-06-17T08:00:00',
    status: 'live',
  },
  {
    id: 806,
    title: '매운 닭볶음탕',
    thumbnail_url: null,
    source: 'youtube',
    duration_sec: 880,
    cook_minutes: 40,
    difficulty: 'hard',
    kcal: 610,
    save_count: 154,
    tags: ['한식', '매운맛'],
    created_at: '2026-06-16T08:00:00',
    status: 'live',
  },
  {
    id: 807,
    title: '브이로그용 디저트 모음',
    thumbnail_url: null,
    source: 'youtube',
    duration_sec: 95,
    cook_minutes: null,
    difficulty: null,
    kcal: null,
    save_count: 0,
    tags: [],
    created_at: '2026-06-15T08:00:00',
    status: 'failed',
  },
  {
    id: 808,
    title: '저속노화 그릭요거트 볼',
    thumbnail_url: null,
    source: 'youtube',
    duration_sec: 210,
    cook_minutes: 8,
    difficulty: 'easy',
    kcal: 290,
    save_count: 119,
    tags: ['건강식', '간단'],
    created_at: '2026-06-14T08:00:00',
    status: 'live',
  },
]

export const handlers = [
  // 기본은 refresh 성공(회전 — 새 access·refresh 쌍 반환). 실패 등 변형은 테스트에서 server.use()로 오버라이드
  http.post(`${BASE}/auth/token/refresh`, async ({ request }) => {
    const body = (await request.json()) as { refresh?: string }
    if (typeof body?.refresh !== 'string' || body.refresh.length === 0) {
      return problemDetail('INVALID_REFRESH', 'refresh 토큰이 유효하지 않습니다.', 401)
    }
    return HttpResponse.json({ access: 'refreshed-access-token', refresh: 'rotated-refresh-token' })
  }),

  // 비밀번호 찾기 — 이메일 미존재도 204(열거 방지 계약). 변형은 테스트에서 server.use()로 오버라이드
  http.post(`${BASE}/auth/password/forgot`, async ({ request }) => {
    const body = (await request.json()) as { email?: string }
    if (typeof body?.email !== 'string' || body.email.trim().length === 0) {
      return problemDetail('INVALID_INPUT', 'email은 필수입니다.', 400)
    }
    return new HttpResponse(null, { status: 204 })
  }),

  // 비밀번호 재설정 — 알려진 토큰 + new_password 길이≥8이면 204, 그 외엔 INVALID_RESET_TOKEN(400)
  http.post(`${BASE}/auth/password/reset`, async ({ request }) => {
    const body = (await request.json()) as { reset_token?: string; new_password?: string }
    const tokenValid = body?.reset_token === VALID_RESET_TOKEN
    const passwordValid = typeof body?.new_password === 'string' && body.new_password.length >= 8
    if (!tokenValid || !passwordValid) {
      return problemDetail('INVALID_RESET_TOKEN', '재설정 토큰이 유효하지 않습니다.', 400)
    }
    return new HttpResponse(null, { status: 204 })
  }),

  http.get(`${BASE}/me`, () => {
    return HttpResponse.json({ ...currentUser })
  }),

  // GET /me/summary — 연속 기록 + 카운트. 테스트에서 server.use()로 오버라이드 가능.
  http.get(`${BASE}/me/summary`, () => {
    return HttpResponse.json({
      streak_days: 0,
      photo_count: 0,
      video_count: 0,
      saved_count: 0,
      story_count: 0,
    })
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
    if (body.macro_protein_pct !== undefined) currentUser.macro_protein_pct = body.macro_protein_pct
    if (body.macro_fat_pct !== undefined) currentUser.macro_fat_pct = body.macro_fat_pct
    return HttpResponse.json({ ...currentUser })
  }),

  http.get(`${BASE}/recommendations/keywords`, () => {
    // 실 BE(RecommendationKeywordsResponse)는 balance 미반환 — 프로토타입 정합용 선반영(백엔드 후속).
    return HttpResponse.json({
      keywords: ['고단백', '저염식'],
      insight: '오늘 기록은 탄수화물에 비해 단백질과 식이섬유가 조금 부족해요.',
      balance: [
        { label: '단백질', percent: 62, status: '부족' },
        { label: '식이섬유', percent: 78, status: '보통' },
        { label: '오메가-3', percent: 40, status: '부족' },
        { label: '비타민D', percent: 110, status: '충분' },
      ],
      generated_at: '2026-06-19T09:00:00',
    })
  }),

  // GET /insights — 일·주·월 AI 영양 인사이트 (#34)
  http.get(`${BASE}/insights`, () => {
    return HttpResponse.json({
      daily: '오늘 단백질 섭취가 목표의 82%입니다. 저녁 한 끼로 채워보세요.',
      weekly: '이번 주 전반적으로 지방 섭취가 다소 높습니다.',
      monthly: '이번 달 식단 균형이 꾸준히 향상되고 있습니다.',
      generated_at: '2026-06-24T09:00:00',
    })
  }),

  http.get(`${BASE}/recommendations`, ({ request }) => {
    const url = new URL(request.url)
    const cursor = Number(url.searchParams.get('cursor') ?? 0)
    const maxMinutes = Number(url.searchParams.get('max_minutes') ?? 0)
    const difficulty = url.searchParams.get('difficulty')
    // 실 BE는 sort 미수용(딥딧/인기순 고정) — 프로토타입 정합용 선반영(백엔드 후속).
    const sort = url.searchParams.get('sort') ?? 'latest'
    const available = recommendationRecipes
      .filter(
        (recipe) =>
          (!maxMinutes || recipe.cook_minutes <= maxMinutes) &&
          (!difficulty || recipe.difficulty === difficulty),
      )
      .sort((a, b) => {
        if (sort === 'popular') return b.save_count - a.save_count
        if (sort === 'shortest') return a.cook_minutes - b.cook_minutes
        return b.created_at.localeCompare(a.created_at)
      })
    const items = available.slice(cursor, cursor + 4)
    const nextCursor =
      cursor + items.length < available.length ? String(cursor + items.length) : null
    return HttpResponse.json({ items, next_cursor: nextCursor })
  }),

  // 내 영상 목록 (GET /me/recipes?cursor=&limit=) — BE 미구현, API.md §8 스펙 기준 모킹.
  // recommendations 핸들러와 동일한 cursor 슬라이스. 가져온 드래프트(최신)를 시드 앞에 붙여
  // import → 폴링 → 게시 후 목록 반영까지 데모가 이어지게 한다.
  http.get(`${BASE}/me/recipes`, ({ request }) => {
    const url = new URL(request.url)
    const cursor = Number(url.searchParams.get('cursor') ?? 0)
    const limit = Number(url.searchParams.get('limit') ?? 6)
    const all = [...listDrafts(), ...myVideoRecipes]
    const items = all.slice(cursor, cursor + limit)
    const nextCursor = cursor + items.length < all.length ? String(cursor + items.length) : null
    return HttpResponse.json({ items, next_cursor: nextCursor })
  }),

  // ── 영상 가져오기(import) ASYNC + 편집 + 게시 (#23, API.md §8) ────────────────
  // 실 BE(MyRecipeController·RecipeController publish)는 존재하나 추출 파이프라인이
  // dev에선 미동작 → 결정적으로 모킹. draft id(9000+)만 가로채고 그 외는 통과(실 BE).
  http.post(`${BASE}/my-recipes/import`, async ({ request }) => {
    const body = (await request.json()) as { source?: string; source_url?: string }
    if (body?.source !== 'youtube') {
      return problemDetail('INVALID_INPUT', '지원하지 않는 소스예요(youtube만 가능).', 400)
    }
    if (typeof body?.source_url !== 'string' || body.source_url.trim() === '') {
      return problemDetail('INVALID_INPUT', 'source_url은 필수입니다.', 400)
    }
    // 동일 URL 이 진행/완료(비-failed) draft 로 이미 있으면 409
    if (hasActiveDraftWithUrl(body.source_url.trim())) {
      return problemDetail('RECIPE_URL_DUPLICATE', '이미 등록한 영상입니다.', 409)
    }
    const draft = createImportDraft(body.source_url.trim())
    return HttpResponse.json({ recipe_id: draft.id, status: draft.status })
  }),

  http.get(`${BASE}/my-recipes/:id/status`, ({ params }) => {
    const res = tickImportStatus(Number(params.id))
    if (!res) return problemDetail('NOT_FOUND', '영상을 찾을 수 없습니다.', 404)
    return HttpResponse.json(res)
  }),

  // 상세 — draft 만 응답하고 그 외 id 는 통과(실 BE / 테스트의 server.use).
  http.get(`${BASE}/recipes/:id`, ({ params }) => {
    const id = Number(params.id)
    if (!Number.isInteger(id)) return // /recipes/search 등은 통과
    const detail = getRecipeDraftDetail(id)
    if (!detail) return
    return HttpResponse.json(detail)
  }),

  http.patch(`${BASE}/recipes/:id`, async ({ params, request }) => {
    const body = (await request.json()) as { title?: string; tags?: string[] }
    if (!updateDraftMeta(Number(params.id), body)) return
    return new HttpResponse(null, { status: 204 })
  }),

  http.patch(`${BASE}/recipes/:id/nutrition`, async ({ params, request }) => {
    const body = (await request.json()) as {
      kcal: number | null
      carb_g: number | null
      protein_g: number | null
      fat_g: number | null
    }
    if (!updateDraftNutrition(Number(params.id), body)) return
    return new HttpResponse(null, { status: 204 })
  }),

  http.put(`${BASE}/recipes/:id/ingredients`, async ({ params, request }) => {
    const body = (await request.json()) as {
      items: { name: string; amount?: number | null; unit?: string | null }[]
    }
    if (!replaceDraftIngredients(Number(params.id), body.items ?? [])) return
    return new HttpResponse(null, { status: 204 })
  }),

  http.put(`${BASE}/recipes/:id/steps`, async ({ params, request }) => {
    const body = (await request.json()) as { items: { text: string }[] }
    if (!replaceDraftSteps(Number(params.id), body.items ?? [])) return
    return new HttpResponse(null, { status: 204 })
  }),

  http.post(`${BASE}/recipes/:id/publish`, ({ params }) => {
    const res = publishDraft(Number(params.id))
    if (res === null) return // 비-draft 통과
    if (res === 'not_publishable') {
      return problemDetail(
        'RECIPE_NOT_PUBLISHABLE',
        '검토 완료(review) 상태에서만 공개할 수 있어요.',
        409,
      )
    }
    return new HttpResponse(null, { status: 204 })
  }),

  http.delete(`${BASE}/me`, () => {
    return new HttpResponse(null, { status: 204 })
  }),

  // 실서버(ResponseEntity<Void>)와 동일하게 204 No Content
  http.post(`${BASE}/me/onboarding/complete`, () => {
    currentUser.is_onboarded = true
    return new HttpResponse(null, { status: 204 })
  }),

  // 로그인 상태 비밀번호 변경 (#15). Bearer 검증은 인터셉터에 위임(다른 보호 핸들러와 동일).
  http.post(`${BASE}/auth/password/change`, async ({ request }) => {
    const body = (await request.json()) as {
      current_password?: unknown
      new_password?: unknown
    }
    // 현재 비번 불일치는 422(401 아님) — 401은 전역 인터셉터가 세션 만료로 보고 refresh/logout을 탄다.
    if (body.current_password !== currentUser.password) {
      return problemDetail('INVALID_PASSWORD', '현재 비밀번호가 일치하지 않습니다.', 422)
    }
    if (typeof body.new_password !== 'string' || body.new_password.length < 8) {
      return problemDetail('INVALID_NEW_PASSWORD', '비밀번호는 8자 이상이어야 합니다.', 422)
    }
    currentUser.password = body.new_password
    return new HttpResponse(null, { status: 204 })
  }),

  // ── capture ASYNC 흐름 — 실서버는 ResponseEntity.ok = 200(202 아님) ──────────
  http.post(`${BASE}/meals`, async ({ request }) => {
    let slot = 'lunch'
    let eatenAt = '2026-06-10T12:30:00'
    let slotLabel: string | null = null
    try {
      const form = await request.formData()
      const photo = form.get('photo')
      const s = form.get('slot')
      const e = form.get('eaten_at')
      if (!photo || typeof s !== 'string' || typeof e !== 'string') {
        return problemDetail('INVALID_INPUT', '필수 항목(photo·slot·eaten_at)이 누락됐습니다.')
      }
      slot = s
      eatenAt = e
      const sl = form.get('slot_label')
      slotLabel = typeof sl === 'string' ? sl : null
    } catch {
      // jsdom File ↔ undici multipart 파서 비호환 — 테스트 환경에선 본문 검증을 생략한다.
    }
    const meal = createMeal(slot, slotLabel, eatenAt)
    return HttpResponse.json({ meal_id: meal.id, status: meal.status })
  }),

  // ── 하루치 끼니 목록 (GET /meals?date=YYYY-MM-DD) ───────────────────────────
  http.get(`${BASE}/meals`, ({ request }) => {
    const url = new URL(request.url)
    const date = url.searchParams.get('date')
    if (!date) return problemDetail('INVALID_INPUT', 'date 쿼리 파라미터가 필요합니다.', 400)
    // BE와 동일하게 done 상태만 반환한다(이슈 #29 버그 #1).
    const list = getMealsByDate(date).filter((meal) => meal.status === 'done')
    return HttpResponse.json(
      list.map((meal) => ({
        id: meal.id,
        slot: meal.slot,
        slot_label: meal.slot_label,
        photo_url: 'https://example.test/meal.jpg',
        status: meal.status,
        eaten_at: meal.eaten_at,
        kcal: meal.kcal,
        carb_g: meal.carb_g,
        protein_g: meal.protein_g,
        fat_g: meal.fat_g,
      })),
    )
  }),

  // ── 최근 등록한 끼니 (GET /me/photos?limit=) ────────────────────────────────
  // 분석완료·사진 있는 끼니 최신순. mock db에 등록된 done 끼니를 limit개 반환한다.
  http.get(`${BASE}/me/photos`, ({ request }) => {
    const url = new URL(request.url)
    const limit = Math.min(Math.max(Number(url.searchParams.get('limit') ?? 20), 1), 100)
    const items = getRecentDoneMeals()
      .slice(0, limit)
      .map((meal) => ({
        id: meal.id,
        slot: meal.slot,
        slot_label: meal.slot_label,
        photo_url: 'https://example.test/meal.jpg',
        status: meal.status,
        eaten_at: meal.eaten_at,
        kcal: meal.kcal,
        carb_g: meal.carb_g,
        protein_g: meal.protein_g,
        fat_g: meal.fat_g,
      }))
    return HttpResponse.json({ items, next_cursor: null })
  }),

  http.get(`${BASE}/meals/:mealId/status`, ({ params }) => {
    const status = tickMealStatus(Number(params.mealId))
    if (status === null) return problemDetail('NOT_FOUND', '끼니를 찾을 수 없습니다.', 404)
    return HttpResponse.json({ status })
  }),

  http.get(`${BASE}/meals/:mealId`, ({ params }) => {
    const meal = getMealRecord(Number(params.mealId))
    if (!meal) return problemDetail('NOT_FOUND', '끼니를 찾을 수 없습니다.', 404)
    return HttpResponse.json({
      id: meal.id,
      slot: meal.slot,
      slot_label: meal.slot_label,
      photo_url: 'https://example.test/meal.jpg',
      status: meal.status,
      eaten_at: meal.eaten_at,
      kcal: meal.kcal,
      carb_g: meal.carb_g,
      protein_g: meal.protein_g,
      fat_g: meal.fat_g,
      items: meal.items.map((it) => ({
        id: it.id,
        food_id: it.food_id,
        name: it.name,
        grams: it.grams,
        kcal: it.kcal,
        carb_g: it.carb_g,
        protein_g: it.protein_g,
        fat_g: it.fat_g,
        is_ai_estimated: it.is_ai_estimated,
      })),
    })
  }),

  // ── items CRUD ─────────────────────────────────────────────────────────────
  // 소유권(403) 검증: MSW db에 user_id 없어 생략. 실 서버 403은 클라이언트
  // catch-all(rollback + 오류 메시지)로 처리되므로 행동은 보장된다.
  http.post(`${BASE}/meals/:mealId/items`, async ({ params, request }) => {
    const mealId = Number(params.mealId)
    if (!getMealRecord(mealId)) return problemDetail('NOT_FOUND', '끼니를 찾을 수 없습니다.', 404)
    const body = (await request.json()) as { food_id?: number; name: string; grams: number }
    const item = addMealItem(mealId, body)
    if (!item) return problemDetail('NOT_FOUND', '끼니를 찾을 수 없습니다.', 404)
    return HttpResponse.json(
      {
        id: item.id,
        food_id: item.food_id,
        name: item.name,
        grams: item.grams,
        kcal: item.kcal,
        carb_g: item.carb_g,
        protein_g: item.protein_g,
        fat_g: item.fat_g,
        is_ai_estimated: item.is_ai_estimated,
      },
      { status: 201 },
    )
  }),

  http.patch(`${BASE}/meals/:mealId/items/:itemId`, async ({ params, request }) => {
    const mealId = Number(params.mealId)
    const itemId = Number(params.itemId)
    const body = (await request.json()) as { grams: number }
    const item = patchMealItem(mealId, itemId, body.grams)
    if (!item) return problemDetail('NOT_FOUND', '항목을 찾을 수 없습니다.', 404)
    return HttpResponse.json({
      id: item.id,
      food_id: item.food_id,
      name: item.name,
      grams: item.grams,
      kcal: item.kcal,
      carb_g: item.carb_g,
      protein_g: item.protein_g,
      fat_g: item.fat_g,
      is_ai_estimated: item.is_ai_estimated,
    })
  }),

  http.delete(`${BASE}/meals/:mealId/items/:itemId`, ({ params }) => {
    const deleted = deleteMealItem(Number(params.mealId), Number(params.itemId))
    if (!deleted) return problemDetail('NOT_FOUND', '항목을 찾을 수 없습니다.', 404)
    return new HttpResponse(null, { status: 204 })
  }),

  // ── 음식 DB 검색 ─────────────────────────────────────────────────────────────
  http.get(`${BASE}/foods/search`, ({ request }) => {
    const url = new URL(request.url)
    const q = url.searchParams.get('q') ?? ''
    if (!q.trim()) return problemDetail('INVALID_Q', 'q는 필수이며 비어있으면 안 됩니다.', 400)
    const limit = Math.min(parseInt(url.searchParams.get('limit') ?? '20', 10), 50)
    return HttpResponse.json(searchFoodsDb(q, limit))
  }),

  // ── 레시피 AI 챗 ─────────────────────────────────────────────────────────────
  // 세션 get-or-create (단일 사용자 모킹 — recipeId로만 식별)
  http.post(`${BASE}/recipes/:id/chat`, ({ params }) => {
    const session = getOrCreateChatSession(Number(params.id))
    return HttpResponse.json({
      id: session.id,
      recipe_id: session.recipe_id,
      created_at: session.created_at,
    })
  }),

  // 커서 히스토리 (위로 스크롤 — 더 오래된 메시지 로드)
  http.get(`${BASE}/chat/sessions/:sid/messages`, ({ params, request }) => {
    const url = new URL(request.url)
    const cursor = url.searchParams.get('cursor')
    const limit = parseInt(url.searchParams.get('limit') ?? '20', 10)
    const page = getChatMessagesPage(Number(params.sid), cursor, limit)
    if (!page) return problemDetail('CHAT_SESSION_NOT_FOUND', '챗 세션을 찾을 수 없습니다.', 404)
    return HttpResponse.json(page)
  }),

  // 메시지 전송 → 어시스턴트 응답 단건 반환
  http.post(`${BASE}/chat/sessions/:sid/messages`, async ({ params, request }) => {
    const body = (await request.json()) as { content?: string }
    const content = typeof body?.content === 'string' ? body.content : ''
    if (content.trim().length === 0 || content.length > 2000) {
      return problemDetail('INVALID_INPUT', 'content는 1~2000자여야 합니다.', 400)
    }
    const reply = addChatTurn(Number(params.sid), content)
    if (!reply) return problemDetail('CHAT_SESSION_NOT_FOUND', '챗 세션을 찾을 수 없습니다.', 404)
    return HttpResponse.json(reply)
  }),

  // 월간 통계 3 API — GET /summaries/monthly, /stats/top-foods, /stats/meal-times
  http.get(`${BASE}/summaries/monthly`, ({ request }) => {
    const url = new URL(request.url)
    const year = Number(url.searchParams.get('year'))
    const month = Number(url.searchParams.get('month'))
    return HttpResponse.json(buildMonthlySummary(year, month))
  }),

  http.get(`${BASE}/stats/top-foods`, ({ request }) => {
    const url = new URL(request.url)
    const year = Number(url.searchParams.get('year'))
    const month = Number(url.searchParams.get('month'))
    return HttpResponse.json(buildTopFoods(year, month))
  }),

  http.get(`${BASE}/stats/meal-times`, ({ request }) => {
    const url = new URL(request.url)
    const year = Number(url.searchParams.get('year'))
    const month = Number(url.searchParams.get('month'))
    return HttpResponse.json(buildMealTimes(year, month))
  }),
]
