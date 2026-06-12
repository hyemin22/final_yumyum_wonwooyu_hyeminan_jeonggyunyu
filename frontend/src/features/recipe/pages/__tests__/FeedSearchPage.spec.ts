import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia, type Pinia } from 'pinia'
import { createRouter, createWebHistory, type Router } from 'vue-router'
import { server } from '@/mocks/server'
import { http, HttpResponse } from 'msw'
import FeedSearchPage from '../FeedSearchPage.vue'
import type { RecipeListItem } from '../../api'

const BASE = 'http://localhost:3000'

class IOStub implements IntersectionObserver {
  root = null
  rootMargin = ''
  scrollMargin = ''
  thresholds = []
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
    tags: ['밥'],
    created_at: '2026-06-01T00:00:00',
  }
}

const TAGS = { items: [{ id: 1, name: '한식', recipe_count: 4 }] }

const SUGGESTIONS = {
  items: [
    { keyword: '계란볶음밥 만들기', match_count: 2 },
    { keyword: '김치볶음밥', match_count: 1 },
    { keyword: '중국집 볶음밥', match_count: 1 },
    { keyword: '간장계란밥', match_count: 1 },
    { keyword: '볶음밥 황금레시피', match_count: 1 },
  ],
}

function makeRouter() {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/feed', name: 'feed', component: { template: '<div/>' } },
      { path: '/feed/search', name: 'feed-search', component: FeedSearchPage },
      { path: '/recipes/:id', name: 'recipe-detail', component: { template: '<div/>' } },
    ],
  })
}

async function mountSearch(router: Router, pinia: Pinia, path = '/feed/search') {
  await router.push(path)
  const wrapper = mount(FeedSearchPage, { global: { plugins: [router, pinia] } })
  await new Promise((r) => setTimeout(r, 50))
  return wrapper
}

const flush = (ms = 50) => new Promise((r) => setTimeout(r, ms))

describe('FeedSearchPage', () => {
  let pinia: Pinia

  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
    server.use(http.get(`${BASE}/tags`, () => HttpResponse.json(TAGS)))
  })

  it('입력 후 300ms 디바운스 한 번만 suggestions를 호출하고 5개 + match_count를 렌더한다', async () => {
    let calls = 0
    server.use(
      http.get(`${BASE}/recipes/search/suggestions`, () => {
        calls++
        return HttpResponse.json(SUGGESTIONS)
      }),
    )

    const wrapper = await mountSearch(makeRouter(), pinia)

    const input = wrapper.find('input[type="search"]')
    await input.setValue('볶음')
    await input.setValue('볶음밥')
    await flush(400)

    expect(calls).toBe(1)
    expect(wrapper.text()).toContain('계란볶음밥 만들기')
    expect(wrapper.text()).toContain('2개')
    expect(wrapper.findAll('li').length).toBe(5)
  })

  it('입력을 비우면 보류 중 디바운스를 취소하고 suggestions를 호출하지 않는다', async () => {
    let calls = 0
    server.use(
      http.get(`${BASE}/recipes/search/suggestions`, () => {
        calls++
        return HttpResponse.json(SUGGESTIONS)
      }),
    )

    const wrapper = await mountSearch(makeRouter(), pinia)

    const input = wrapper.find('input[type="search"]')
    await input.setValue('볶음밥')
    await input.setValue('')
    await flush(400)

    expect(calls).toBe(0)
  })

  it('제안 선택 시 검색을 실행하고 결과·match_count·related_tags를 렌더한다', async () => {
    server.use(
      http.get(`${BASE}/recipes/search/suggestions`, () => HttpResponse.json(SUGGESTIONS)),
      http.get(`${BASE}/recipes/search`, ({ request }) => {
        const url = new URL(request.url)
        const q = url.searchParams.get('q')
        // 백엔드 명세: related_tags는 현재 선택한 태그를 제외하고 내려온다
        const tagSelected = url.searchParams.get('tags') !== null
        return HttpResponse.json({
          items: [recipeItem(2, `${q} 레시피`)],
          match_count: 3,
          related_tags: tagSelected ? [] : [{ id: 4, name: '자취', recipe_count: 3 }],
          next_cursor: null,
        })
      }),
    )

    const router = makeRouter()
    const wrapper = await mountSearch(router, pinia)

    await wrapper.find('input[type="search"]').setValue('볶음밥')
    await flush(400)

    const suggestion = wrapper.findAll('button').find((b) => b.text().includes('계란볶음밥 만들기'))
    await suggestion!.trigger('click')
    await flush()

    expect(router.currentRoute.value.query.q).toBe('계란볶음밥 만들기')
    expect(wrapper.text()).toContain('검색 결과')
    expect(wrapper.text()).toContain('3')
    expect(wrapper.text()).toContain('계란볶음밥 만들기 레시피')
    expect(wrapper.text()).toContain('#자취')

    // 관련 태그 선택 → related_tags에서 빠져도 선택 칩은 병합 유지(해제 가능)
    const tagChip = wrapper.findAll('button').find((b) => b.text() === '#자취')
    await tagChip!.trigger('click')
    await flush()

    expect(router.currentRoute.value.query.tags).toBe('자취')
    const selectedChip = wrapper.findAll('button').find((b) => b.text() === '#자취')
    expect(selectedChip).toBeTruthy()
    expect(selectedChip!.attributes('aria-pressed')).toBe('true')
  })

  it('빈 결과면 안내와 피드 복귀 버튼을 보여준다', async () => {
    server.use(
      http.get(`${BASE}/recipes/search`, () =>
        HttpResponse.json({ items: [], match_count: 0, related_tags: [], next_cursor: null }),
      ),
    )

    const router = makeRouter()
    const wrapper = await mountSearch(router, pinia, '/feed/search?q=없는메뉴')

    expect(wrapper.text()).toContain('맞는 레시피가 없어요')

    const backToFeed = wrapper.findAll('button').find((b) => b.text().includes('피드로 돌아가기'))
    await backToFeed!.trigger('click')
    await flush()

    expect(router.currentRoute.value.path).toBe('/feed')
  })
})
