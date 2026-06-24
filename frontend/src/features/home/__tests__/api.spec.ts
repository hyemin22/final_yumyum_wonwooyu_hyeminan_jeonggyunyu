import { describe, it, expect, beforeEach } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { http as mswHttp, HttpResponse } from 'msw'
import { server } from '@/mocks/server'
import { getHomeMeals, getRecentMeals, macroGoalGrams } from '../api'
import { isApiError } from '@/shared/services/http'

const BASE = 'http://localhost:3000'

/** MealSummaryResponse(items 없음, food_names 포함) 팩토리 */
function summaryDto(overrides: Partial<{
  id: number
  slot: string
  slot_label: string | null
  photo_url: string | null
  status: string
  eaten_at: string
  kcal: number | null
  carb_g: number | null
  protein_g: number | null
  fat_g: number | null
  food_names: string[]
}> = {}) {
  return {
    id: 1,
    slot: 'lunch',
    slot_label: null,
    photo_url: 'https://example.test/meal.jpg',
    status: 'done',
    eaten_at: '2026-06-16T12:30:00',
    kcal: 500,
    carb_g: 60,
    protein_g: 30,
    fat_g: 15,
    food_names: ['김치찌개', '공기밥'],
    ...overrides,
  }
}

describe('getHomeMeals', () => {
  beforeEach(() => setActivePinia(createPinia()))

  it('케이스 1: N건 응답 → Meal[] 정확히 매핑된다', async () => {
    server.use(
      mswHttp.get(`${BASE}/meals`, () =>
        HttpResponse.json([
          summaryDto({ id: 1, slot: 'breakfast', eaten_at: '2026-06-16T08:00:00', kcal: 300, carb_g: 40, protein_g: 20, fat_g: 8 }),
          summaryDto({ id: 2, slot: 'lunch', eaten_at: '2026-06-16T12:30:00', kcal: 600, carb_g: 70, protein_g: 35, fat_g: 18 }),
        ]),
      ),
    )

    const meals = await getHomeMeals('2026-06-16')

    expect(meals).toHaveLength(2)

    const breakfast = meals[0]!
    expect(breakfast.id).toBe(1)
    expect(breakfast.slot).toBe('breakfast')
    expect(breakfast.slotLabelKo).toBe('아침')
    expect(breakfast.eatenAtHHMM).toBe('08:00')
    expect(breakfast.nutrition).toEqual({ kcal: 300, carbG: 40, proteinG: 20, fatG: 8 })
    expect(breakfast.items).toEqual([])
    expect(breakfast.foodNames).toEqual(['김치찌개', '공기밥'])

    const lunch = meals[1]!
    expect(lunch.id).toBe(2)
    expect(lunch.slotLabelKo).toBe('점심')
    expect(lunch.eatenAtHHMM).toBe('12:30')
    expect(lunch.nutrition).toEqual({ kcal: 600, carbG: 70, proteinG: 35, fatG: 18 })
    expect(lunch.foodNames).toEqual(['김치찌개', '공기밥'])
  })

  it('케이스 4: food_names 키 부재(구버전 BE) → foodNames 빈 배열 default', async () => {
    const { food_names: _omit, ...dtoWithoutFoodNames } = summaryDto()
    server.use(
      mswHttp.get(`${BASE}/meals`, () =>
        HttpResponse.json([dtoWithoutFoodNames]),
      ),
    )

    const meals = await getHomeMeals('2026-06-16')

    expect(meals).toHaveLength(1)
    expect(meals[0]!.foodNames).toEqual([])
  })

  it('케이스 5: food_names null(이형 BE 응답) → foodNames 빈 배열 default', async () => {
    server.use(
      mswHttp.get(`${BASE}/meals`, () =>
        HttpResponse.json([{ ...summaryDto(), food_names: null }]),
      ),
    )

    const meals = await getHomeMeals('2026-06-16')

    expect(meals).toHaveLength(1)
    expect(meals[0]!.foodNames).toEqual([])
  })

  it('케이스 2: 빈 목록 응답 → 빈 배열 반환', async () => {
    server.use(
      mswHttp.get(`${BASE}/meals`, () => HttpResponse.json([])),
    )

    const meals = await getHomeMeals('2026-06-16')

    expect(meals).toEqual([])
  })

  it('케이스 3: 스키마 불일치 응답 → ApiError(SCHEMA_MISMATCH) 발생', async () => {
    server.use(
      mswHttp.get(`${BASE}/meals`, () =>
        HttpResponse.json([{ id: 'not-a-number', slot: 'lunch' }]),
      ),
    )

    const err = await getHomeMeals('2026-06-16').then(
      () => { throw new Error('reject가 기대됐지만 resolve됨') },
      (e: unknown) => e,
    )

    expect(isApiError(err)).toBe(true)
    expect(isApiError(err) && err.code).toBe('SCHEMA_MISMATCH')
  })
})

