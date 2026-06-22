import { describe, it, expect, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { createRouter, createWebHistory, type Router } from 'vue-router'
import { server } from '@/mocks/server'
import { http, HttpResponse } from 'msw'
import VideoEditHubPage from '../VideoEditHubPage.vue'
import type { RecipeDetail } from '@/features/recipe/api'

const BASE = 'http://localhost:3000'

const flush = () => new Promise((r) => setTimeout(r, 50))

const REVIEW: RecipeDetail = {
  id: 9001,
  title: '닭가슴살 데리야끼 덮밥',
  source: 'youtube',
  source_url: 'https://youtu.be/abcdefghijk',
  thumbnail_url: null,
  duration_sec: 272,
  cook_minutes: 15,
  difficulty: 'easy',
  save_count: 0,
  status: 'review',
  nutrition: { kcal: 480, carb_g: 52, protein_g: 32, fat_g: 14 },
  uploader: null,
  tags: ['한식', '고단백'],
  ingredients: [
    { id: 1, name: '닭가슴살', amount: 150, unit: 'g', order_idx: 1 },
    { id: 2, name: '양파', amount: 0.5, unit: '개', order_idx: 2 },
  ],
  steps: [
    { id: 1, order_idx: 1, text: '재료를 손질한다' },
    { id: 2, order_idx: 2, text: '볶는다' },
  ],
  is_saved: false,
  is_owner: true,
  created_at: '2026-06-22T09:41:00',
  updated_at: '2026-06-22T09:41:00',
}

function makeRouter(): Router {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/me/videos/:id/edit', name: 'me-video-edit', component: VideoEditHubPage, props: true },
      { path: '/me/videos/:id/edit/:section', name: 'edit-section', component: { template: '<div/>' }, props: true },
      { path: '/me/recipes', name: 'me-recipes', component: { template: '<div/>' } },
    ],
  })
}

async function mountHub(router: Router) {
  await router.push('/me/videos/9001/edit')
  const wrapper = mount(VideoEditHubPage, {
    props: { id: '9001' },
    global: { plugins: [router, createPinia()], stubs: { teleport: true } },
  })
  await flush()
  return wrapper
}

describe('VideoEditHubPage', () => {
  beforeEach(() => setActivePinia(createPinia()))

  it('review 영상을 제목·재료·단계와 함께 렌더한다', async () => {
    server.use(http.get(`${BASE}/recipes/9001`, () => HttpResponse.json(REVIEW)))
    const w = await mountHub(makeRouter())
    // 제목은 input value 로 들어가므로 .text() 가 아닌 element 로 확인.
    expect((w.find('#hub-title-m').element as HTMLInputElement).value).toBe('닭가슴살 데리야끼 덮밥')
    expect(w.text()).toContain('480')
    expect(w.text()).toContain('재료')
    expect(w.text()).toContain('조리 단계')
    expect(w.text()).toContain('등록 완료')
  })

  it('저장 → 확인 후 publish 호출 + 내 영상 목록으로 이동', async () => {
    let published = false
    server.use(
      http.get(`${BASE}/recipes/9001`, () => HttpResponse.json(REVIEW)),
      http.post(`${BASE}/recipes/9001/publish`, () => {
        published = true
        return new HttpResponse(null, { status: 204 })
      }),
    )
    const router = makeRouter()
    const w = await mountHub(router)

    // 저장 트리거(헤더/웹 인라인 중 하나) → 확인 시트
    const saveBtn = w.findAll('button').find((b) => b.text().trim() === '저장')!
    await saveBtn.trigger('click')
    await flush()
    expect(w.text()).toContain('공개돼요')

    const confirmBtn = w.findAll('button').find((b) => b.text().trim() === '저장 후 공개')!
    await confirmBtn.trigger('click')
    await flush()

    expect(published).toBe(true)
    expect(router.currentRoute.value.path).toBe('/me/recipes')
  })

  it('publish 실패 시 에러를 보이고 이동하지 않으며, 재시도는 성공한 편집을 재전송하지 않는다', async () => {
    let metaPatchCount = 0
    let publishCount = 0
    server.use(
      http.get(`${BASE}/recipes/9001`, () => HttpResponse.json(REVIEW)),
      http.patch(`${BASE}/recipes/9001`, () => {
        metaPatchCount++
        return new HttpResponse(null, { status: 204 })
      }),
      http.post(`${BASE}/recipes/9001/publish`, () => {
        publishCount++
        // 1차 실패, 2차 성공
        return publishCount === 1
          ? HttpResponse.json({ code: 'INTERNAL', detail: '서버 오류' }, { status: 500 })
          : new HttpResponse(null, { status: 204 })
      }),
    )
    const router = makeRouter()
    const w = await mountHub(router)
    await w.find('#hub-title-m').setValue('수정된 제목')

    // 1차 저장 → 메타 PATCH 성공 + publish 실패 → 에러, 이동 안 함
    await w.findAll('button').find((b) => b.text().trim() === '저장')!.trigger('click')
    await flush()
    await w.findAll('button').find((b) => b.text().trim() === '저장 후 공개')!.trigger('click')
    await flush()
    expect(router.currentRoute.value.path).toBe('/me/videos/9001/edit')
    expect(w.text()).toContain('다시 시도')
    expect(metaPatchCount).toBe(1)

    // 2차 저장 → 메타는 이미 반영(dirty 해제)되어 재전송 안 함, publish 만 재호출 → 성공·이동
    await w.findAll('button').find((b) => b.text().trim() === '저장 후 공개')!.trigger('click')
    await flush()
    expect(metaPatchCount).toBe(1) // 재전송 없음
    expect(publishCount).toBe(2)
    expect(router.currentRoute.value.path).toBe('/me/recipes')
  })

  it('제목을 수정하면 저장 시 메타 PATCH 도 호출한다', async () => {
    let metaPatched = false
    server.use(
      http.get(`${BASE}/recipes/9001`, () => HttpResponse.json(REVIEW)),
      http.patch(`${BASE}/recipes/9001`, () => {
        metaPatched = true
        return new HttpResponse(null, { status: 204 })
      }),
      http.post(`${BASE}/recipes/9001/publish`, () => new HttpResponse(null, { status: 204 })),
    )
    const w = await mountHub(makeRouter())

    const titleInput = w.find('#hub-title-m')
    await titleInput.setValue('닭가슴살 데리야끼 덮밥 (수정)')

    const saveBtn = w.findAll('button').find((b) => b.text().trim() === '저장')!
    await saveBtn.trigger('click')
    await flush()
    const confirmBtn = w.findAll('button').find((b) => b.text().trim() === '저장 후 공개')!
    await confirmBtn.trigger('click')
    await flush()

    expect(metaPatched).toBe(true)
  })
})
