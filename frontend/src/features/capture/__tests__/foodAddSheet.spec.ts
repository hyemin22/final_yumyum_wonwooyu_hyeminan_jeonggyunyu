/**
 * foodAddSheet.spec.ts — 음식 추가 BottomSheet 통합 테스트 (이슈 #3 커밋 5).
 *
 * FoodAddSheet를 직접 마운트하여 검증:
 *   ① open=true 시 검색 입력 필드·초기 가이드 텍스트 표시
 *   ② 검색어 입력(300ms 디바운스) → GET /foods/search → 결과 목록 표시
 *   ③ 빈 검색어는 API 호출을 억제한다
 *   ④ 음식 선택 → POST /meals/:mealId/items → @added·@close 이벤트
 *
 * 타이밍: FeedSearchPage.spec.ts와 동일한 실타이머 + flush(400ms) 패턴.
 */
import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia, type Pinia } from 'pinia'
import { http, HttpResponse } from 'msw'
import { server } from '@/mocks/server'
import FoodAddSheet from '../components/FoodAddSheet.vue'

const BASE = 'http://localhost:3000'

/** 300ms 디바운스 + axios settle 시간을 덮을 여유 있는 대기 */
const flush = (ms = 400) => new Promise<void>((r) => setTimeout(r, ms))

// jsdom에 IntersectionObserver 없음 — 빈 stub으로 대체
class IOStub implements IntersectionObserver {
  root = null
  rootMargin = ''
  readonly scrollMargin = ''
  thresholds = []
  observe() {}
  unobserve() {}
  disconnect() {}
  takeRecords(): IntersectionObserverEntry[] { return [] }
}
vi.stubGlobal('IntersectionObserver', IOStub)

/** Teleport를 인라인으로 렌더해 wrapper.find()가 동작하게 한다 */
const TeleportStub = { template: '<slot />' }

function mountSheet(pinia: Pinia, props: { open: boolean; mealId: number }) {
  return mount(FoodAddSheet, {
    props,
    global: {
      plugins: [pinia],
      stubs: { Teleport: TeleportStub },
    },
  })
}

describe('FoodAddSheet — 초기 상태', () => {
  let pinia: ReturnType<typeof createPinia>
  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('open=true 시 검색 입력·가이드 텍스트가 표시된다', () => {
    const wrapper = mountSheet(pinia, { open: true, mealId: 1 })
    expect(wrapper.find('input[aria-label="음식 이름 검색"]').exists()).toBe(true)
    expect(wrapper.text()).toContain('음식 이름을 입력해 주세요.')
  })
})

describe('FoodAddSheet — 검색', () => {
  let pinia: ReturnType<typeof createPinia>
  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('검색어 입력(300ms 디바운스) → GET /foods/search → 결과 목록 표시', async () => {
    let calls = 0
    server.use(
      http.get(`${BASE}/foods/search`, () => {
        calls++
        return HttpResponse.json({
          items: [
            { id: 1, name: '닭가슴살', brand: null, kcal: 110, carb_g: 0, protein_g: 23, fat_g: 1 },
          ],
          next_cursor: null,
        })
      }),
    )

    const wrapper = mountSheet(pinia, { open: true, mealId: 1 })
    const input = wrapper.find('input[aria-label="음식 이름 검색"]')

    await input.setValue('닭')
    await input.setValue('닭가슴살') // 타이핑 중간 - 디바운스가 이를 취소하고 마지막만 호출
    await flush(400)

    // 300ms 이후 한 번만 호출
    expect(calls).toBe(1)
    expect(wrapper.text()).toContain('닭가슴살')
    expect(wrapper.text()).toContain('110 kcal/100g')
  })

  it('검색 API가 500 에러를 반환하면 에러 메시지를 표시한다', async () => {
    server.use(
      http.get(`${BASE}/foods/search`, () => HttpResponse.json({ code: 'SERVER_ERROR' }, { status: 500 })),
    )

    const wrapper = mountSheet(pinia, { open: true, mealId: 1 })
    const input = wrapper.find('input[aria-label="음식 이름 검색"]')

    await input.setValue('닭가슴살')
    await flush(400)

    expect(wrapper.text()).toContain('검색에 실패했어요.')
    expect(wrapper.text()).not.toContain('검색 결과가 없습니다.')
  })

  it('빈 검색어는 API 호출을 억제한다', async () => {
    let calls = 0
    server.use(
      http.get(`${BASE}/foods/search`, () => {
        calls++
        return HttpResponse.json({ items: [], next_cursor: null })
      }),
    )

    const wrapper = mountSheet(pinia, { open: true, mealId: 1 })
    const input = wrapper.find('input[aria-label="음식 이름 검색"]')

    await input.setValue('닭가슴살')
    await input.setValue('')
    await flush(400)

    expect(calls).toBe(0)
  })
})

describe('FoodAddSheet — 음식 선택', () => {
  let pinia: ReturnType<typeof createPinia>
  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('음식 선택 → POST /meals/:mealId/items → @added·@close 이벤트', async () => {
    server.use(
      http.get(`${BASE}/foods/search`, () =>
        HttpResponse.json({
          items: [
            { id: 1, name: '닭가슴살', brand: null, kcal: 110, carb_g: 0, protein_g: 23, fat_g: 1 },
          ],
          next_cursor: null,
        }),
      ),
      http.post(`${BASE}/meals/1/items`, async ({ request }) => {
        const body = (await request.json()) as { food_id: number; name: string; grams: number }
        return HttpResponse.json(
          {
            id: 99,
            food_id: body.food_id,
            name: body.name,
            grams: body.grams,
            kcal: 110,
            carb_g: 0,
            protein_g: 23,
            fat_g: 1,
            is_ai_estimated: false,
          },
          { status: 201 },
        )
      }),
    )

    const wrapper = mountSheet(pinia, { open: true, mealId: 1 })
    const input = wrapper.find('input[aria-label="음식 이름 검색"]')

    await input.setValue('닭가슴살')
    await flush(400)

    const addBtn = wrapper.find('button[aria-label="닭가슴살 추가"]')
    await addBtn.trigger('click')
    await flush(100)

    const addedEvents = wrapper.emitted('added')
    expect(addedEvents).toBeTruthy()
    expect(wrapper.emitted('close')).toBeTruthy()

    // 추가된 항목 검증
    const addedItem = addedEvents![0]![0] as { name: string; grams: number }
    expect(addedItem.name).toBe('닭가슴살')
    expect(addedItem.grams).toBe(100) // 기본 100g
  })
})
