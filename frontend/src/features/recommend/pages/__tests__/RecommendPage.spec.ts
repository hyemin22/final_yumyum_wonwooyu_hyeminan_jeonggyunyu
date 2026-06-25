import { beforeEach, describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia, type Pinia } from 'pinia'
import { createMemoryHistory, createRouter, type Router } from 'vue-router'
import { http, HttpResponse } from 'msw'
import { server } from '@/mocks/server'
import type { RecipeDifficulty, RecipeListItem } from '@/features/recipe/api'
import RecommendPage from '../RecommendPage.vue'

const BASE = 'http://localhost:3000'

async function flush() {
  await flushPromises()
  await new Promise((resolve) => setTimeout(resolve, 100))
  await flushPromises()
}

function recipe(
  id: number,
  title: string,
  options: {
    tags?: string[]
    cookMinutes?: number
    difficulty?: RecipeDifficulty
  } = {},
): RecipeListItem {
  return {
    id,
    title,
    thumbnail_url: null,
    source: 'youtube',
    duration_sec: 300,
    cook_minutes: options.cookMinutes ?? 10,
    difficulty: options.difficulty ?? 'easy',
    kcal: 450,
    save_count: id,
    tags: options.tags ?? ['고단백'],
    created_at: `2026-06-${String(10 + id).padStart(2, '0')}T00:00:00`,
  }
}

function makeRouter(): Router {
  return createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/recommend', name: 'recommend', component: RecommendPage },
      { path: '/recipes/:id', name: 'recipe-detail', component: { template: '<div />' } },
    ],
  })
}

async function mountPage(router: Router, pinia: Pinia) {
  await router.push('/recommend')
  await router.isReady()
  const wrapper = mount(RecommendPage, {
    global: { plugins: [router, pinia], stubs: { Teleport: true } },
  })
  await flush()
  return wrapper
}

function useInsight() {
  server.use(
    http.get(`${BASE}/recommendations/keywords`, () =>
      HttpResponse.json({
        keywords: ['고단백', '저염식'],
        insight: '오늘은 단백질이 부족해요.',
        generated_at: '2026-06-19T09:00:00',
      }),
    ),
  )
}

