import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { ref } from 'vue'
import { setActivePinia, createPinia, type Pinia } from 'pinia'
import { createRouter, createWebHistory, type Router } from 'vue-router'
import { server } from '@/mocks/server'
import { http, HttpResponse } from 'msw'
import FeedPage from '../FeedPage.vue'
import type { RecipeListItem } from '../../api'

// dropdown variant의 필터 패널은 isDesktop=true 일 때 인라인 포버로 렌더 → 테스트에서 찾을 수 있음.
// (isDesktop=false면 BottomSheet Teleport → #overlays 에 렌더 → wrapper에서 접근 불가)
vi.mock('@/shared/composables/useDeviceLayout', () => ({
  useDeviceLayout: () => ({ isDesktop: ref(true) }),
}))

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

const TAGS = {
  items: [
    { id: 1, name: '한식', recipe_count: 4 },
    { id: 2, name: '간단', recipe_count: 3 },
  ],
}

function makeRouter() {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/feed', name: 'feed', component: FeedPage },
      { path: '/feed/search', name: 'feed-search', component: { template: '<div/>' } },
      { path: '/recipes/:id', name: 'recipe-detail', component: { template: '<div/>' } },
      { path: '/home', name: 'home', component: { template: '<div/>' } },
      { path: '/capture', name: 'capture', component: { template: '<div/>' } },
      { path: '/recommend', name: 'recommend', component: { template: '<div/>' } },
      { path: '/me', name: 'me', component: { template: '<div/>' } },
    ],
  })
}

async function mountFeed(router: Router, pinia: Pinia) {
  await router.push('/feed')
  const wrapper = mount(FeedPage, { global: { plugins: [router, pinia] } })
  await new Promise((r) => setTimeout(r, 50))
  return wrapper
}

const flush = () => new Promise((r) => setTimeout(r, 50))

describe('FeedPage', () => {
  let pinia: Pinia

  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
    IOStub.lastCallback = null
    server.use(http.get(`${BASE}/tags`, () => HttpResponse.json(TAGS)))
  })

  it('목록을 카드로 렌더한다', async () => {
    server.use(
      http.get(`${BASE}/recipes`, () =>
        HttpResponse.json({
          items: [recipeItem(1, '김치찌개'), recipeItem(2, '계란볶음밥')],
          next_cursor: null,
        }),
      ),
    )

    const wrapper = await mountFeed(makeRouter(), pinia)

    expect(wrapper.text()).toContain('김치찌개')
    expect(wrapper.text()).toContain('계란볶음밥')
  })

  it('난이도 칩 토글 시 difficulties로 재요청하고 route query에 반영한다', async () => {
    const requested: string[] = []
    server.use(
      http.get(`${BASE}/recipes`, ({ request }) => {
        requested.push(new URL(request.url).searchParams.get('difficulties') ?? '')
        return HttpResponse.json({ items: [recipeItem(1, '김치찌개')], next_cursor: null })
      }),
    )

    const router = makeRouter()
    const wrapper = await mountFeed(router, pinia)

    // dropdown variant: 필터 패널을 열어야 난이도 칩이 노출됨 (isDesktop=true → 인라인 포버)
    const filterBtn = wrapper.find('button[aria-expanded]')
    await filterBtn!.trigger('click')
    await flush()

    const easyChip = wrapper
      .findAll('button')
      .find((b) => b.text() === '쉬움')
    await easyChip!.trigger('click')
    await flush()

    expect(router.currentRoute.value.query.difficulties).toBe('easy')
    expect(requested[requested.length - 1]).toBe('easy')
  })

  it('센티널 교차 시 next_cursor로 다음 페이지를 누적한다', async () => {
    server.use(
      http.get(`${BASE}/recipes`, ({ request }) => {
        const cursor = new URL(request.url).searchParams.get('cursor')
        return cursor === 'c1'
          ? HttpResponse.json({ items: [recipeItem(3, '비빔국수')], next_cursor: null })
          : HttpResponse.json({
              items: [recipeItem(1, '김치찌개'), recipeItem(2, '계란볶음밥')],
              next_cursor: 'c1',
            })
      }),
    )

    const wrapper = await mountFeed(makeRouter(), pinia)

    IOStub.lastCallback!(
      [{ isIntersecting: true } as IntersectionObserverEntry],
      {} as IntersectionObserver,
    )
    await flush()

    expect(wrapper.text()).toContain('김치찌개')
    expect(wrapper.text()).toContain('비빔국수')
  })

  it('카드 클릭 시 상세로 push한다', async () => {
    server.use(
      http.get(`${BASE}/recipes`, () =>
        HttpResponse.json({ items: [recipeItem(7, '제육볶음')], next_cursor: null }),
      ),
    )

    const router = makeRouter()
    const wrapper = await mountFeed(router, pinia)

    const card = wrapper.findAll('button').find((b) => b.text().includes('제육볶음'))
    await card!.trigger('click')
    await flush()

    expect(router.currentRoute.value.path).toBe('/recipes/7')
  })

  it('목록 조회 실패 시 에러 상태를 표시한다', async () => {
    server.use(
      http.get(`${BASE}/recipes`, () =>
        HttpResponse.json({ code: 'INTERNAL_ERROR', detail: '서버 오류' }, { status: 500 }),
      ),
    )

    const wrapper = await mountFeed(makeRouter(), pinia)

    expect(wrapper.text()).toContain('레시피를 불러오지 못했습니다.')
    expect(wrapper.text()).toContain('다시 시도')
  })
})