describe('getRecentMeals', () => {
  beforeEach(() => setActivePinia(createPinia()))

  /** MealPhotoResponse 항목(items·food_names 없음) 팩토리 */
  function photoDto(overrides: Partial<{
    id: number
    slot: string
    slot_label: string | null
    photo_url: string | null
    status: string
    eaten_at: string
    kcal: number | null
    carb_g: number | null
    protein_g: number | null
    fat_g: number | null
  }> = {}) {
    return {
      id: 1,
      slot: 'lunch',
      slot_label: null,
      photo_url: 'https://example.test/meal.jpg',
      status: 'done',
      eaten_at: '2026-06-16T12:30:00',
      kcal: 500,
      carb_g: 60,
      protein_g: 30,
      fat_g: 15,
      ...overrides,
    }
  }

  it('케이스 1: 최신순 응답 → RecentMeal[]로 매핑(라벨·kcal·날짜·시각·사진)', async () => {
    server.use(
      mswHttp.get(`${BASE}/me/photos`, () =>
        HttpResponse.json({
          items: [
            photoDto({ id: 10, slot: 'breakfast', eaten_at: '2026-06-24T08:05:00', kcal: 420 }),
            photoDto({ id: 11, slot: 'custom', slot_label: '야식', eaten_at: '2026-06-23T22:10:00', kcal: 300 }),
          ],
          next_cursor: null,
        }),
      ),
    )

    const recent = await getRecentMeals(7)

    expect(recent).toHaveLength(2)
    expect(recent[0]).toEqual({
      id: 10,
      slotLabelKo: '아침',
      photoUrl: 'https://example.test/meal.jpg',
      kcal: 420,
      dateLabel: '6/24',
      timeLabel: '08:05',
    })
    // custom 슬롯은 slot_label을 라벨로 사용한다.
    expect(recent[1]!.slotLabelKo).toBe('야식')
    expect(recent[1]!.dateLabel).toBe('6/23')
    expect(recent[1]!.timeLabel).toBe('22:10')
  })

  it('케이스 2: limit이 쿼리로 전달된다', async () => {
    let sentLimit: string | null = null
    server.use(
      mswHttp.get(`${BASE}/me/photos`, ({ request }) => {
        sentLimit = new URL(request.url).searchParams.get('limit')
        return HttpResponse.json({ items: [], next_cursor: null })
      }),
    )

    await getRecentMeals(7)

    expect(sentLimit).toBe('7')
  })

  it('케이스 3: 빈 목록 → 빈 배열', async () => {
    server.use(
      mswHttp.get(`${BASE}/me/photos`, () =>
        HttpResponse.json({ items: [], next_cursor: null }),
      ),
    )

    expect(await getRecentMeals(7)).toEqual([])
  })

  it('케이스 4: 스키마 불일치 → ApiError(SCHEMA_MISMATCH)', async () => {
    server.use(
      mswHttp.get(`${BASE}/me/photos`, () =>
        HttpResponse.json({ items: [{ id: 'nope' }], next_cursor: null }),
      ),
    )

    const err = await getRecentMeals(7).then(
      () => { throw new Error('reject가 기대됐지만 resolve됨') },
      (e: unknown) => e,
    )

    expect(isApiError(err)).toBe(true)
    expect(isApiError(err) && err.code).toBe('SCHEMA_MISMATCH')
  })
})

describe('macroGoalGrams', () => {
  it('탄수화물: 2000 kcal × 50% ÷ 4 kcal/g = 250g', () => {
    expect(macroGoalGrams(2000, 50, 4)).toBe(250)
  })

  it('단백질: 2000 kcal × 25% ÷ 4 kcal/g = 125g', () => {
    expect(macroGoalGrams(2000, 25, 4)).toBe(125)
  })

  it('지방: 2000 kcal × 25% ÷ 9 kcal/g ≈ 56g (반올림)', () => {
    expect(macroGoalGrams(2000, 25, 9)).toBe(56)
  })

  it('0% 비율 → 0g', () => {
    expect(macroGoalGrams(2000, 0, 4)).toBe(0)
  })
})
