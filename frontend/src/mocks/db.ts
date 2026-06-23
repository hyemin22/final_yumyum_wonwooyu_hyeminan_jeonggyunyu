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

// ── 영상 가져오기(import) 드래프트 (ASYNC 흐름 — POST import → status 폴링 → review → publish) ──
// 영상 import BE(MyRecipeController·publish)는 실재하나, 추출 파이프라인이 dev에선 미동작 →
// 진행/완료/실패와 편집·게시까지 결정적으로 모킹한다(API.md §8).
export interface DbDraftIngredient {
  name: string
  amount: number | null
  unit: string | null
}

export interface DbRecipeDraft {
  id: number
  title: string
  source: string
  source_url: string
  thumbnail_url: string | null
  duration_sec: number | null
  cook_minutes: number | null
  difficulty: string | null
  save_count: number
  status: string // processing / review / live / failed
  stage: string | null // transcript / ai / null
  /** review 도달까지 남은 폴링 횟수 */
  pollsLeft: number
  /** 자막 없음/요리 영상 아님 시뮬 — url 에 fail/nocaption 포함 시 */
  failing: boolean
  kcal: number | null
  carb_g: number | null
  protein_g: number | null
  fat_g: number | null
  tags: string[]
  ingredients: DbDraftIngredient[]
  steps: string[]
  created_at: string
}

let draftSeq = 9000
let drafts: Record<number, DbRecipeDraft> = {}

/** 추출 성공 시 채워지는 더미 결과(캡처 정합: 닭가슴살 데리야끼 덮밥). */
function populateExtracted(d: DbRecipeDraft): void {
  d.title = '닭가슴살 데리야끼 덮밥'
  d.duration_sec = 272
  d.cook_minutes = 15
  d.difficulty = 'easy'
  d.kcal = 480
  d.carb_g = 52
  d.protein_g = 32
  d.fat_g = 14
  d.tags = ['한식', '고단백', '15분요리']
  d.ingredients = [
    { name: '닭가슴살', amount: 150, unit: 'g' },
    { name: '양파', amount: 0.5, unit: '개' },
    { name: '데리야끼 소스', amount: 3, unit: '큰술' },
    { name: '밥', amount: 1, unit: '공기' },
    { name: '쪽파', amount: null, unit: '약간' },
    { name: '통깨', amount: null, unit: '약간' },
  ]
  d.steps = [
    '닭가슴살을 한입 크기로 자른다',
    '팬에 기름을 두르고 노릇하게 굽는다',
    '데리야끼 소스를 넣고 졸인다',
    '밥 위에 올리고 쪽파, 통깨로 마무리',
  ]
}

export function createImportDraft(sourceUrl: string): DbRecipeDraft {
  const id = ++draftSeq
  const draft: DbRecipeDraft = {
    id,
    title: '가져오는 중인 영상',
    source: 'youtube',
    source_url: sourceUrl,
    thumbnail_url: null,
    duration_sec: null,
    cook_minutes: null,
    difficulty: null,
    save_count: 0,
    status: 'processing',
    stage: 'transcript',
    pollsLeft: 2,
    failing: /fail|nocaption/i.test(sourceUrl),
    kcal: null,
    carb_g: null,
    protein_g: null,
    fat_g: null,
    tags: [],
    ingredients: [],
    steps: [],
    created_at: '2026-06-22T09:41:00',
  }
  drafts[id] = draft
  return draft
}

/** 폴링마다 진행 — transcript → ai → review(추출 채움). failing 이면 failed. */
export function tickImportStatus(id: number): { status: string; stage?: string } | null {
  const d = drafts[id]
  if (!d) return null
  if (d.status === 'processing') {
    if (d.failing) {
      d.status = 'failed'
      d.stage = null
    } else if (d.pollsLeft > 0) {
      d.pollsLeft -= 1
      d.stage = d.pollsLeft === 1 ? 'transcript' : 'ai'
    } else {
      d.status = 'review'
      d.stage = null
      populateExtracted(d)
    }
  }
  return d.stage ? { status: d.status, stage: d.stage } : { status: d.status }
}

