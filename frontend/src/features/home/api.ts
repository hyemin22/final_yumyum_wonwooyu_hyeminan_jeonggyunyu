import { z } from 'zod'
import { http } from '@/shared/services/http'
import { ApiError } from '@/shared/services/http'
import { toMeal } from '@/features/capture/api'
import { MealDetailDtoSchema } from '@/features/capture/types'
import type { Meal } from '@/features/capture/types'

/**
 * GET /meals?date= 응답 요소 스키마.
 * MealSummaryResponse = MealDetailResponse에서 items를 제거한 subset.
 * MealDetailDtoSchema를 omit으로 재사용해 드리프트를 방지한다.
 */
const MealListItemDtoSchema = MealDetailDtoSchema.omit({ items: true })
type MealListItemDto = z.infer<typeof MealListItemDtoSchema>

const MealListResponseSchema = z.array(MealListItemDtoSchema)

/**
 * 경계 검증 — zod 실패를 ApiError(SCHEMA_MISMATCH)로 정규화.
 * capture/api.ts의 parseOrThrow와 동일한 패턴을 home 도메인에서 재정의한다
 * (parseOrThrow는 export되지 않아 import 불가).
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

/**
 * 목록 DTO(items 없음)를 Meal 도메인 객체로 변환한다.
 * toMeal은 items 배열을 반드시 받으므로 빈 배열을 합성해 위임한다.
 * 목록 뷰에서 items를 사용하지 않으므로 빈 배열은 의미상 정확하다.
 */
function toMealFromListItem(dto: MealListItemDto): Meal {
  return toMeal({ ...dto, items: [] })
}

/**
 * 하루치 끼니 목록 조회.
 * @param dateStr 'YYYY-MM-DD' 형식
 */
export async function getHomeMeals(dateStr: string): Promise<Meal[]> {
  const res = await http.get('/meals', { params: { date: dateStr } })
  const dtos = parseOrThrow(MealListResponseSchema, res.data)
  return dtos.map(toMealFromListItem)
}

/**
 * 목표 칼로리에서 매크로 영양소의 그램 수를 환산한다.
 * 탄·단 4 kcal/g, 지방 9 kcal/g.
 *
 * 단일 소비자(home 대시보드)이므로 shared로 이동하지 않는다.
 *
 * @param targetKcal 일일 목표 칼로리
 * @param pct        해당 영양소 비율 (0~100)
 * @param kcalPerGram 칼로리 환산값 (탄·단 = 4, 지방 = 9)
 */
export function macroGoalGrams(targetKcal: number, pct: number, kcalPerGram: number): number {
  return Math.round((targetKcal * pct) / 100 / kcalPerGram)
}
