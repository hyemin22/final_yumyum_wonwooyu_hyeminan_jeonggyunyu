import { z } from 'zod'
import { http } from '@/shared/services/http'
import { parseOrThrow } from '@/shared/services/parse'
import { toMeal } from '@/features/capture/api'
import { MealDetailDtoSchema } from '@/features/capture/types'
import type { MealListItem, RecentMeal } from '@/features/home/types'

/**
 * GET /meals?date= 응답 요소 스키마.
 * MealSummaryResponse = MealDetailResponse에서 items를 제거하고
 * food_names(삽입순 음식명, 없으면 [])를 더한 subset.
 * MealDetailDtoSchema를 omit·extend로 재사용해 드리프트를 방지한다.
 * food_names 배선 완료(BE 이슈 #11 해결) — BE: MealSummaryResponse.foodNames (JSON: food_names).
 */
const MealListItemDtoSchema = MealDetailDtoSchema.omit({ items: true }).extend({
  food_names: z.array(z.string()).nullish().transform((v) => v ?? []),
})
type MealListItemDto = z.infer<typeof MealListItemDtoSchema>

const MealListResponseSchema = z.array(MealListItemDtoSchema)

/**
 * 목록 DTO를 MealListItem 도메인 객체로 변환한다.
 * toMeal은 items 배열을 반드시 받으므로 빈 배열을 합성해 위임한다.
 * 목록 뷰에서 items를 사용하지 않으므로 빈 배열은 의미상 정확하다.
 */
function toMealFromListItem(dto: MealListItemDto): MealListItem {
  return { ...toMeal({ ...dto, items: [] }), foodNames: dto.food_names }
}

/**
 * 하루치 끼니 목록 조회.
 * @param dateStr 'YYYY-MM-DD' 형식
 */
export async function getHomeMeals(dateStr: string): Promise<MealListItem[]> {
  const res = await http.get('/meals', { params: { date: dateStr } })
  const dtos = parseOrThrow(MealListResponseSchema, res.data)
  return dtos.map(toMealFromListItem)
}

// ── 최근 등록한 끼니 ─────────────────────────────────────────────────────────────

/**
 * GET /me/photos 응답 요소 스키마.
 * MealPhotoResponse = 분석완료(done)·사진 있는 끼니. items·food_names 없는 subset이라
 * MealDetailDtoSchema에서 items만 omit해 재사용한다(드리프트 방지).
 */
const MyPhotoItemDtoSchema = MealDetailDtoSchema.omit({ items: true })

const MyPhotosResponseSchema = z.object({
  items: z.array(MyPhotoItemDtoSchema),
  next_cursor: z.string().nullish(),
})

/**
 * 최근 등록한 끼니 목록 조회(최신순).
 * 백엔드가 status='done'·사진 있는 끼니를 eaten_at DESC로 내려주므로
 * limit개를 그대로 카드용 RecentMeal로 변환한다.
 *
 * toMeal에 위임해 slotLabelKo(custom 포함)·photoUrl·kcal·HH:MM을 얻고,
 * 날짜(M/D)만 eaten_at에서 직접 추출한다.
 * @param limit 가져올 끼니 수 (기본 7)
 */
export async function getRecentMeals(limit = 7): Promise<RecentMeal[]> {
  const res = await http.get('/me/photos', { params: { limit } })
  const { items } = parseOrThrow(MyPhotosResponseSchema, res.data)
  return items.map((dto) => {
    const meal = toMeal({ ...dto, items: [] })
    const m = /\d{4}-(\d{2})-(\d{2})/.exec(dto.eaten_at)
    return {
      id: meal.id,
      slotLabelKo: meal.slotLabelKo,
      photoUrl: meal.photoUrl,
      kcal: meal.nutrition.kcal,
      dateLabel: m ? `${Number(m[1])}/${Number(m[2])}` : '',
      timeLabel: meal.eatenAtHHMM,
    }
  })
}

// ── 주간 통계 ──────────────────────────────────────────────────────────────────

const WeeklyDaySchema = z.object({
  date: z.string(),
  nutrition: z.object({ kcal_total: z.number() }),
  balance_score: z.number().nullable(),
})

const WeeklySummarySchema = z.object({
  week_start: z.string(),
  week_end: z.string(),
  total: z.object({ kcal_total: z.number() }),
  balance_score: z.number().nullable(),
  days: z.array(WeeklyDaySchema),
})

export type WeeklyDay = z.infer<typeof WeeklyDaySchema>
export type WeeklySummary = z.infer<typeof WeeklySummarySchema>

/**
 * GET /summaries/weekly?week_start=YYYY-MM-DD
 * 이번 주 월요일을 week_start로 넘긴다.
 */
export async function getWeeklySummary(weekStart: string): Promise<WeeklySummary> {
  const res = await http.get('/summaries/weekly', { params: { week_start: weekStart } })
  return parseOrThrow(WeeklySummarySchema, res.data)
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
