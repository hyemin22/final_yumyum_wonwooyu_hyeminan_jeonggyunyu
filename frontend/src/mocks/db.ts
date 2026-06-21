// In-memory user state for MSW handlers
export interface DbUser {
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
  /** 현재 비밀번호 — POST /auth/password/change 검증용(알려진 기본값) */
  password: string
}

const DEFAULT_USER: DbUser = {
  id: 1,
  nickname: null,
  avatar_url: null,
  height_cm: null,
  weight_kg: null,
  target_weight_kg: null,
  target_kcal: null,
  macro_carb_pct: null,
  macro_protein_pct: null,
  macro_fat_pct: null,
  is_onboarded: false,
  password: 'password123',
}

export let currentUser: DbUser = { ...DEFAULT_USER }

// ── 끼니 음식 항목 ─────────────────────────────────────────────────────────────
export interface DbItem {
  id: number
  food_id: number | null
  name: string
  grams: number
  kcal: number | null
  carb_g: number | null
  protein_g: number | null
  fat_g: number | null
  is_ai_estimated: boolean
}

// ── 식약처 음식 DB (검색용 시드) ──────────────────────────────────────────────
export interface DbFood {
  id: number
  name: string
  brand: string | null
  /** 100g(ml) 기준 영양값 */
  kcal: number | null
  carb_g: number | null
  protein_g: number | null
  fat_g: number | null
}

const foodsDb: DbFood[] = [
  { id: 1, name: '닭가슴살', brand: null, kcal: 110, carb_g: 0, protein_g: 23, fat_g: 1 },
  { id: 2, name: '현미밥', brand: null, kcal: 148, carb_g: 32, protein_g: 3, fat_g: 1 },
  { id: 3, name: '고구마', brand: null, kcal: 128, carb_g: 30, protein_g: 1, fat_g: 0 },
  { id: 4, name: '달걀', brand: null, kcal: 155, carb_g: 1, protein_g: 13, fat_g: 11 },
  { id: 5, name: '바나나', brand: null, kcal: 89, carb_g: 23, protein_g: 1, fat_g: 0 },
  { id: 6, name: '닭가슴살 슬라이스', brand: '하림', kcal: 105, carb_g: 1, protein_g: 22, fat_g: 1 },
  { id: 7, name: '통밀빵', brand: null, kcal: 265, carb_g: 49, protein_g: 9, fat_g: 4 },
]

// ── 끼니 분석 상태머신 (capture ASYNC 흐름 — POST /meals → status 폴링) ──────────
export interface DbMeal {
  id: number
  slot: string
  slot_label: string | null
  eaten_at: string
  status: string
  /** analyzing 동안 남은 폴링 횟수 — 0이 되면 done으로 전이 */
  pollsLeft: number
  items: DbItem[]
  /** 항목 ID 시퀀스 (생성마다 증가) */
  itemSeq: number
  /** 항목 합계 영양 — 항목 변경 후 recalcMealTotals()로 갱신 */
  kcal: number | null
  carb_g: number | null
  protein_g: number | null
  fat_g: number | null
}

let mealSeq = 100
let meals: Record<number, DbMeal> = {}

/**
 * 끼니 총량을 items 합계로 재계산한다(서버 권위 모사).
 * 모든 항목의 특정 필드가 null이면 총량도 null.
 */
function recalcMealTotals(meal: DbMeal): void {
  const fields = ['kcal', 'carb_g', 'protein_g', 'fat_g'] as const
  for (const f of fields) {
    const vals = meal.items.map((it) => it[f])
    meal[f] = vals.every((v) => v === null)
      ? null
      : vals.reduce<number>((acc, v) => acc + (v ?? 0), 0)
  }
}

export function createMeal(slot: string, slot_label: string | null, eaten_at: string): DbMeal {
  const id = ++mealSeq
  const initialItem: DbItem = {
    id: 1,
    food_id: null,
    name: '현미밥',
    grams: 210,
    kcal: 310,
    carb_g: 68,
    protein_g: 6,
    fat_g: 2,
    is_ai_estimated: true,
  }
  const meal: DbMeal = {
    id,
    slot,
    slot_label,
    eaten_at,
    status: 'analyzing',
    pollsLeft: 1,
    items: [initialItem],
    itemSeq: 1,
    kcal: null,
    carb_g: null,
    protein_g: null,
    fat_g: null,
  }
  recalcMealTotals(meal)
  meals[id] = meal
  return meal
}

