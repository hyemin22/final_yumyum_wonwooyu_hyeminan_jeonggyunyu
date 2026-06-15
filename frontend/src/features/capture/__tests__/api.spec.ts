import { describe, it, expect, beforeEach } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { http as mswHttp, HttpResponse } from 'msw'
import { server } from '@/mocks/server'
import { captureApi, toMeal, toFood, composeEatenAt, buildFormData } from '../api'
import { isApiError } from '@/shared/services/http'
import type { MealDetailDto, FoodDto } from '../types'

const BASE = 'http://localhost:3000'

function detailDto(overrides: Partial<MealDetailDto> = {}): MealDetailDto {
  return {
    id: 9,
    slot: 'dinner',
    slot_label: null,
    photo_url: 'https://x/y.jpg',
    status: 'done',
    eaten_at: '2026-06-10T19:05:00',
    kcal: 480,
    carb_g: 52,
    protein_g: 32,
    fat_g: 14,
    items: [
      {
        id: 1,
        food_id: null,
        name: '닭가슴살',
        grams: 150,
        kcal: 165,
        carb_g: 0,
        protein_g: 31,
        fat_g: 3,
        is_ai_estimated: true,
      },
    ],
    ...overrides,
  }
}

describe('toMeal — 3겹 변환 매퍼', () => {
  it('① 평면 탄단지 → 중첩 nutrition', () => {
    const meal = toMeal(detailDto())
    expect(meal.nutrition).toEqual({ kcal: 480, carbG: 52, proteinG: 32, fatG: 14 })
    expect(meal.items[0]?.nutrition).toEqual({ kcal: 165, carbG: 0, proteinG: 31, fatG: 3 })
  })

  it('② slot enum → 한글', () => {
    expect(toMeal(detailDto({ slot: 'breakfast' })).slotLabelKo).toBe('아침')
    expect(toMeal(detailDto({ slot: 'dinner' })).slotLabelKo).toBe('저녁')
  })

  it('② custom 슬롯은 slot_label을 우선 사용(없으면 기타)', () => {
    expect(toMeal(detailDto({ slot: 'custom', slot_label: '야식' })).slotLabelKo).toBe('야식')
    expect(toMeal(detailDto({ slot: 'custom', slot_label: null })).slotLabelKo).toBe('기타')
  })

  it('③ eaten_at ISO → HH:MM', () => {
    expect(toMeal(detailDto({ eaten_at: '2026-06-10T19:05:00' })).eatenAtHHMM).toBe('19:05')
  })

  it('nullable 영양값을 그대로 통과시킨다', () => {
    const meal = toMeal(detailDto({ kcal: null, carb_g: null }))
    expect(meal.nutrition.kcal).toBeNull()
    expect(meal.nutrition.carbG).toBeNull()
  })
})

describe('composeEatenAt — 타임존 없는 LocalDateTime', () => {
  it('로컬 날짜 + HH:MM:00, Z/타임존 suffix 없음', () => {
    const fixed = new Date(2026, 5, 10, 8, 0, 0) // 2026-06-10 (월 0-index)
    const out = composeEatenAt('19:00', fixed)
    expect(out).toBe('2026-06-10T19:00:00')
    expect(out).not.toMatch(/[Z+]/)
  })
})

describe('buildFormData', () => {
  it('photo·slot·eaten_at만 담고 slot_label은 보내지 않는다', () => {
    const fd = buildFormData({
      photo: new File(['x'], 'a.jpg', { type: 'image/jpeg' }),
      slot: 'lunch',
      time: '12:30',
    })
    expect(fd.get('slot')).toBe('lunch')
    expect(fd.get('eaten_at')).toMatch(/^\d{4}-\d{2}-\d{2}T12:30:00$/)
    expect(fd.get('photo')).toBeInstanceOf(File)
    expect(fd.get('slot_label')).toBeNull()
  })
})

describe('toFood — 음식 DTO 매퍼', () => {
  function foodDto(overrides: Partial<FoodDto> = {}): FoodDto {
    return {
      id: 10,
      name: '닭가슴살',
      brand: null,
      kcal: 110,
      carb_g: 0,
      protein_g: 23,
      fat_g: 1,
      ...overrides,
    }
  }

  it('평면 영양값 → 중첩 nutrition(100g 기준)', () => {
    const food = toFood(foodDto())
    expect(food.id).toBe(10)
    expect(food.name).toBe('닭가슴살')
    expect(food.brand).toBeNull()
    expect(food.nutrition).toEqual({ kcal: 110, carbG: 0, proteinG: 23, fatG: 1 })
  })

  it('브랜드·nullable 영양값을 그대로 통과시킨다', () => {
    const food = toFood(foodDto({ brand: '하림', kcal: null, fat_g: null }))
    expect(food.brand).toBe('하림')
    expect(food.nutrition.kcal).toBeNull()
    expect(food.nutrition.fatG).toBeNull()
  })
})

describe('parseOrThrow — zod 경계 검증', () => {
  beforeEach(() => setActivePinia(createPinia()))

  it('응답이 스키마와 다르면 ApiError(SCHEMA_MISMATCH)로 정규화한다', async () => {
    server.use(
      mswHttp.get(`${BASE}/meals/5/status`, () => HttpResponse.json({ status: 'weird-value' })),
    )
    const err = await captureApi.getMealStatus(5).then(
      () => {
        throw new Error('reject가 기대됐지만 resolve됨')
      },
      (e: unknown) => e,
    )
    expect(isApiError(err)).toBe(true)
    expect(isApiError(err) && err.code).toBe('SCHEMA_MISMATCH')
  })

  it('정상 응답은 통과시킨다', async () => {
    server.use(
      mswHttp.get(`${BASE}/meals/6/status`, () => HttpResponse.json({ status: 'analyzing' })),
    )
    await expect(captureApi.getMealStatus(6)).resolves.toEqual({ status: 'analyzing' })
  })
})