/** RecipeDetail 형태로 직렬화(편집 허브·풀스크린·상세 공용). is_owner=true. */
export function getRecipeDraftDetail(id: number) {
  const d = drafts[id]
  if (!d) return null
  return {
    id: d.id,
    title: d.title,
    source: d.source,
    source_url: d.source_url,
    thumbnail_url: d.thumbnail_url,
    duration_sec: d.duration_sec,
    cook_minutes: d.cook_minutes,
    difficulty: d.difficulty,
    save_count: d.save_count,
    status: d.status,
    nutrition: { kcal: d.kcal, carb_g: d.carb_g, protein_g: d.protein_g, fat_g: d.fat_g },
    uploader: null,
    tags: d.tags,
    ingredients: d.ingredients.map((it, i) => ({
      id: i + 1,
      name: it.name,
      amount: it.amount,
      unit: it.unit,
      order_idx: i + 1,
    })),
    steps: d.steps.map((text, i) => ({ id: i + 1, order_idx: i + 1, text })),
    is_saved: false,
    is_owner: true,
    created_at: d.created_at,
    updated_at: d.created_at,
  }
}

/** 내 영상 목록 노출용 — 최신순(나중 id 먼저). */
export function listDrafts() {
  return Object.values(drafts)
    .sort((a, b) => b.id - a.id)
    .map((d) => ({
      id: d.id,
      title: d.title,
      thumbnail_url: d.thumbnail_url,
      source: d.source,
      duration_sec: d.duration_sec,
      cook_minutes: d.cook_minutes,
      difficulty: d.difficulty,
      kcal: d.kcal,
      save_count: d.save_count,
      tags: d.tags,
      created_at: d.created_at,
      status: d.status,
    }))
}

/** 동일 URL 의 비-failed 드래프트 존재 여부(중복 등록 409 판정). */
export function hasActiveDraftWithUrl(url: string): boolean {
  return Object.values(drafts).some((d) => d.source_url === url && d.status !== 'failed')
}

export function updateDraftMeta(id: number, body: { title?: string; tags?: string[] }): boolean {
  const d = drafts[id]
  if (!d) return false
  if (typeof body.title === 'string') d.title = body.title
  if (Array.isArray(body.tags)) d.tags = body.tags
  return true
}

export function updateDraftNutrition(
  id: number,
  body: { kcal: number | null; carb_g: number | null; protein_g: number | null; fat_g: number | null },
): boolean {
  const d = drafts[id]
  if (!d) return false
  d.kcal = body.kcal
  d.carb_g = body.carb_g
  d.protein_g = body.protein_g
  d.fat_g = body.fat_g
  return true
}

export function replaceDraftIngredients(
  id: number,
  items: { name: string; amount?: number | null; unit?: string | null }[],
): boolean {
  const d = drafts[id]
  if (!d) return false
  d.ingredients = items.map((it) => ({ name: it.name, amount: it.amount ?? null, unit: it.unit ?? null }))
  return true
}

export function replaceDraftSteps(id: number, items: { text: string }[]): boolean {
  const d = drafts[id]
  if (!d) return false
  d.steps = items.map((it) => it.text)
  return true
}

/** review→live. 'ok' | 'not_publishable'(409) | null(없음). */
export function publishDraft(id: number): 'ok' | 'not_publishable' | null {
  const d = drafts[id]
  if (!d) return null
  if (d.status !== 'review') return 'not_publishable'
  d.status = 'live'
  return 'ok'
}

function pad2(value: number): string {
  return String(value).padStart(2, '0')
}