describe('RecommendPage', () => {
  let pinia: Pinia

  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
    useInsight()
  })

  it('새 F5 제목과 영양 분석, 추천 레시피를 렌더한다', async () => {
    server.use(
      http.get(`${BASE}/recommendations`, () =>
        HttpResponse.json({
          items: [
            recipe(1, '닭가슴살 샐러드'),
            recipe(2, '버섯 리조또', { cookMinutes: 30, difficulty: 'hard' }),
          ],
          next_cursor: null,
        }),
      ),
    )

    const wrapper = await mountPage(makeRouter(), pinia)

    expect(wrapper.text()).toContain('요리 추천')
    expect(wrapper.text()).toContain('오늘은 단백질이 부족해요.')
    expect(wrapper.text()).toContain('#고단백')
    expect(wrapper.text()).toContain('#저염식')
    expect(wrapper.text()).not.toContain('이번 주 영양 밸런스')
    expect(wrapper.text()).toContain('닭가슴살 샐러드')
    expect(wrapper.text()).toContain('버섯 리조또')
    expect(wrapper.get('button[aria-label="레시피 검색"]').attributes('type')).toBe('button')
    // 키워드 있을 때 빈상태 오버레이 미노출
    expect(wrapper.text()).not.toContain('최근 7일간 기록된 식단이 없어요')
  })

  it('최근 7일 식단 기록이 없으면 빈상태 오버레이를 노출한다', async () => {
    server.use(
      http.get(`${BASE}/recommendations/keywords`, () =>
        HttpResponse.json({
          keywords: [],
          insight: '이번 주 기록이 부족해요. 며칠 기록하면 주간 패턴을 알려드릴게요.',
          balance: [],
          generated_at: '2026-06-25T09:00:00',
        }),
      ),
      http.get(`${BASE}/recommendations`, () =>
        HttpResponse.json({ items: [recipe(1, '닭가슴살 샐러드')], next_cursor: null }),
      ),
    )

    const wrapper = await mountPage(makeRouter(), pinia)

    expect(wrapper.text()).toContain('최근 7일간 기록된 식단이 없어요')
    expect(wrapper.text()).toContain('식단을 기록하면 AI가 영양을 분석해 드려요')
    // 오버레이 중 insight 안내문은 표시 안 됨(인터페이스 오염 방지)
    expect(wrapper.text()).not.toContain('이번 주 기록이 부족해요')
    // 키워드 칩 없음
    expect(wrapper.text()).not.toContain('#')
  })

  it('인사이트 에러 상태에서는 빈상태 오버레이가 뜨지 않는다', async () => {
    server.use(
      http.get(`${BASE}/recommendations/keywords`, () =>
        HttpResponse.json({}, { status: 500 }),
      ),
      http.get(`${BASE}/recommendations`, () =>
        HttpResponse.json({ items: [recipe(1, '닭가슴살 샐러드')], next_cursor: null }),
      ),
    )

    const wrapper = await mountPage(makeRouter(), pinia)

    expect(wrapper.text()).not.toContain('최근 7일간 기록된 식단이 없어요')
    expect(wrapper.text()).toContain('AI 분석을 불러오지 못했어요.')
  })

  it('필터 변경 시 max_minutes와 difficulty로 첫 페이지를 다시 요청한다', async () => {
    const requests: string[] = []
    server.use(
      http.get(`${BASE}/recommendations`, ({ request }) => {
        const url = new URL(request.url)
        requests.push(url.search)
        const difficulty = url.searchParams.get('difficulty')
        const items = [
          recipe(1, '간단 샐러드'),
          recipe(2, '오래 끓이는 수프', { cookMinutes: 50, difficulty: 'hard' }),
        ].filter((item) => !difficulty || difficulty === item.difficulty)
        return HttpResponse.json({ items, next_cursor: null })
      }),
    )
    const wrapper = await mountPage(makeRouter(), pinia)

    const filterButton = wrapper
      .findAll('button')
      .find((button) => button.text().trim().startsWith('필터'))!
    await filterButton.trigger('click')

    const timeGroup = wrapper.get('[role="group"][aria-label="조리시간 필터"]')
    const difficultyGroup = wrapper.get('[role="group"][aria-label="난이도 필터"]')
    await timeGroup
      .findAll('button')
      .find((button) => button.text().includes('60분'))!
      .trigger('click')
    await difficultyGroup
      .findAll('button')
      .find((button) => button.text() === '어려움')!
      .trigger('click')
    await flush()

    expect(wrapper.text()).toContain('오래 끓이는 수프')
    expect(wrapper.text()).not.toContain('간단 샐러드')
    expect(requests[requests.length - 1]).toContain('max_minutes=60')
    expect(requests[requests.length - 1]).toContain('difficulty=hard')

    await difficultyGroup
      .findAll('button')
      .find((button) => button.text() === '쉬움')!
      .trigger('click')
    await flush()
    expect(wrapper.text()).not.toContain('오래 끓이는 수프')
    expect(wrapper.text()).toContain('간단 샐러드')
    expect(requests[requests.length - 1]).toContain('difficulty=easy')
  })

  it('정렬 변경 시 sort 파라미터로 첫 페이지를 다시 요청한다', async () => {
    const requests: string[] = []
    server.use(
      http.get(`${BASE}/recommendations`, ({ request }) => {
        requests.push(new URL(request.url).search)
        return HttpResponse.json({
          items: [
            recipe(2, '최근 느린 요리', { cookMinutes: 50 }),
            recipe(1, '빠른 요리', { cookMinutes: 10 }),
          ],
          next_cursor: null,
        })
      }),
    )
    const wrapper = await mountPage(makeRouter(), pinia)

    // 백엔드가 반환한 순서를 그대로 렌더(프론트 재정렬 없음)
    // RecipeCard (recipe-detail 진입 버튼)에서 제목 텍스트 확인
    const cards = wrapper.findAll('button').filter((b) => b.text().includes('느린 요리') || b.text().includes('빠른 요리'))
    expect(cards[0]!.text()).toContain('최근 느린 요리')
    // 정렬 컨트롤 노출 + 기본 latest 로 첫 요청
    const sortButton = wrapper.findAll('button').find((button) => button.text().includes('정렬'))!
    expect(sortButton).toBeTruthy()
    expect(requests[requests.length - 1]).toContain('sort=latest')

    await sortButton.trigger('click')
    const shortest = wrapper
      .findAll('button')
      .find((button) => button.text().includes('조리시간 짧은 순'))!
    await shortest.trigger('click')
    await flush()

    expect(requests[requests.length - 1]).toContain('sort=shortest')
  })

  it('영양 밸런스 데이터가 있으면 주간 밸런스 섹션을 렌더한다', async () => {
    server.use(
      http.get(`${BASE}/recommendations/keywords`, () =>
        HttpResponse.json({
          keywords: ['고단백'],
          insight: '단백질이 부족해요.',
          balance: [
            { label: '단백질', percent: 62, status: '부족' },
            { label: '비타민D', percent: 110, status: '충분' },
          ],
          generated_at: '2026-06-19T09:00:00',
        }),
      ),
      http.get(`${BASE}/recommendations`, () =>
        HttpResponse.json({ items: [recipe(1, '닭가슴살 구이')], next_cursor: null }),
      ),
    )
    const wrapper = await mountPage(makeRouter(), pinia)

    expect(wrapper.text()).toContain('이번 주 영양 밸런스')
    expect(wrapper.text()).toContain('단백질')
    expect(wrapper.text()).toContain('62%')
    expect(wrapper.text()).toContain('비타민D')
  })

  it('인사이트가 502면 추천 목록을 유지하고 인사이트만 다시 요청한다', async () => {
    let attempts = 0
    server.use(
      http.get(`${BASE}/recommendations`, () =>
        HttpResponse.json({ items: [recipe(1, '정상 추천')], next_cursor: null }),
      ),
      http.get(`${BASE}/recommendations/keywords`, () => {
        attempts += 1
        return attempts === 1
          ? HttpResponse.json({}, { status: 502 })
          : HttpResponse.json({
              keywords: ['재시도 성공'],
              insight: '분석을 다시 불러왔어요.',
              generated_at: '2026-06-19T09:00:00',
            })
      }),
    )

    const wrapper = await mountPage(makeRouter(), pinia)

    expect(wrapper.text()).toContain('정상 추천')
    expect(wrapper.text()).toContain('AI 분석을 불러오지 못했어요.')
    const retry = wrapper
      .findAll('button')
      .find((button) => button.text().includes('분석 다시 시도'))!
    await retry.trigger('click')
    await flush()

    expect(wrapper.text()).toContain('분석을 다시 불러왔어요.')
    expect(wrapper.text()).toContain('#재시도 성공')
    expect(attempts).toBe(2)
  })

  it('더 보기 시 next_cursor로 다음 목록을 요청하고 마지막 페이지에서 중단한다', async () => {
    const cursors: Array<string | null> = []
    server.use(
      http.get(`${BASE}/recommendations`, ({ request }) => {
        const cursor = new URL(request.url).searchParams.get('cursor')
        cursors.push(cursor)
        return cursor === 'next-page'
          ? HttpResponse.json({ items: [recipe(2, '두 번째 추천')], next_cursor: null })
          : HttpResponse.json({ items: [recipe(1, '첫 번째 추천')], next_cursor: 'next-page' })
      }),
    )
    const wrapper = await mountPage(makeRouter(), pinia)

    expect(wrapper.text()).toContain('첫 번째 추천')
    expect(cursors).toEqual([null])

    const more = wrapper.findAll('button').find((button) => button.text().includes('더 보기'))
    await more!.trigger('click')
    await flush()

    expect(wrapper.text()).toContain('첫 번째 추천')
    expect(wrapper.text()).toContain('두 번째 추천')
    expect(cursors).toEqual([null, 'next-page'])
    expect(wrapper.findAll('button').some((button) => button.text().includes('더 보기'))).toBe(
      false,
    )
  })

  it('카드를 누르면 실제 레시피 상세로 이동한다', async () => {
    server.use(
      http.get(`${BASE}/recommendations`, () =>
        HttpResponse.json({ items: [recipe(7, '연어 덮밥')], next_cursor: null }),
      ),
    )
    const router = makeRouter()
    const wrapper = await mountPage(router, pinia)

    const card = wrapper.findAll('button').find((button) => button.text().includes('연어 덮밥'))
    await card!.trigger('click')
    await flush()

    expect(router.currentRoute.value.path).toBe('/recipes/7')
  })

  it('추천 요청이 실패하면 재시도 상태를 노출한다', async () => {
    server.use(http.get(`${BASE}/recommendations`, () => HttpResponse.json({}, { status: 500 })))

    const wrapper = await mountPage(makeRouter(), pinia)

    expect(wrapper.text()).toContain('추천을 불러오지 못했습니다.')
    expect(wrapper.text()).toContain('다시 시도')
  })

  it('개발 환경에서 추천 API가 404면 실제 레시피 목록을 사용한다', async () => {
    server.use(
      http.get(`${BASE}/recommendations`, () => HttpResponse.json({}, { status: 404 })),
      http.get(`${BASE}/recommendations/keywords`, () => HttpResponse.json({}, { status: 404 })),
      http.get(`${BASE}/recipes`, () =>
        HttpResponse.json({ items: [recipe(31, '실제 레시피 추천')], next_cursor: null }),
      ),
    )

    const wrapper = await mountPage(makeRouter(), pinia)

    expect(wrapper.text()).toContain('실제 레시피 추천')
    expect(wrapper.text()).not.toContain('추천을 불러오지 못했습니다.')
  })
})
