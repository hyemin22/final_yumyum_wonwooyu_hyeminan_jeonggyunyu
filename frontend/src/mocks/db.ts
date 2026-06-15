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
}

export let currentUser: DbUser = { ...DEFAULT_USER }

// ── 끼니 분석 상태머신 (capture ASYNC 흐름 — POST /meals → status 폴링) ──────────
export interface DbMeal {
  id: number
  slot: string
  slot_label: string | null
  eaten_at: string
  status: string
  /** analyzing 동안 남은 폴링 횟수 — 0이 되면 done으로 전이 */
  pollsLeft: number
}

let mealSeq = 100
let meals: Record<number, DbMeal> = {}

export function createMeal(slot: string, slot_label: string | null, eaten_at: string): DbMeal {
  const id = ++mealSeq
  const meal: DbMeal = { id, slot, slot_label, eaten_at, status: 'analyzing', pollsLeft: 1 }
  meals[id] = meal
  return meal
}

export function getMealRecord(id: number): DbMeal | undefined {
  return meals[id]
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

export function resetDb() {
  currentUser = { ...DEFAULT_USER }
  meals = {}
  mealSeq = 100
}
