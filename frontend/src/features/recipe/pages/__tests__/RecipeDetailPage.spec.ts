import { describe, it, expect, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia, type Pinia } from 'pinia'
import { createRouter, createWebHistory, type Router } from 'vue-router'
import { server } from '@/mocks/server'
import { http, HttpResponse } from 'msw'
import RecipeDetailPage from '../RecipeDetailPage.vue'
import type { RecipeDetail } from '../../api'

const BASE = 'http://localhost:3000'

const DETAIL: RecipeDetail = {
  id: 9,
  title: '비빔국수 비법 공개',
  source: 'youtube',
  source_url: 'https://www.youtube.com/watch?v=JALXIHKui7U',
  thumbnail_url: 'https://i.ytimg.com/vi/JALXIHKui7U/hqdefault.jpg',
  duration_sec: 491,
  cook_minutes: 15,
  difficulty: 'easy',
  save_count: 24,
  status: 'live',
  nutrition: { kcal: 510, carb_g: 88, protein_g: 14, fat_g: 10 },
  uploader: null,
  tags: ['면', '간단'],
  ingredients: [
    { id: 1, name: '소면', amount: 150, unit: 'g', order_idx: 1 },
    { id: 2, name: '고추장', amount: 1.5, unit: '큰술', order_idx: 2 },
  ],
  steps: [
    { id: 1, order_idx: 1, text: '양념장을 만든다.' },
    { id: 2, order_idx: 2, text: '소면을 삶는다.' },
  ],
  is_saved: false,
  is_owner: false,
  created_at: '2026-06-01T00:00:00',
  updated_at: '2026-06-01T00:00:00',
}

const CHAPTERS = {
  items: [
    { id: 1, order_idx: 1, start_sec: 0, end_sec: 90, title: '양념장 만들기', thumbnail_url: null },
    { id: 2, order_idx: 2, start_sec: 90, end_sec: 250, title: '면 삶기', thumbnail_url: null },
  ],
}

function makeRouter() {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/feed', name: 'feed', component: { template: '<div/>' } },
      { path: '/recipes/:id', name: 'recipe-detail', component: RecipeDetailPage, props: true },
    ],
  })
}

async function mountDetail(router: Router, pinia: Pinia, id = '9') {
  await router.push(`/recipes/${id}`)
  const wrapper = mount(RecipeDetailPage, {
    props: { id },
    global: { plugins: [router, pinia] },
  })
  await new Promise((r) => setTimeout(r, 50))
  return wrapper
}

const flush = () => new Promise((r) => setTimeout(r, 50))

describe('RecipeDetailPage', () => {
  let pinia: Pinia

  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('상세를 렌더한다 — 제목·재료·단계, 영양 탭에서 kcal·탄단지', async () => {
    server.use(http.get(`${BASE}/recipes/9`, () => HttpResponse.json(DETAIL)))

    const wrapper = await mountDetail(makeRouter(), pinia)

    expect(wrapper.text()).toContain('비빔국수 비법 공개')
    expect(wrapper.text()).toContain('소면')
    expect(wrapper.text()).toContain('양념장을 만든다.')

    const nutritionTab = wrapper.findAll('[role="tab"]').find((b) => b.text() === '영양')
    await nutritionTab!.trigger('click')
    await flush()

    expect(wrapper.text()).toContain('510 kcal')
    expect(wrapper.text()).toContain('88g')
    expect(wrapper.text()).toContain('14g')
    expect(wrapper.text()).toContain('10g')
  })

  it('저장 토글 — POST 후 응답으로 is_saved·save_count를 반영하고, 재클릭 시 DELETE한다', async () => {
    server.use(
      http.get(`${BASE}/recipes/9`, () => HttpResponse.json(DETAIL)),
      http.post(`${BASE}/recipes/9/save`, () =>
        HttpResponse.json({ is_saved: true, save_count: 25 }),
      ),
      http.delete(`${BASE}/recipes/9/save`, () =>
        HttpResponse.json({ is_saved: false, save_count: 24 }),
      ),
    )

    const wrapper = await mountDetail(makeRouter(), pinia)

    const saveButton = wrapper.findAll('button').find((b) => b.text().includes('저장'))
    await saveButton!.trigger('click')
    await flush()
    expect(saveButton!.text()).toContain('25')
    expect(saveButton!.attributes('aria-pressed')).toBe('true')

    await saveButton!.trigger('click')
    await flush()
    expect(saveButton!.text()).toContain('24')
    expect(saveButton!.attributes('aria-pressed')).toBe('false')
  })

  it('404면 찾을 수 없음 상태를 보여준다', async () => {
    server.use(
      http.get(`${BASE}/recipes/9`, () =>
        HttpResponse.json({ code: 'RECIPE_NOT_FOUND', detail: '없음' }, { status: 404 }),
      ),
    )

    const wrapper = await mountDetail(makeRouter(), pinia)

    expect(wrapper.text()).toContain('레시피를 찾을 수 없어요.')
  })

  it('비숫자 id는 API 호출 없이 찾을 수 없음 처리한다', async () => {
    let called = false
    server.use(
      http.get(`${BASE}/recipes/:id`, () => {
        called = true
        return HttpResponse.json(DETAIL)
      }),
    )

    const wrapper = await mountDetail(makeRouter(), pinia, 'foo')

    expect(called).toBe(false)
    expect(wrapper.text()).toContain('레시피를 찾을 수 없어요.')
  })

  it('챕터 일시 실패 후 탭 재진입 재시도 성공 시 에러를 지우고 렌더한다', async () => {
    let fail = true
    server.use(
      http.get(`${BASE}/recipes/9`, () => HttpResponse.json(DETAIL)),
      http.get(`${BASE}/recipes/9/chapters`, () =>
        fail
          ? HttpResponse.json({ code: 'INTERNAL_ERROR', detail: '오류' }, { status: 500 })
          : HttpResponse.json(CHAPTERS),
      ),
    )

    const wrapper = await mountDetail(makeRouter(), pinia)
    const tabs = () => wrapper.findAll('[role="tab"]')

    await tabs().find((b) => b.text() === '따라 만들기')!.trigger('click')
    await flush()
    expect(wrapper.text()).toContain('챕터를 불러오지 못했습니다')

    fail = false
    await tabs().find((b) => b.text() === '레시피')!.trigger('click')
    await tabs().find((b) => b.text() === '따라 만들기')!.trigger('click')
    await flush()

    expect(wrapper.text()).toContain('양념장 만들기')
    expect(wrapper.text()).not.toContain('챕터를 불러오지 못했습니다')
  })

  it('따라 만들기 탭 — 챕터를 렌더하고 클릭 시 iframe src에 start를 반영한다', async () => {
    server.use(
      http.get(`${BASE}/recipes/9`, () => HttpResponse.json(DETAIL)),
      http.get(`${BASE}/recipes/9/chapters`, () => HttpResponse.json(CHAPTERS)),
    )

    const wrapper = await mountDetail(makeRouter(), pinia)

    const chapterTab = wrapper.findAll('[role="tab"]').find((b) => b.text() === '따라 만들기')
    await chapterTab!.trigger('click')
    await flush()

    expect(wrapper.text()).toContain('양념장 만들기')
    expect(wrapper.text()).toContain('면 삶기')

    const second = wrapper.findAll('button').find((b) => b.text().includes('면 삶기'))
    await second!.trigger('click')
    await flush()

    const iframe = wrapper.find('iframe')
    expect(iframe.attributes('src')).toContain('start=90')
    expect(iframe.attributes('src')).toContain('autoplay=1')
  })
})