function buildCalendar(year: number, month: number, recordedDays: number) {
  const daysInMonth = new Date(year, month, 0).getDate()
  return Array.from({ length: daysInMonth }, (_, index) => {
    const day = index + 1
    const active = day <= recordedDays
    const ratio = day / Math.max(recordedDays || 1, 1)
    const carbGrams = active ? Math.round((150 + ratio * 20) * 10) / 10 : 0
    const proteinGrams = active ? Math.round((52 + ratio * 8) * 10) / 10 : 0
    const fatGrams = active ? Math.round((32 + ratio * 6) * 10) / 10 : 0
    const macroKcal = carbGrams * 4 + proteinGrams * 4 + fatGrams * 9
    const pctOf = (grams: number, factor: number) =>
      macroKcal === 0 ? 0 : Math.round(((grams * factor * 100) / macroKcal) * 10) / 10

    return {
      date: `${year}-${pad2(month)}-${pad2(day)}`,
      nutrition: {
        kcal_total: active ? Math.round(1380 + ratio * 120) : 0,
        carb: { grams: carbGrams, actual_pct: pctOf(carbGrams, 4), target_pct: 50 },
        protein: { grams: proteinGrams, actual_pct: pctOf(proteinGrams, 4), target_pct: 30 },
        fat: { grams: fatGrams, actual_pct: pctOf(fatGrams, 9), target_pct: 20 },
      },
      balance_score: active ? Math.round(68 + ratio * 16) : null,
    }
  })
}

const monthlyStatsSeed: Record<
  string,
  {
    recorded_days: number
    average_kcal: number | null
    balance_score: number | null
    nutrition: {
      carb: { grams: number | null; actual_pct: number | null; target_pct: number | null }
      protein: { grams: number | null; actual_pct: number | null; target_pct: number | null }
      fat: { grams: number | null; actual_pct: number | null; target_pct: number | null }
    }
    topFoods: { rank: number; food_id: number | null; name: string; meal_count: number }[]
    mealTimes: { slot: 'breakfast' | 'lunch' | 'dinner'; average_time: string | null; meal_count: number }[]
    trend: { year: number; month: number; kcal_achievement_rate: number | null; balance_score: number | null }[]
  }
> = {
  '2026-06': {
    recorded_days: 0,
    average_kcal: null,
    balance_score: null,
    nutrition: {
      carb: { grams: 0, actual_pct: 0, target_pct: 50 },
      protein: { grams: 0, actual_pct: 0, target_pct: 30 },
      fat: { grams: 0, actual_pct: 0, target_pct: 20 },
    },
    topFoods: [],
    mealTimes: [
      { slot: 'breakfast', average_time: null, meal_count: 0 },
      { slot: 'lunch', average_time: null, meal_count: 0 },
      { slot: 'dinner', average_time: null, meal_count: 0 },
    ],
    trend: [
      { year: 2026, month: 1, kcal_achievement_rate: 62, balance_score: 58 },
      { year: 2026, month: 2, kcal_achievement_rate: 71, balance_score: 63 },
      { year: 2026, month: 3, kcal_achievement_rate: 74, balance_score: 66 },
      { year: 2026, month: 4, kcal_achievement_rate: 78, balance_score: 70 },
      { year: 2026, month: 5, kcal_achievement_rate: 81, balance_score: 73 },
      { year: 2026, month: 6, kcal_achievement_rate: null, balance_score: null },
    ],
  },
  '2026-05': {
    recorded_days: 24,
    average_kcal: 1420,
    balance_score: 81,
    nutrition: {
      carb: { grams: 167, actual_pct: 47, target_pct: 50 },
      protein: { grams: 58, actual_pct: 29, target_pct: 30 },
      fat: { grams: 38, actual_pct: 24, target_pct: 20 },
    },
    topFoods: [
      { rank: 1, food_id: 1, name: '닭가슴살', meal_count: 14 },
      { rank: 2, food_id: 2, name: '현미밥', meal_count: 12 },
      { rank: 3, food_id: 4, name: '계란', meal_count: 10 },
      { rank: 4, food_id: 5, name: '아메리카노', meal_count: 9 },
      { rank: 5, food_id: 6, name: '바나나', meal_count: 7 },
    ],
    mealTimes: [
      { slot: 'breakfast', average_time: '08:20', meal_count: 15 },
      { slot: 'lunch', average_time: '12:45', meal_count: 24 },
      { slot: 'dinner', average_time: '19:30', meal_count: 23 },
    ],
    trend: [
      { year: 2025, month: 12, kcal_achievement_rate: 42, balance_score: 58 },
      { year: 2026, month: 1, kcal_achievement_rate: 55, balance_score: 59 },
      { year: 2026, month: 2, kcal_achievement_rate: 64, balance_score: 64 },
      { year: 2026, month: 3, kcal_achievement_rate: 70, balance_score: 68 },
      { year: 2026, month: 4, kcal_achievement_rate: 75, balance_score: 72 },
      { year: 2026, month: 5, kcal_achievement_rate: 90, balance_score: 81 },
    ],
  },
}

