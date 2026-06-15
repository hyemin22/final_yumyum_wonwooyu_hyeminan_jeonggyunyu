/**
 * MealResultPage — 분析 결과 화면 통합 테스트 (실 MSW).
 * 이슈 #3 커밋 3: placeholder 교체 검증.
 *   - done 상태: 항목 리스트·영양 표시
 *   - analyzing 상태: "분석 중" 메시지
 *   - 404: NOT_FOUND 메시지
 *   - 403: FORBIDDEN 메시지
 */
import { describe, it, expect, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia, type Pinia } from 'pinia'
import { createRouter, createMemoryHistory } from 'vue-router'
import { http, HttpResponse } from 'msw'
import { server } from '@/mocks/server'
import MealResultPage from '../pages/MealResultPage.vue'

const BASE = 'http://localhost:3000'

/** 50ms setTimeout — axios 요청 인터셉터 async 사이클 소진용 (RecipeDetailPage.spec.ts 패턴) */
const settle = () => new Promise<void>((r) => setTimeout(r, 50))

const stub = { template: '<div />' }

function mealDto(overrides: Record<string, unknown> = {}) {
  return {
    id: 1,
    slot: 'lunch',
    slot_label: null,
    photo_url: null,
    status: 'done',
    eaten_at: '2026-06-10T12:30:00',
    kcal: 310,
    carb_g: 68,
    protein_g: 6,
    fat_g: 2,
    items: [
      {
        id: 1,
        food_id: null,
        name: '현미밥',
        grams: 210,
        kcal: 310,
        carb_g: 68,
        protein_g: 6,
        fat_g: 2,
        is_ai_estimated: true,
      },
    ],
    ...overrides,
  }
}

function makeRouter() {
  return createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/home', name: 'home', component: stub },
      { path: '/meals/:id', name: 'meal-result', component: MealResultPage, props: true },
    ],
  })
}

async function mountPage(pinia: Pinia, id = '1') {
  const router = makeRouter()
  await router.push(`/meals/${id}`)
  await router.isReady()
  const wrapper = mount(MealResultPage, {
    props: { id },
    global: { plugins: [router, pinia] },
  })
  await settle()
  return wrapper
}

describe('MealResultPage — 분석 완료(done)', () => {
  let pinia: ReturnType<typeof createPinia>
  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('항목 이름·영양·총 영양·AI 배지를 표시한다', async () => {
    server.use(http.get(`${BASE}/meals/1`, () => HttpResponse.json(mealDto())))

    const wrapper = await mountPage(pinia, '1')
    expect(wrapper.text()).toContain('현미밥')
    expect(wrapper.text()).toContain('210g')
    expect(wrapper.text()).toContain('AI 추정')
    expect(wrapper.text()).toContain('310')   // kcal
    expect(wrapper.text()).toContain('68')    // carb
    expect(wrapper.text()).toContain('점심')
    expect(wrapper.text()).toContain('12:30')
  })

  it('"수정하기" 버튼이 존재한다(커밋 4 실연결 진입점)', async () => {
    server.use(http.get(`${BASE}/meals/1`, () => HttpResponse.json(mealDto())))

    const wrapper = await mountPage(pinia, '1')
    expect(wrapper.text()).toContain('수정하기')
  })
})

describe('MealResultPage — 분析 미완(analyzing)', () => {
  let pinia: ReturnType<typeof createPinia>
  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('"분석 중" 메시지를 보여준다', async () => {
    server.use(
      http.get(`${BASE}/meals/1`, () => HttpResponse.json(mealDto({ status: 'analyzing' }))),
    )

    const wrapper = await mountPage(pinia, '1')
    expect(wrapper.text()).toContain('분석 중')
  })
})

describe('MealResultPage — 분析 실패(failed)', () => {
  let pinia: ReturnType<typeof createPinia>
  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('"분석에 실패했습니다" 메시지를 보여준다', async () => {
    server.use(
      http.get(`${BASE}/meals/1`, () => HttpResponse.json(mealDto({ status: 'failed' }))),
    )

    const wrapper = await mountPage(pinia, '1')
    expect(wrapper.text()).toContain('분석에 실패했습니다')
  })
})

describe('MealResultPage — 접근 오류', () => {
  let pinia: ReturnType<typeof createPinia>
  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('404 → "찾을 수 없습니다" 메시지', async () => {
    server.use(
      http.get(`${BASE}/meals/999`, () =>
        HttpResponse.json({ code: 'NOT_FOUND', detail: '없음' }, { status: 404 }),
      ),
    )

    const wrapper = await mountPage(pinia, '999')
    expect(wrapper.text()).toContain('찾을 수 없습니다')
  })

  it('403 → "접근 권한" 메시지', async () => {
    server.use(
      http.get(`${BASE}/meals/1`, () =>
        HttpResponse.json({ code: 'FORBIDDEN', detail: '권한 없음' }, { status: 403 }),
      ),
    )

    const wrapper = await mountPage(pinia, '1')
    expect(wrapper.text()).toContain('접근 권한')
  })
})
