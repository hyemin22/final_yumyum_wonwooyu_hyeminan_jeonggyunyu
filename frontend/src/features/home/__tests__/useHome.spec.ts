import { describe, it, expect, beforeEach, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { http as mswHttp, HttpResponse } from 'msw'
import { server } from '@/mocks/server'
import { useHome } from '../composables/useHome'
import { useCaptureStore } from '@/features/capture/store'

const BASE = 'http://localhost:3000'

function mealSummaryDto(overrides: Partial<{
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
    food_names: ['김치찌개'],
    ...overrides,
  }
}

function meDto(overrides: Partial<{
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
}> = {}) {
  return {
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
    ...overrides,
  }
}

describe('useHome composable', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('케이스 (a) 오늘 0건: meals 빈 배열, kcal=0, isLoading false, error null', async () => {
    server.use(
      mswHttp.get(`${BASE}/meals`, () => HttpResponse.json([])),
      mswHttp.get(`${BASE}/me`, () => HttpResponse.json(meDto())),
    )

    const home = useHome()
    await home.load()

    expect(home.meals.value).toEqual([])
    expect(home.todayTotal.value.kcal).toBe(0)
    expect(home.isLoading.value).toBe(false)
    expect(home.error.value).toBeNull()
  })

  it('케이스 (b) N건: meals 2건, kcal 합산 일치', async () => {
    server.use(
      mswHttp.get(`${BASE}/meals`, () =>
        HttpResponse.json([
          mealSummaryDto({ id: 1, slot: 'breakfast', eaten_at: '2026-06-16T08:00:00', kcal: 300, carb_g: 40, protein_g: 20, fat_g: 8 }),
          mealSummaryDto({ id: 2, slot: 'lunch', eaten_at: '2026-06-16T12:30:00', kcal: 500, carb_g: 60, protein_g: 30, fat_g: 15 }),
        ]),
      ),
      mswHttp.get(`${BASE}/me`, () => HttpResponse.json(meDto())),
    )

    const home = useHome()
    await home.load()

    expect(home.meals.value).toHaveLength(2)
    expect(home.todayTotal.value.kcal).toBe(300 + 500)
    expect(home.isLoading.value).toBe(false)
    expect(home.error.value).toBeNull()
    expect(home.meals.value[0]!.foodNames).toEqual(['김치찌개'])
    expect(home.meals.value[1]!.foodNames).toEqual(['김치찌개'])
  })

  it('케이스 (c) 목표 일치: goalKcal=2000, carb goal≈250', async () => {
    server.use(
      mswHttp.get(`${BASE}/meals`, () => HttpResponse.json([])),
      mswHttp.get(`${BASE}/me`, () =>
        HttpResponse.json(
          meDto({ target_kcal: 2000, macro_carb_pct: 50, macro_protein_pct: 25, macro_fat_pct: 25 }),
        ),
      ),
    )

    const home = useHome()
    await home.load()

    expect(home.todayTotal.value.goalKcal).toBe(2000)
    const carbMacro = home.todayTotal.value.macros.find((m) => m.key === 'carb')
    expect(carbMacro).toBeDefined()
    // 2000 * 50% / 4 kcal/g = 250g
    expect(carbMacro!.goal).toBe(250)
  })

  it('케이스 (d) 에러 상태: error non-null, isLoading false', async () => {
    server.use(
      mswHttp.get(`${BASE}/meals`, () => HttpResponse.json({ error: 'internal' }, { status: 500 })),
      mswHttp.get(`${BASE}/me`, () => HttpResponse.json(meDto())),
    )

    const home = useHome()
    await home.load()

    expect(home.error.value).not.toBeNull()
    expect(home.isLoading.value).toBe(false)
  })

  it('케이스 (e) 최근 끼니: /me/photos 응답이 recentMeals로 매핑된다', async () => {
    server.use(
      mswHttp.get(`${BASE}/meals`, () => HttpResponse.json([])),
      mswHttp.get(`${BASE}/me`, () => HttpResponse.json(meDto())),
      mswHttp.get(`${BASE}/me/photos`, () =>
        HttpResponse.json({
          items: [
            {
              id: 21,
              slot: 'lunch',
              slot_label: null,
              photo_url: 'https://example.test/a.jpg',
              status: 'done',
              eaten_at: '2026-06-24T12:30:00',
              kcal: 540,
              carb_g: 60,
              protein_g: 30,
              fat_g: 15,
            },
          ],
          next_cursor: null,
        }),
      ),
    )

    const home = useHome()
    await home.load()
    // recentMeals는 fire-and-forget fetch라 load() 이후 해소를 기다린다.
    await vi.waitFor(() => expect(home.recentMeals.value).toHaveLength(1))

    expect(home.recentMeals.value[0]).toMatchObject({
      id: 21,
      slotLabelKo: '점심',
      kcal: 540,
      dateLabel: '6/24',
      timeLabel: '12:30',
      photoUrl: 'https://example.test/a.jpg',
    })
    expect(home.recentError.value).toBe(false)
  })

  it('케이스 (f) 최근 끼니 실패: recentError=true, recentMeals 빈 배열, 메인 error null', async () => {
    server.use(
      mswHttp.get(`${BASE}/meals`, () => HttpResponse.json([])),
      mswHttp.get(`${BASE}/me`, () => HttpResponse.json(meDto())),
      mswHttp.get(`${BASE}/me/photos`, () =>
        HttpResponse.json({ error: 'internal' }, { status: 500 }),
      ),
    )

    const home = useHome()
    await home.load()
    await vi.waitFor(() => expect(home.recentError.value).toBe(true))

    expect(home.recentMeals.value).toEqual([])
    expect(home.error.value).toBeNull()
  })

  it('케이스 (g) 일일 인사이트 성공: dailyInsight에 텍스트 노출', async () => {
    server.use(
      mswHttp.get(`${BASE}/meals`, () => HttpResponse.json([])),
      mswHttp.get(`${BASE}/me`, () => HttpResponse.json(meDto())),
      mswHttp.get(`${BASE}/insights`, () =>
        HttpResponse.json({
          daily: '오늘 단백질이 목표의 82%입니다.',
          weekly: '주간 인사이트.',
          monthly: '월간 인사이트.',
          generated_at: '2026-06-24T09:00:00',
        }),
      ),
    )

    const home = useHome()
    await home.load()
    await flushPromises()

    expect(home.dailyInsight.value).toBe('오늘 단백질이 목표의 82%입니다.')
    expect(home.insightError.value).toBe(false)
    expect(home.insightLoading.value).toBe(false)
  })

  it('케이스 (h) 인사이트 502: insightError=true, 나머지 로딩 영향 없음', async () => {
    server.use(
      mswHttp.get(`${BASE}/meals`, () => HttpResponse.json([])),
      mswHttp.get(`${BASE}/me`, () => HttpResponse.json(meDto())),
      mswHttp.get(`${BASE}/insights`, () =>
        HttpResponse.json({ title: 'AI 응답 생성에 실패했습니다' }, { status: 502 }),
      ),
    )

    const home = useHome()
    await home.load()
    await flushPromises()

    expect(home.insightError.value).toBe(true)
    expect(home.insightLoading.value).toBe(false)
    // 인사이트 실패가 끼니/목표 로딩에 영향 없어야 한다.
    expect(home.error.value).toBeNull()
    expect(home.isLoading.value).toBe(false)
  })

  it('케이스 (i) analysisDoneTick 증가 시 load() 재실행 — 홈 목록 자동 갱신 (#29 버그 #2)', async () => {
    // 1단계: 초기에는 빈 목록.
    server.use(
      mswHttp.get(`${BASE}/meals`, () => HttpResponse.json([])),
      mswHttp.get(`${BASE}/me`, () => HttpResponse.json(meDto())),
    )
    const home = useHome()
    await home.load()
    await flushPromises()
    expect(home.meals.value).toHaveLength(0)

    // 2단계: BE가 분석 완료 후 done 끼니를 반환하도록 MSW 재정의.
    server.use(
      mswHttp.get(`${BASE}/meals`, () =>
        HttpResponse.json([
          mealSummaryDto({ id: 10, slot: 'lunch', eaten_at: '2026-06-16T12:30:00', kcal: 700 }),
        ]),
      ),
    )

    // 3단계: 스낵바가 done 전이 시 호출하는 markAnalysisDone()을 직접 호출 → tick 증가 → watch 발동.
    useCaptureStore().markAnalysisDone()
    await flushPromises()

    // load()가 재실행되어 새 끼니 1건이 보여야 한다.
    expect(home.meals.value).toHaveLength(1)
    expect(home.meals.value[0]!.id).toBe(10)
  })
})
