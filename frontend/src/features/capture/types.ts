import { z } from 'zod'

/**
 * capture 도메인 경계 타입 (B7-1) — 신뢰 못 할 경계(AI 분석 응답)이므로 런타임 검증한다.
 * zod 스키마는 백엔드 DTO 형태(snake_case·평면) 그대로 두고, `api.ts`의 매퍼(toMeal)가
 * 도메인 표현형(camelCase·중첩·한글·HH:MM)으로 변환한다(B7-2).
 *
 * 백엔드 MealDetailResponse는 Jackson NON_NULL 미설정 → null 필드도 present로 내려오므로
 * "없을 수 있는 값"은 `.optional()`이 아니라 `.nullable()`로 둔다.
 */
export const MEAL_STATUS = ['uploaded', 'analyzing', 'done', 'failed'] as const
export const MEAL_SLOTS = ['breakfast', 'lunch', 'dinner', 'snack', 'custom'] as const

export type MealStatus = (typeof MEAL_STATUS)[number]
export type MealSlot = (typeof MEAL_SLOTS)[number]

export const MealCreateDtoSchema = z.object({
  meal_id: z.number(),
  status: z.enum(MEAL_STATUS),
})

export const MealStatusDtoSchema = z.object({
  status: z.enum(MEAL_STATUS),
})

export const MealFoodItemDtoSchema = z.object({
  id: z.number(),
  food_id: z.number().nullable(),
  name: z.string(),
  grams: z.number(),
  kcal: z.number().nullable(),
  carb_g: z.number().nullable(),
  protein_g: z.number().nullable(),
  fat_g: z.number().nullable(),
  is_ai_estimated: z.boolean(),
})

export const MealDetailDtoSchema = z.object({
  id: z.number(),
  slot: z.enum(MEAL_SLOTS),
  slot_label: z.string().nullable(),
  photo_url: z.string().nullable(),
  status: z.enum(MEAL_STATUS),
  eaten_at: z.string(),
  kcal: z.number().nullable(),
  carb_g: z.number().nullable(),
  protein_g: z.number().nullable(),
  fat_g: z.number().nullable(),
  items: z.array(MealFoodItemDtoSchema),
})

export type MealCreateDto = z.infer<typeof MealCreateDtoSchema>
export type MealStatusDto = z.infer<typeof MealStatusDtoSchema>
export type MealFoodItemDto = z.infer<typeof MealFoodItemDtoSchema>
export type MealDetailDto = z.infer<typeof MealDetailDtoSchema>

// ── 도메인 표현형 (매핑 후) ──────────────────────────────────────────────────
export interface MealNutrition {
  kcal: number | null
  carbG: number | null
  proteinG: number | null
  fatG: number | null
}

export interface MealItem {
  id: number
  foodId: number | null
  name: string
  grams: number
  nutrition: MealNutrition
  isAiEstimated: boolean
}

export interface Meal {
  id: number
  slot: MealSlot
  slotLabelKo: string
  photoUrl: string | null
  status: MealStatus
  eatenAtHHMM: string
  nutrition: MealNutrition
  items: MealItem[]
}

// ── 업로드 페이로드 (STEP1 → POST /meals) ────────────────────────────────────
export interface MealUploadPayload {
  photo: File
  slot: MealSlot
  /** 'HH:MM' — eaten_at은 클라 로컬 날짜와 합성(api.ts) */
  time: string
}

// ── 음식 검색 (GET /foods/search) ─────────────────────────────────────────────
/** 식약처 음식 DB 항목 DTO — 영양값은 100g(ml) 기준 */
export const FoodDtoSchema = z.object({
  id: z.number(),
  name: z.string(),
  brand: z.string().nullable(),
  kcal: z.number().nullable(),
  carb_g: z.number().nullable(),
  protein_g: z.number().nullable(),
  fat_g: z.number().nullable(),
})

export const FoodSearchResponseDtoSchema = z.object({
  items: z.array(FoodDtoSchema),
  next_cursor: z.string().nullable(),
})

export type FoodDto = z.infer<typeof FoodDtoSchema>
export type FoodSearchResponseDto = z.infer<typeof FoodSearchResponseDtoSchema>

/** 음식 DB 항목 도메인 표현형 (영양값은 100g 기준) */
export interface Food {
  id: number
  name: string
  brand: string | null
  /** 100g(ml) 기준 영양 */
  nutrition: MealNutrition
}
