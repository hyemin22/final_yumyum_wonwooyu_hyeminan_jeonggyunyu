import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia, type Pinia } from 'pinia'
import { createRouter, createWebHistory, type Router } from 'vue-router'
import { server } from '@/mocks/server'
import { http, HttpResponse } from 'msw'
import SavedRecipesPage from '../SavedRecipesPage.vue'
import type { RecipeListItem } from '@/features/recipe/api'

const BASE = 'http://localhost:3000'

// jsdom에는 IntersectionObserver가 없음 — 콜백을 잡아 수동 트리거한다
class IOStub implements IntersectionObserver {
  static lastCallback: IntersectionObserverCallback | null = null
  root = null
  rootMargin = ''
  scrollMargin = ''
  thresholds = []
  constructor(cb: IntersectionObserverCallback) {
    IOStub.lastCallback = cb
  }
  observe() {}
  unobserve() {}
  disconnect() {}
  takeRecords(): IntersectionObserverEntry[] {
    return []
  }
}
vi.stubGlobal('IntersectionObserver', IOStub)

function recipeItem(id: number, title: string): RecipeListItem {
  return {
    id,
    title,
    thumbnail_url: null,
    source: 'youtube',
    duration_sec: 300,
    cook_minutes: 10,
    difficulty: 'easy',
    kcal: 500,
    save_count: 3,
    tags: ['한식'],
    created_at: '2026-06-01T00:00:00',
  }
}

function makeRouter() {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/me/saved', name: 'me-saved', component: SavedRecipesPage },
      { path: '/feed', name: 'feed', component: { template: '<div/>' } },
      { path: '/recipes/:id', name: 'recipe-detail', component: { template: '<div/>' } },
    ],
  })
}

async function mountSaved(router: Router, pinia: Pinia) {
  await router.push('/me/saved')
  const wrapper = mount(SavedRecipesPage, { global: { plugins: [router, pinia] } })
  await new Promise((r) => setTimeout(r, 50))
  return wrapper
}

const flush = () => new Promise((r) => setTimeout(r, 50))

describe('SavedRecipesPage', () => {
  let pinia: Pinia

  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
    IOStub.lastCallback = null
  })

  it('저장 목록을 카드로 렌더한다', async () => {
    server.use(
      http.get(`${BASE}/me/saved`, () =>
        HttpResponse.json({
          items: [recipeItem(1, '김치찌개'), recipeItem(2, '계란볶음밥')],
          next_cursor: null,
        }),
      ),
    )

    const wrapper = await mountSaved(makeRouter(), pinia)

    expect(wrapper.text()).toContain('김치찌개')
    expect(wrapper.text()).toContain('계란볶음밥')
  })

  it('정렬 변경 시 sort로 재요청하고 route query에 반영한다 (기본 recent는 파라미터 생략)', async () => {
    const requested: (string | null)[] = []
    server.use(
      http.get(`${BASE}/me/saved`, ({ request }) => {
        requested.push(new URL(request.url).searchParams.get('sort'))
        return HttpResponse.json({ items: [recipeItem(1, '김치찌개')], next_cursor: null })
      }),
    )

    const router = makeRouter()
    const wrapper = await mountSaved(router, pinia)

    expect(requested[0]).toBeNull()

    await wrapper.find('select[aria-label="정렬"]').setValue('popular')
    await flush()

    expect(router.currentRoute.value.query.sort).toBe('popular')
    expect(requested[requested.length - 1]).toBe('popular')
  })

  it('센티널 교차 시 next_cursor로 다음 페이지를 누적한다', async () => {
    server.use(
      http.get(`${BASE}/me/saved`, ({ request }) => {
        const cursor = new URL(request.url).searchParams.get('cursor')
        return cursor === 'c1'
          ? HttpResponse.json({ items: [recipeItem(3, '비빔국수')], next_cursor: null })
          : HttpResponse.json({
              items: [recipeItem(1, '김치찌개'), recipeItem(2, '계란볶음밥')],
              next_cursor: 'c1',
            })
      }),
    )

    const wrapper = await mountSaved(makeRouter(), pinia)

    IOStub.lastCallback!(
      [{ isIntersecting: true } as IntersectionObserverEntry],
      {} as IntersectionObserver,
    )
    await flush()

    expect(wrapper.text()).toContain('김치찌개')
    expect(wrapper.text()).toContain('비빔국수')
  })

  it('빈 목록이면 레시피 탐색 CTA를 표시하고 클릭 시 /feed로 이동한다', async () => {
    server.use(
      http.get(`${BASE}/me/saved`, () =>
        HttpResponse.json({ items: [], next_cursor: null }),
      ),
    )

    const router = makeRouter()
    const wrapper = await mountSaved(router, pinia)

    expect(wrapper.text()).toContain('저장한 레시피가 없어요.')
    const cta = wrapper.findAll('button').find((b) => b.text() === '레시피 탐색')
    await cta!.trigger('click')
    await flush()

    expect(router.currentRoute.value.path).toBe('/feed')
  })

  it('목록 조회 실패 시 에러 상태를 표시한다', async () => {
    server.use(
      http.get(`${BASE}/me/saved`, () =>
        HttpResponse.json({ code: 'INTERNAL_ERROR', detail: '서버 오류' }, { status: 500 }),
      ),
    )

    const wrapper = await mountSaved(makeRouter(), pinia)

    expect(wrapper.text()).toContain('저장한 레시피를 불러오지 못했습니다.')
    expect(wrapper.text()).toContain('다시 시도')
  })

  it('/me/summary saved_count를 헤더 총계에 표시한다 (items.length 아님)', async () => {
    server.use(
      http.get(`${BASE}/me/summary`, () =>
        HttpResponse.json({
          streak_days: 3,
          photo_count: 0,
          video_count: 0,
          saved_count: 99,
          story_count: 0,
        }),
      ),
      http.get(`${BASE}/me/saved`, () =>
        HttpResponse.json({
          items: [recipeItem(1, '김치찌개'), recipeItem(2, '계란볶음밥')],
          next_cursor: null,
        }),
      ),
    )

    const wrapper = await mountSaved(makeRouter(), pinia)

    // 헤더 총계는 items.length(2)가 아닌 saved_count(99) 값을 사용해야 한다
    expect(wrapper.text()).toContain('총 99개')
    expect(wrapper.text()).not.toContain('총 2개')
  })
})
