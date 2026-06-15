/**
 * photoAnalysisEdit.spec.ts — 편집 모드 통합 테스트 (이슈 #3 커밋 4).
 *
 * MealResultPage를 마운트하고 "수정하기" 클릭 → 편집 UI → PATCH/DELETE 흐름을
 * 실 MSW 핸들러(+ 테스트별 오버라이드)로 검증한다.
 *
 * 4가지 시나리오:
 *   ① 편집 모드 진입: grams 입력 필드·"완료" 버튼 출현
 *   ② grams blur → PATCH → 항목 grams 갱신
 *   ③ PATCH 실패 → grams 원복 + 오류 메시지
 *   ④ 삭제 버튼 → DELETE → 목록에서 항목 제거
 */
import { describe, it, expect, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia, type Pinia } from 'pinia'
import { createRouter, createMemoryHistory } from 'vue-router'
import { http, HttpResponse } from 'msw'
import { server } from '@/mocks/server'
import MealResultPage from '../pages/MealResultPage.vue'

const BASE = 'http://localhost:3000'

/** axios 인터셉터 async 사이클 소진 (RecipeDetailPage.spec.ts 패턴) */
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

/** "수정하기" 버튼을 찾아 클릭하여 편집 모드로 진입한다 */
async function enterEditMode(wrapper: ReturnType<typeof mount>) {
  const editBtn = wrapper.findAll('button').find((b) => b.text().trim() === '수정하기')!
  await editBtn.trigger('click')
}

describe('MealResultPage — 편집 모드 진입', () => {
  let pinia: ReturnType<typeof createPinia>
  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('"수정하기" 클릭 → grams 입력 필드·"완료" 버튼이 나타난다', async () => {
    server.use(http.get(`${BASE}/meals/1`, () => HttpResponse.json(mealDto())))

    const wrapper = await mountPage(pinia)
    await enterEditMode(wrapper)

    expect(wrapper.find('input[type="number"]').exists()).toBe(true)
    expect(wrapper.text()).toContain('완료')
    expect(wrapper.text()).toContain('음식 추가')
  })
})

describe('MealResultPage — 편집: grams 수정', () => {
  let pinia: ReturnType<typeof createPinia>
  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('grams blur → PATCH → 항목 grams 갱신', async () => {
    server.use(
      http.get(`${BASE}/meals/1`, () => HttpResponse.json(mealDto())),
      http.patch(`${BASE}/meals/1/items/1`, async ({ request }) => {
        const body = (await request.json()) as { grams: number }
        return HttpResponse.json({
          id: 1,
          food_id: null,
          name: '현미밥',
          grams: body.grams,
          kcal: 310,
          carb_g: 68,
          protein_g: 6,
          fat_g: 2,
          is_ai_estimated: true,
        })
      }),
    )

    const wrapper = await mountPage(pinia)
    await enterEditMode(wrapper)

    const input = wrapper.find('input[aria-label="현미밥 grams"]')
    await input.setValue('300')
    await input.trigger('blur')
    await settle()

    expect((input.element as HTMLInputElement).value).toBe('300')
  })

  it('PATCH 실패 → grams 원복 + 오류 메시지', async () => {
    server.use(
      http.get(`${BASE}/meals/1`, () => HttpResponse.json(mealDto())),
      http.patch(`${BASE}/meals/1/items/1`, () =>
        HttpResponse.json({ code: 'SERVER_ERROR', detail: '서버 오류' }, { status: 500 }),
      ),
    )

    const wrapper = await mountPage(pinia)
    await enterEditMode(wrapper)

    const input = wrapper.find('input[aria-label="현미밥 grams"]')
    await input.setValue('300')
    await input.trigger('blur')
    await settle()

    // grams 입력이 원래 값(210)으로 원복된다
    expect((input.element as HTMLInputElement).value).toBe('210')
    expect(wrapper.text()).toContain('수정에 실패했습니다')
  })
})

describe('MealResultPage — 편집: 항목 삭제', () => {
  let pinia: ReturnType<typeof createPinia>
  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('삭제 버튼 클릭 → DELETE → 목록에서 제거 + 빈 상태 표시', async () => {
    server.use(
      http.get(`${BASE}/meals/1`, () => HttpResponse.json(mealDto())),
      http.delete(`${BASE}/meals/1/items/1`, () => new HttpResponse(null, { status: 204 })),
    )

    const wrapper = await mountPage(pinia)
    await enterEditMode(wrapper)

    const deleteBtn = wrapper.find('button[aria-label="현미밥 삭제"]')
    await deleteBtn.trigger('click')
    await settle()

    expect(wrapper.text()).not.toContain('현미밥')
    expect(wrapper.text()).toContain('음식 항목이 없습니다')
  })
})
