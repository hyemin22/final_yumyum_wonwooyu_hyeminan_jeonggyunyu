import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia, type Pinia } from 'pinia'
import { createRouter, createWebHistory, type Router } from 'vue-router'
import { server } from '@/mocks/server'
import { http, HttpResponse } from 'msw'
import MyVideosPage from '../MyVideosPage.vue'
import type { MyVideoListItem, MyVideoStatus } from '../../api'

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

function videoItem(
  id: number,
  title: string,
  status: MyVideoStatus = 'live',
  overrides: Partial<MyVideoListItem> = {},
): MyVideoListItem {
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
    status,
    ...overrides,
  }
}

function makeRouter() {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/me/recipes', name: 'me-recipes', component: MyVideosPage },
      { path: '/recipes/:id', name: 'recipe-detail', component: { template: '<div/>' } },
      { path: '/me/videos/import', name: 'me-video-import', component: { template: '<div/>' } },
    ],
  })
}

async function mountVideos(router: Router, pinia: Pinia) {
  await router.push('/me/recipes')
  const wrapper = mount(MyVideosPage, { global: { plugins: [router, pinia] } })
  await new Promise((r) => setTimeout(r, 50))
  return wrapper
}

const flush = () => new Promise((r) => setTimeout(r, 50))

describe('MyVideosPage', () => {
  let pinia: Pinia

  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
    IOStub.lastCallback = null
  })

  it('내 영상 목록을 카드로 렌더한다', async () => {
    server.use(
      http.get(`${BASE}/me/recipes`, () =>
        HttpResponse.json({
          items: [videoItem(1, '닭가슴살 데리야끼'), videoItem(2, '비빔밥')],
          next_cursor: null,
        }),
      ),
    )

    const wrapper = await mountVideos(makeRouter(), pinia)

    expect(wrapper.text()).toContain('닭가슴살 데리야끼')
    expect(wrapper.text()).toContain('비빔밥')
  })

  it('processing/failed 카드는 상태 배지를 표시한다', async () => {
    server.use(
      http.get(`${BASE}/me/recipes`, () =>
        HttpResponse.json({
          items: [
            videoItem(1, '분석중 두부', 'processing', { kcal: null, cook_minutes: null }),
            videoItem(2, '실패한 영상', 'failed', { kcal: null, cook_minutes: null }),
          ],
          next_cursor: null,
        }),
      ),
    )

    const wrapper = await mountVideos(makeRouter(), pinia)

    expect(wrapper.text()).toContain('AI 분석중')
    expect(wrapper.text()).toContain('분석 실패')
  })

  it('live 카드 클릭 시 상세(/recipes/:id)로 이동한다', async () => {
    server.use(
      http.get(`${BASE}/me/recipes`, () =>
        HttpResponse.json({ items: [videoItem(7, '게시된 레시피', 'live')], next_cursor: null }),
      ),
    )

    const router = makeRouter()
    const wrapper = await mountVideos(router, pinia)

    const card = wrapper.findAll('button').find((b) => b.text().includes('게시된 레시피'))
    await card!.trigger('click')
    await flush()

    expect(router.currentRoute.value.path).toBe('/recipes/7')
  })

  it('processing 카드 클릭 시 상세로 이동하지 않는다', async () => {
    server.use(
      http.get(`${BASE}/me/recipes`, () =>
        HttpResponse.json({
          items: [videoItem(8, '분석중 레시피', 'processing', { kcal: null, cook_minutes: null })],
          next_cursor: null,
        }),
      ),
    )

    const router = makeRouter()
    const wrapper = await mountVideos(router, pinia)

    const card = wrapper.findAll('button').find((b) => b.text().includes('분석중 레시피'))
    await card!.trigger('click')
    await flush()

    expect(router.currentRoute.value.path).toBe('/me/recipes')
  })

  it('센티널 교차 시 next_cursor로 다음 페이지를 누적한다', async () => {
    server.use(
      http.get(`${BASE}/me/recipes`, ({ request }) => {
        const cursor = new URL(request.url).searchParams.get('cursor')
        return cursor === 'c1'
          ? HttpResponse.json({ items: [videoItem(3, '두번째 페이지')], next_cursor: null })
          : HttpResponse.json({ items: [videoItem(1, '첫번째 페이지')], next_cursor: 'c1' })
      }),
    )

    const wrapper = await mountVideos(makeRouter(), pinia)

    IOStub.lastCallback!(
      [{ isIntersecting: true } as IntersectionObserverEntry],
      {} as IntersectionObserver,
    )
    await flush()

    expect(wrapper.text()).toContain('첫번째 페이지')
    expect(wrapper.text()).toContain('두번째 페이지')
  })

  it('빈 목록이면 안내 문구를 표시하고, 가져오기 CTA는 import 화면으로 이동한다', async () => {
    server.use(
      http.get(`${BASE}/me/recipes`, () => HttpResponse.json({ items: [], next_cursor: null })),
    )

    const router = makeRouter()
    const wrapper = await mountVideos(router, pinia)

    expect(wrapper.text()).toContain('아직 가져온 영상이 없어요.')
    const cta = wrapper.findAll('button').find((b) => b.text().includes('영상 가져오기'))
    expect(cta!.attributes('disabled')).toBeUndefined()
    await cta!.trigger('click')
    await flush()
    expect(router.currentRoute.value.path).toBe('/me/videos/import')
  })

  it('목록 조회 실패 시 에러 상태와 다시 시도를 표시한다', async () => {
    server.use(
      http.get(`${BASE}/me/recipes`, () =>
        HttpResponse.json({ code: 'INTERNAL_ERROR', detail: '서버 오류' }, { status: 500 }),
      ),
    )

    const wrapper = await mountVideos(makeRouter(), pinia)

    expect(wrapper.text()).toContain('내 영상을 불러오지 못했습니다.')
    expect(wrapper.text()).toContain('다시 시도')
  })
})