export function getMealRecord(id: number): DbMeal | undefined {
  return meals[id]
}

/**
 * 날짜(YYYY-MM-DD)로 끼니 목록을 필터링해 반환한다.
 * eaten_at은 'YYYY-MM-DDTHH:MM:SS' 형식이므로 앞 10자를 비교한다.
 */
export function getMealsByDate(dateStr: string): DbMeal[] {
  return Object.values(meals).filter((m) => m.eaten_at.slice(0, 10) === dateStr)
}

/** 폴링마다 호출 — analyzing 잔여가 소진되면 done으로 전이하고 현재 status를 반환 */
export function tickMealStatus(id: number): string | null {
  const meal = meals[id]
  if (!meal) return null
  if (meal.status === 'analyzing') {
    if (meal.pollsLeft > 0) meal.pollsLeft -= 1
    else meal.status = 'done'
  }
  return meal.status
}

// ── items CRUD ─────────────────────────────────────────────────────────────────

/** 항목 추가 — food_id 있으면 food 기준 × (grams/100) 영양 계산, 없으면 null */
export function addMealItem(
  mealId: number,
  body: { food_id?: number; name: string; grams: number },
): DbItem | null {
  const meal = meals[mealId]
  if (!meal) return null
  const food = body.food_id ? foodsDb.find((f) => f.id === body.food_id) : undefined
  const r = body.grams / 100
  const item: DbItem = {
    id: ++meal.itemSeq,
    food_id: body.food_id ?? null,
    name: body.name,
    grams: body.grams,
    kcal: food?.kcal != null ? Math.round(food.kcal * r) : null,
    carb_g: food?.carb_g != null ? Math.round(food.carb_g * r * 10) / 10 : null,
    protein_g: food?.protein_g != null ? Math.round(food.protein_g * r * 10) / 10 : null,
    fat_g: food?.fat_g != null ? Math.round(food.fat_g * r * 10) / 10 : null,
    is_ai_estimated: false,
  }
  meal.items.push(item)
  recalcMealTotals(meal)
  return item
}

/**
 * 그램 수정 → food_id 항목은 영양 재계산, AI 항목(food_id null)은 스냅샷 유지(API.md).
 */
export function patchMealItem(mealId: number, itemId: number, grams: number): DbItem | null {
  const meal = meals[mealId]
  if (!meal) return null
  const item = meal.items.find((it) => it.id === itemId)
  if (!item) return null
  item.grams = grams
  if (item.food_id !== null) {
    const food = foodsDb.find((f) => f.id === item.food_id)
    if (food) {
      const r = grams / 100
      item.kcal = food.kcal != null ? Math.round(food.kcal * r) : null
      item.carb_g = food.carb_g != null ? Math.round(food.carb_g * r * 10) / 10 : null
      item.protein_g = food.protein_g != null ? Math.round(food.protein_g * r * 10) / 10 : null
      item.fat_g = food.fat_g != null ? Math.round(food.fat_g * r * 10) / 10 : null
    }
  }
  // AI 항목: grams만 갱신, 영양 스냅샷 유지
  recalcMealTotals(meal)
  return item
}

/** 항목 삭제 → 끼니 총량 자동 갱신 */
export function deleteMealItem(mealId: number, itemId: number): boolean {
  const meal = meals[mealId]
  if (!meal) return false
  const idx = meal.items.findIndex((it) => it.id === itemId)
  if (idx === -1) return false
  meal.items.splice(idx, 1)
  recalcMealTotals(meal)
  return true
}

// ── 음식 DB 검색 ───────────────────────────────────────────────────────────────

/**
 * 음식명/브랜드 부분일치 검색 + cursor 페이지네이션.
 * cursor는 마지막으로 받은 항목의 id(문자열).
 */
