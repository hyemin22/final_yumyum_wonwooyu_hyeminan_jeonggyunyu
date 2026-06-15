import { z } from 'zod'
import { http, ApiError } from '@/shared/services/http'
import {
  MealCreateDtoSchema,
  MealStatusDtoSchema,
  MealDetailDtoSchema,
  type Meal,
  type MealDetailDto,
  type MealFoodItemDto,
  type MealItem,
  type MealSlot,
  type MealUploadPayload,
} from './types'

const SLOT_KO: Record<MealSlot, string> = {
  breakfast: '아침',
  lunch: '점심',
  dinner: '저녁',
  snack: '간식',
  custom: '기타',
}

/**
 * 경계 검증(B7-1) — zod 실패를 ApiError로 정규화한다. 화면·가드는 ApiError만 본다.
 * `.parse`는 도메인 경계인 이 모듈 한 곳에서만 호출한다.
 */
function parseOrThrow<S extends z.ZodTypeAny>(schema: S, raw: unknown): z.infer<S> {
  const result = schema.safeParse(raw)
  if (!result.success) {
    throw new ApiError({
      message: '서버 응답 형식이 예상과 달라요.',
      status: null,
      code: 'SCHEMA_MISMATCH',
      detail: result.error.issues.map((i) => `${i.path.join('.')}: ${i.message}`).join('; '),
      isNetworkError: false,
    })
  }
  return result.data
}

/** ISO LocalDateTime(타임존 없음, 예: 2026-06-10T12:30:00) → 'HH:MM' */
function isoToHHMM(iso: string): string {
  const m = /T(\d{2}):(\d{2})/.exec(iso)
  return m ? `${m[1]}:${m[2]}` : iso
}

function toMealItem(dto: MealFoodItemDto): MealItem {
  return {
    id: dto.id,
    foodId: dto.food_id,
    name: dto.name,
    grams: dto.grams,
    nutrition: { kcal: dto.kcal, carbG: dto.carb_g, proteinG: dto.protein_g, fatG: dto.fat_g },
    isAiEstimated: dto.is_ai_estimated,
  }
}

/**
 * 3겹 변환 매퍼(B7-2) — ① 평면→중첩 nutrition, ② slot enum→한글, ③ eaten_at ISO→HH:MM.
 * 한 함수가 세 축을 모두 책임지므로 테스트도 여기에 집중한다.
 */
export function toMeal(dto: MealDetailDto): Meal {
  return {
    id: dto.id,
    slot: dto.slot,
    slotLabelKo: dto.slot === 'custom' ? (dto.slot_label ?? SLOT_KO.custom) : SLOT_KO[dto.slot],
    photoUrl: dto.photo_url,
    status: dto.status,
    eatenAtHHMM: isoToHHMM(dto.eaten_at),
    nutrition: { kcal: dto.kcal, carbG: dto.carb_g, proteinG: dto.protein_g, fatG: dto.fat_g },
    items: dto.items.map(toMealItem),
  }
}

/**
 * 로컬 날짜 + 'HH:MM' → 'YYYY-MM-DDTHH:MM:00' (타임존 suffix 없음).
 * 백엔드는 LocalDateTime을 받으므로 `toISOString()`(UTC `Z`)을 쓰면 시각이 어긋난다.
 */
export function composeEatenAt(time: string, now = new Date()): string {
  const yyyy = now.getFullYear()
  const mm = String(now.getMonth() + 1).padStart(2, '0')
  const dd = String(now.getDate()).padStart(2, '0')
  return `${yyyy}-${mm}-${dd}T${time}:00`
}

export function buildFormData(payload: MealUploadPayload): FormData {
  const fd = new FormData()
  fd.append('photo', payload.photo)
  fd.append('slot', payload.slot)
  fd.append('eaten_at', composeEatenAt(payload.time))
  // slot_label은 STEP1에 custom 슬롯이 없어 전송하지 않는다(응답 표시용만).
  return fd
}

export const captureApi = {
  /** POST /meals (multipart) → useAsyncJob postFn 계약에 맞춰 {meal_id}→{id} 정규화 */
  postMeal: (payload: MealUploadPayload): Promise<{ id: number; status: string }> =>
    http.post('/meals', buildFormData(payload)).then((r) => {
      const dto = parseOrThrow(MealCreateDtoSchema, r.data)
      return { id: dto.meal_id, status: dto.status }
    }),

  getMealStatus: (id: number): Promise<{ status: string }> =>
    http.get(`/meals/${id}/status`).then((r) => parseOrThrow(MealStatusDtoSchema, r.data)),

  getMeal: (id: number): Promise<Meal> =>
    http.get(`/meals/${id}`).then((r) => toMeal(parseOrThrow(MealDetailDtoSchema, r.data))),
}
