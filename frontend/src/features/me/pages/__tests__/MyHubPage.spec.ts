import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia, type Pinia } from 'pinia'
import { createRouter, createWebHistory, type Router } from 'vue-router'
import { http, HttpResponse } from 'msw'
import { server } from '@/mocks/server'
import MyHubPage from '../MyHubPage.vue'

const BASE = 'http://localhost:3000'

function makeRouter() {
  const stub = { template: '<div />' }
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/me', component: MyHubPage },
      { path: '/me/photos', component: stub },
      { path: '/me/saved', component: stub },
      { path: '/me/recipes', component: stub },
      { path: '/me/stories', component: stub },
      { path: '/me/settings', component: stub },
      { path: '/me/settings/account', component: stub },
    ],
  })
}

async function mountPage(router: Router, pinia: Pinia) {
  await router.push('/me')
  const wrapper = mount(MyHubPage, {
    global: {
      plugins: [router, pinia],
    },
  })
  await flush()
  return wrapper
}

async function flush() {
  for (let index = 0; index < 4; index += 1) {
    await flushPromises()
    await new Promise<void>((resolve) => setTimeout(resolve, 0))
    await flushPromises()
  }
}

describe('MyHubPage', () => {
  let pinia: Pinia

  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
    // Date만 fake → selectedMonth 초기화 시 new Date()가 고정 날짜 반환
    // setTimeout/setImmediate는 real 유지 → MSW 응답 전달이 정상 동작
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(new Date('2026-05-16T09:00:00+09:00'))
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('월간 통계 3개 API 데이터를 본문에 렌더링한다', async () => {
    server.use(
      http.get(`${BASE}/summaries/monthly`, () =>
        HttpResponse.json({
          year: 2026,
          month: 5,
          recorded_days: 24,
          total: {
            kcal_total: 34080,
            carb: { grams: 4008, actual_pct: 47, target_pct: 50 },
            protein: { grams: 1392, actual_pct: 29, target_pct: 30 },
            fat: { grams: 912, actual_pct: 24, target_pct: 20 },
          },
          average: {
            kcal_total: 1420,
            carb: { grams: 167, actual_pct: 47, target_pct: 50 },
            protein: { grams: 58, actual_pct: 29, target_pct: 30 },
            fat: { grams: 38, actual_pct: 24, target_pct: 20 },
          },
          balance_score: 81,
          calendar: [],
          six_month_trend: [
            { year: 2025, month: 12, kcal_achievement_rate: 42, balance_score: 58 },
            { year: 2026, month: 1, kcal_achievement_rate: 55, balance_score: 59 },
            { year: 2026, month: 2, kcal_achievement_rate: 64, balance_score: 64 },
            { year: 2026, month: 3, kcal_achievement_rate: 70, balance_score: 68 },
            { year: 2026, month: 4, kcal_achievement_rate: 75, balance_score: 72 },
            { year: 2026, month: 5, kcal_achievement_rate: 90, balance_score: 81 },
          ],
        }),
      ),
      http.get(`${BASE}/stats/top-foods`, () =>
        HttpResponse.json({
          items: [
            { rank: 1, food_id: 1, name: '닭가슴살', meal_count: 14 },
            { rank: 2, food_id: 2, name: '현미밥', meal_count: 12 },
          ],
        }),
      ),
      http.get(`${BASE}/stats/meal-times`, () =>
        HttpResponse.json({
          items: [
            { slot: 'breakfast', average_time: '08:20', meal_count: 12 },
            { slot: 'lunch', average_time: '12:45', meal_count: 20 },
            { slot: 'dinner', average_time: '19:30', meal_count: 18 },
          ],
        }),
      ),
    )

    const wrapper = await mountPage(makeRouter(), pinia)
    await wrapper.find('button[aria-label="이전 달"]').trigger('click')
    await flush()

    expect(wrapper.text()).toContain('2026년 4월')
    expect(wrapper.text()).toContain('1,420')
    expect(wrapper.text()).toContain('닭가슴살')
    expect(wrapper.text()).toContain('08:20')
    expect(wrapper.text()).toContain('탄수')
    expect(wrapper.find('svg[aria-label="6개월 추이 꺾은선 그래프"]').exists()).toBe(true)
  })

  it('좌우 화살표 클릭 시 월이 변경되고 3개 API를 다시 호출한다', async () => {
    const requested: string[] = []

    server.use(
      http.get(`${BASE}/summaries/monthly`, ({ request }) => {
        const url = new URL(request.url)
        requested.push(`summary:${url.searchParams.get('year')}-${url.searchParams.get('month')}`)
        return HttpResponse.json({
          year: Number(url.searchParams.get('year')),
          month: Number(url.searchParams.get('month')),
          recorded_days: 1,
          total: {
            kcal_total: 1500,
            carb: { grams: 180, actual_pct: 48, target_pct: 50 },
            protein: { grams: 60, actual_pct: 28, target_pct: 30 },
            fat: { grams: 35, actual_pct: 24, target_pct: 20 },
          },
          average: {
            kcal_total: 1500,
            carb: { grams: 180, actual_pct: 48, target_pct: 50 },
            protein: { grams: 60, actual_pct: 28, target_pct: 30 },
            fat: { grams: 35, actual_pct: 24, target_pct: 20 },
          },
          balance_score: 72,
          calendar: [],
          six_month_trend: [],
        })
      }),
      http.get(`${BASE}/stats/top-foods`, ({ request }) => {
        const url = new URL(request.url)
        requested.push(`foods:${url.searchParams.get('year')}-${url.searchParams.get('month')}`)
        return HttpResponse.json({ items: [] })
      }),
      http.get(`${BASE}/stats/meal-times`, ({ request }) => {
        const url = new URL(request.url)
        requested.push(`times:${url.searchParams.get('year')}-${url.searchParams.get('month')}`)
        return HttpResponse.json({ items: [] })
      }),
    )

    const wrapper = await mountPage(makeRouter(), pinia)
    requested.length = 0

    await wrapper.find('button[aria-label="이전 달"]').trigger('click')
    await flush()

    expect(wrapper.text()).toContain('2026년 4월')
    expect(requested).toEqual(['summary:2026-4', 'foods:2026-4', 'times:2026-4'])
  })

  it('기록이 없는 달은 빈 상태를 그레이스풀하게 보여준다', async () => {
    server.use(
      http.get(`${BASE}/summaries/monthly`, () =>
        HttpResponse.json({
          year: 2026,
          month: 6,
          recorded_days: 0,
          total: {
            kcal_total: 0,
            carb: { grams: 0, actual_pct: 0, target_pct: 50 },
            protein: { grams: 0, actual_pct: 0, target_pct: 30 },
            fat: { grams: 0, actual_pct: 0, target_pct: 20 },
          },
          average: {
            kcal_total: 0,
            carb: { grams: 0, actual_pct: 0, target_pct: 50 },
            protein: { grams: 0, actual_pct: 0, target_pct: 30 },
            fat: { grams: 0, actual_pct: 0, target_pct: 20 },
          },
          balance_score: null,
          calendar: [],
          six_month_trend: [
            { year: 2026, month: 1, kcal_achievement_rate: 62, balance_score: 58 },
            { year: 2026, month: 2, kcal_achievement_rate: 71, balance_score: 63 },
            { year: 2026, month: 3, kcal_achievement_rate: 74, balance_score: 66 },
            { year: 2026, month: 4, kcal_achievement_rate: 78, balance_score: 70 },
            { year: 2026, month: 5, kcal_achievement_rate: 81, balance_score: 73 },
            { year: 2026, month: 6, kcal_achievement_rate: null, balance_score: null },
          ],
        }),
      ),
      http.get(`${BASE}/stats/top-foods`, () => HttpResponse.json({ items: [] })),
      http.get(`${BASE}/stats/meal-times`, () =>
        HttpResponse.json({
          items: [
            { slot: 'breakfast', average_time: null, meal_count: 0 },
            { slot: 'lunch', average_time: null, meal_count: 0 },
            { slot: 'dinner', average_time: null, meal_count: 0 },
          ],
        }),
      ),
    )

    vi.setSystemTime(new Date('2026-06-16T09:00:00+09:00'))
    const wrapper = await mountPage(makeRouter(), pinia)

    expect(wrapper.text()).toContain('아직 이번 달에 기록된 식사가 없어 평균, 상위 음식, 식사 시간대가 비어 있어요.')
    expect(wrapper.text()).toContain('이번 달에 집계된 음식이 아직 없어요.')
    expect(wrapper.text()).toContain('영양 비율을 계산할 기록이 아직 없어요.')
  })

  it('전역 MSW 핸들러만으로 월간 통계 대시보드가 렌더된다', async () => {
    // server.use() 오버라이드 없이 전역 핸들러(buildMonthlySummary / buildTopFoods / buildMealTimes)로 렌더.
    // 전역 핸들러가 제거되거나 깨지면 이 테스트가 실패한다.
    const wrapper = await mountPage(makeRouter(), pinia)

    expect(wrapper.text()).toContain('2026년 5월')
    expect(wrapper.text()).toContain('1,420') // buildMonthlySummary: average.kcal_total
    expect(wrapper.text()).toContain('닭가슴살') // buildTopFoods: rank 1
    expect(wrapper.text()).toContain('07:45') // buildMealTimes: breakfast average_time
    expect(wrapper.find('svg[aria-label="6개월 추이 꺾은선 그래프"]').exists()).toBe(true)
  })

  it('당월이면 월간 인사이트 카드를 렌더링한다 (#34)', async () => {
    // 전역 stats 핸들러 그대로 사용 — /insights만 오버라이드
    server.use(
      http.get(`${BASE}/insights`, () =>
        HttpResponse.json({
          daily: '일일 인사이트.',
          weekly: '주간 인사이트.',
          monthly: '이번 달 식단 균형이 꾸준히 향상되고 있습니다.',
          generated_at: '2026-05-16T09:00:00',
        }),
      ),
    )

    const wrapper = await mountPage(makeRouter(), pinia)

    expect(wrapper.text()).toContain('AI 코치')
    expect(wrapper.text()).toContain('이번 달 식단 균형이 꾸준히 향상되고 있습니다.')
  })

  it('이전 달로 이동하면 월간 인사이트 카드를 제거하고 /insights를 호출하지 않는다 (#34)', async () => {
    const insightCallCount = { count: 0 }

    // 전역 stats 핸들러 그대로 사용 — /insights만 오버라이드
    server.use(
      http.get(`${BASE}/insights`, () => {
        insightCallCount.count++
        return HttpResponse.json({
          daily: '일일.',
          weekly: '주간.',
          monthly: '당월 인사이트 텍스트.',
          generated_at: '2026-05-16T09:00:00',
        })
      }),
    )

    const wrapper = await mountPage(makeRouter(), pinia)

    // 당월: 인사이트 카드 표시
    expect(wrapper.text()).toContain('당월 인사이트 텍스트.')

    const callsAtMount = insightCallCount.count
    expect(callsAtMount).toBeGreaterThan(0)

    await wrapper.find('button[aria-label="이전 달"]').trigger('click')
    await flush()

    // 이전 달로 이동: 인사이트 카드 제거, /insights 추가 미호출
    expect(wrapper.text()).not.toContain('당월 인사이트 텍스트.')
    expect(wrapper.text()).not.toContain('AI 코치')
    expect(insightCallCount.count).toBe(callsAtMount)
  })
})