export function searchFoodsDb(
  q: string,
  cursor: string | null,
  limit: number,
): { items: DbFood[]; next_cursor: string | null } {
  const lq = q.toLowerCase()
  const matched = foodsDb.filter(
    (f) => f.name.toLowerCase().includes(lq) || (f.brand?.toLowerCase().includes(lq) ?? false),
  )
  let fromIdx = 0
  if (cursor) {
    const idx = matched.findIndex((f) => f.id === Number(cursor))
    // cursor가 현재 결과셋에 없으면 past-the-end로 처리(빈 결과 반환)
    // 실 서버도 stale cursor에 대해 빈 페이지를 반환하는 동작을 모사
    if (idx === -1) return { items: [], next_cursor: null }
    fromIdx = idx + 1
  }
  const page = matched.slice(fromIdx, fromIdx + limit)
  const hasMore = fromIdx + limit < matched.length
  const last = page[page.length - 1]
  return { items: page, next_cursor: hasMore && last ? String(last.id) : null }
}

// ── 챗봇 세션·메시지 (recipe AI 챗) ──────────────────────────────────────────────
export interface DbChatSession {
  id: number
  recipe_id: number
  created_at: string
}

export interface DbChatMessage {
  role: 'user' | 'assistant'
  content: string
  created_at: string
}

let chatSessionSeq = 0
// 단일 사용자 모킹 — 세션은 recipeId로만 식별
let chatSessions: Record<number, DbChatSession> = {}
// sessionId → 시간순(오래된→최신) 메시지 배열
let chatMessages: Record<number, DbChatMessage[]> = {}

/** 결정적 타임스탬프 — 메시지 인덱스로 분 단위 증가시켜 스냅샷 안정성 보장 */
function chatTimestamp(index: number): string {
  const mm = String(index % 60).padStart(2, '0')
  return `2026-06-10T13:${mm}:00`
}

/** cursor 인코딩/디코딩 — 메시지 인덱스의 불투명 base64 */
function encodeChatCursor(index: number): string {
  return btoa(String(index))
}
function decodeChatCursor(cursor: string): number | null {
  try {
    const n = Number(atob(cursor))
    return Number.isInteger(n) ? n : null
  } catch {
    return null
  }
}

/** recipeId로 세션을 조회하거나 없으면 생성한다(get-or-create). */
export function getOrCreateChatSession(recipeId: number): DbChatSession {
  const existing = chatSessions[recipeId]
  if (existing) return existing
  const session: DbChatSession = {
    id: ++chatSessionSeq,
    recipe_id: recipeId,
    created_at: '2026-06-10T13:00:00',
  }
  chatSessions[recipeId] = session
  chatMessages[session.id] = []
  return session
}

/**
 * 커서 기반 히스토리 페이지. cursor 없으면 최신 limit개(페이지 내 오래된→최신),
 * cursor 있으면 그 위치 직전(더 오래된) limit개를 반환한다(위로 스크롤).
 * next_cursor는 더 오래된 메시지가 남아 있으면 페이지 최선두 인덱스의 불투명 커서.
 */
export function getChatMessagesPage(
  sessionId: number,
  cursor?: string | null,
  limit = 20,
): { items: DbChatMessage[]; next_cursor: string | null } | null {
  const list = chatMessages[sessionId]
  if (!list) return null
  const clamped = Math.max(1, Math.min(100, limit))
  let end: number
  if (cursor) {
    const decoded = decodeChatCursor(cursor)
    // stale/invalid cursor → 빈 페이지(검색 페이지네이션과 동일한 정책)
    if (decoded === null) return { items: [], next_cursor: null }
    end = decoded
  } else {
    end = list.length
  }
  const start = Math.max(0, end - clamped)
  const items = list.slice(start, end)
  const next_cursor = start > 0 ? encodeChatCursor(start) : null
  return { items, next_cursor }
}

/**
 * 사용자 메시지를 추가한 뒤 결정적 어시스턴트 응답을 덧붙이고,
 * 어시스턴트 메시지 단건을 반환한다.
 */
export function addChatTurn(sessionId: number, content: string): DbChatMessage | null {
  const list = chatMessages[sessionId]
  if (!list) return null
  const userMsg: DbChatMessage = {
    role: 'user',
    content,
    created_at: chatTimestamp(list.length),
  }
  list.push(userMsg)
  const assistantMsg: DbChatMessage = {
    role: 'assistant',
    content: `(모의 응답) ${content}`,
    created_at: chatTimestamp(list.length),
  }
  list.push(assistantMsg)
  return assistantMsg
}

export function resetDb() {
  currentUser = { ...DEFAULT_USER }
  meals = {}
  mealSeq = 100
  chatSessions = {}
  chatMessages = {}
  chatSessionSeq = 0
}