function buildDefaultMonthlyStats(year: number, month: number) {
  const recordedDays = 18
  return {
    recorded_days: recordedDays,
    average_kcal: 1480,
    balance_score: 76,
    nutrition: {
      carb: { grams: 174, actual_pct: 48, target_pct: 50 },
      protein: { grams: 63, actual_pct: 27, target_pct: 30 },
      fat: { grams: 41, actual_pct: 25, target_pct: 20 },
    },
    topFoods: [
      { rank: 1, food_id: 1, name: '현미밥', meal_count: 11 },
      { rank: 2, food_id: 2, name: '닭가슴살', meal_count: 10 },
      { rank: 3, food_id: 3, name: '계란', meal_count: 8 },
      { rank: 4, food_id: 4, name: '고구마', meal_count: 7 },
      { rank: 5, food_id: 5, name: '바나나', meal_count: 6 },
    ],
    mealTimes: [
      { slot: 'breakfast' as const, average_time: '08:10', meal_count: 11 },
      { slot: 'lunch' as const, average_time: '12:35', meal_count: 18 },
      { slot: 'dinner' as const, average_time: '19:10', meal_count: 17 },
    ],
    trend: Array.from({ length: 6 }, (_, index) => {
      const date = new Date(year, month - 6 + index, 1)
      return {
        year: date.getFullYear(),
        month: date.getMonth() + 1,
        kcal_achievement_rate: 58 + index * 5,
        balance_score: 60 + index * 3,
      }
    }),
  }
}

function getMonthlyStatsSeed(year: number, month: number) {
  return monthlyStatsSeed[`${year}-${pad2(month)}`] ?? buildDefaultMonthlyStats(year, month)
}

export function getMonthlySummaryMock(year: number, month: number) {
  const seed = getMonthlyStatsSeed(year, month)
  const recordedDays = seed.recorded_days
  return {
    year,
    month,
    recorded_days: recordedDays,
    total: {
      kcal_total: seed.average_kcal === null ? 0 : seed.average_kcal * recordedDays,
      carb: {
        grams: seed.nutrition.carb.grams === null ? 0 : seed.nutrition.carb.grams * recordedDays,
        actual_pct: seed.nutrition.carb.actual_pct ?? 0,
        target_pct: seed.nutrition.carb.target_pct,
      },
      protein: {
        grams: seed.nutrition.protein.grams === null ? 0 : seed.nutrition.protein.grams * recordedDays,
        actual_pct: seed.nutrition.protein.actual_pct ?? 0,
        target_pct: seed.nutrition.protein.target_pct,
      },
      fat: {
        grams: seed.nutrition.fat.grams === null ? 0 : seed.nutrition.fat.grams * recordedDays,
        actual_pct: seed.nutrition.fat.actual_pct ?? 0,
        target_pct: seed.nutrition.fat.target_pct,
      },
    },
    average: {
      kcal_total: seed.average_kcal ?? 0,
      carb: seed.nutrition.carb,
      protein: seed.nutrition.protein,
      fat: seed.nutrition.fat,
    },
    balance_score: seed.balance_score,
    calendar: buildCalendar(year, month, recordedDays),
    six_month_trend: seed.trend,
  }
}

export function getTopFoodsMock(year: number, month: number) {
  return { items: getMonthlyStatsSeed(year, month).topFoods }
}

export function getMealTimesMock(year: number, month: number) {
  return { items: getMonthlyStatsSeed(year, month).mealTimes }
}

export function resetDb() {
  currentUser = { ...DEFAULT_USER }
  meals = {}
  mealSeq = 100
  chatSessions = {}
  chatMessages = {}
  chatSessionSeq = 0
  drafts = {}
  draftSeq = 9000
}
