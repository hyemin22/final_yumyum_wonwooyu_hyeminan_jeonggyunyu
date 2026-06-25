import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia, type Pinia } from 'pinia'
import { createRouter, createWebHistory, type Router } from 'vue-router'
import { server } from '@/mocks/server'
import { http, HttpResponse, delay } from 'msw'
import RecipeDetailPage from '../RecipeDetailPage.vue'
import type { RecipeDetail } from '../../api'

// Teleport를 인라인 렌더해 wrapper.find()가 동작하게 한다(bottomSheet.layer.spec.ts 패턴).
const TeleportStub = { template: '<slot />' }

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
      { path: '/me/recipes', name: 'me-recipes', component: { template: '<div/>' } },
      { path: '/recipes/:id', name: 'recipe-detail', component: RecipeDetailPage, props: true },
      { path: '/me/videos/:id/edit', name: 'me-video-edit', component: { template: '<div/>' }, props: true },
    ],
  })
}

async function mountDetail(router: Router, pinia: Pinia, id = '9') {
  await router.push(`/recipes/${id}`)
  const wrapper = mount(RecipeDetailPage, {
    props: { id },
    global: { plugins: [router, pinia], stubs: { Teleport: TeleportStub } },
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

    expect(wrapper.text()).toContain('510kcal')
    expect(wrapper.text()).toContain('88g')
    expect(wrapper.text()).toContain('14g')
    expect(wrapper.text()).toContain('10g')
  })

  it('챗봇 FAB 클릭 시 라우트 이동 없이 챗 패널(dialog)이 열린다', async () => {
    server.use(http.get(`${BASE}/recipes/9`, () => HttpResponse.json(DETAIL)))

    const router = makeRouter()
    const wrapper = await mountDetail(router, pinia)

    // 패널 닫힌 상태 — dialog 없음, 라우트 변경 없음
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false)
    const routeBefore = router.currentRoute.value.name

    // ChatbotLauncher FAB 클릭
    const fab = wrapper.findAll('button').find((b) => b.attributes('aria-label') === '츄츄츄에게 질문하기')
    expect(fab).toBeTruthy()
    await fab!.trigger('click')
    await flush()

    // dialog 열림 — 네비게이션 없음
    expect(wrapper.find('[role="dialog"]').exists()).toBe(true)
    expect(router.currentRoute.value.name).toBe(routeBefore)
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
    // 저장수는 제목행 🔖 pill 로 분리됨 — 버튼은 aria-pressed 만 토글.
    expect(wrapper.text()).toContain('🔖 25')
    expect(saveButton!.attributes('aria-pressed')).toBe('true')

    await saveButton!.trigger('click')
    await flush()
    expect(wrapper.text()).toContain('🔖 24')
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

  it('같은 라우트 param 변경(detail→detail) 시 새 레시피로 재로드한다 — 제목·tab·저장 호출 정합', async () => {
    const DETAIL_5: RecipeDetail = {
      ...DETAIL,
      id: 5,
      title: '김치찌개 끝판왕',
      is_saved: true,
      save_count: 3,
    }
    let deleteCalled = false
    server.use(
      http.get(`${BASE}/recipes/9`, () => HttpResponse.json(DETAIL)),
      http.get(`${BASE}/recipes/5`, () => HttpResponse.json(DETAIL_5)),
      http.delete(`${BASE}/recipes/5/save`, () => {
        deleteCalled = true
        return HttpResponse.json({ is_saved: false, save_count: 2 })
      }),
    )

    const router = makeRouter()
    const wrapper = await mountDetail(router, pinia, '9')
    expect(wrapper.text()).toContain('비빔국수 비법 공개')

    // 이동 전 영양 탭으로 전환 — 이동 후 레시피 탭으로 초기화되는지 확인용
    await wrapper.findAll('[role="tab"]').find((b) => b.text() === '영양')!.trigger('click')
    await flush()

    // detail→detail: 같은 라우트 record, param 만 변경 → 컴포넌트 재마운트 없음.
    // props.id 가 반응 소스이므로 setProps 로 param 변경을 시뮬레이션.
    await router.push('/recipes/5')
    await wrapper.setProps({ id: '5' })
    await flush()

    // 제목·저장 상태가 새 레시피로 갱신, 이전 레시피 잔존 없음
    expect(wrapper.text()).toContain('김치찌개 끝판왕')
    expect(wrapper.text()).not.toContain('비빔국수 비법 공개')

    // tab 초기화 — 레시피 탭이 활성(영양 탭 잔존 X)
    const recipeTab = wrapper.findAll('[role="tab"]').find((b) => b.text() === '레시피')
    expect(recipeTab!.attributes('aria-selected')).toBe('true')

    // 저장 버튼은 5번의 is_saved=true 를 반영, 클릭 시 5번 DELETE 호출
    const saveButton = wrapper.findAll('button').find((b) => b.text().includes('저장'))
    expect(saveButton!.attributes('aria-pressed')).toBe('true')
    await saveButton!.trigger('click')
    await flush()
    expect(deleteCalled).toBe(true)
    expect(wrapper.text()).toContain('🔖 2')
  })

  it('저장 응답이 param 변경 후 늦게 도착해도 새 레시피 detail을 오염시키지 않는다', async () => {
    const DETAIL_5: RecipeDetail = { ...DETAIL, id: 5, title: '김치찌개 끝판왕', is_saved: true, save_count: 3 }
    server.use(
      http.get(`${BASE}/recipes/9`, () => HttpResponse.json(DETAIL)),
      http.get(`${BASE}/recipes/5`, () => HttpResponse.json(DETAIL_5)),
      http.post(`${BASE}/recipes/9/save`, async () => {
        await delay(80)
        return HttpResponse.json({ is_saved: true, save_count: 99 }) // 9번 응답 — 5번에 새지 않아야
      }),
    )

    const router = makeRouter()
    const wrapper = await mountDetail(router, pinia, '9')

    // 9번에서 저장 클릭(POST 80ms 지연) → 응답 전 5번으로 이동
    await wrapper.findAll('button').find((b) => b.text().includes('저장'))!.trigger('click')
    await router.push('/recipes/5')
    await wrapper.setProps({ id: '5' })
    await flush() // 5번 로드 완료, 9번 저장은 아직 진행 중

    // saving 초기화 — 5번 저장 버튼이 9번 요청에 막혀 disabled 되지 않아야
    const btn5 = wrapper.findAll('button').find((b) => b.text().includes('저장'))
    expect(btn5!.attributes('disabled')).toBeUndefined()

    // 9번 저장 응답 늦게 도착
    await new Promise((r) => setTimeout(r, 100))

    // 5번 detail이 9번 응답(save_count 99)으로 오염되지 않음
    expect(wrapper.text()).toContain('김치찌개 끝판왕')
    const btnFinal = wrapper.findAll('button').find((b) => b.text().includes('저장'))
    expect(wrapper.text()).toContain('🔖 3')
    expect(wrapper.text()).not.toContain('🔖 99')
    expect(btnFinal!.attributes('aria-pressed')).toBe('true')
  })

  it('raw param 변경(9→09)은 숫자 id가 같아도 reset·재로드한다', async () => {
    let getCount = 0
    server.use(
      http.get(`${BASE}/recipes/9`, () => {
        getCount += 1
        return HttpResponse.json(DETAIL)
      }),
    )

    const router = makeRouter()
    const wrapper = await mountDetail(router, pinia, '9')
    expect(getCount).toBe(1)

    await router.push('/recipes/09')
    await wrapper.setProps({ id: '09' })
    await flush()

    // numericId(9) 는 동일하지만 raw param 이 바뀌었으므로 재로드 — numericId watch 였다면 누락
    expect(getCount).toBe(2)
  })

  it('param 변경 직후 늦게 도착한 이전 id 응답이 새 id 상태를 덮지 않는다 (sequence guard)', async () => {
    const DETAIL_5: RecipeDetail = { ...DETAIL, id: 5, title: '김치찌개 끝판왕' }
    server.use(
      http.get(`${BASE}/recipes/9`, async () => {
        await delay(80)
        return HttpResponse.json(DETAIL)
      }),
      http.get(`${BASE}/recipes/5`, () => HttpResponse.json(DETAIL_5)),
    )

    const router = makeRouter()
    await router.push('/recipes/9')
    const wrapper = mount(RecipeDetailPage, {
      props: { id: '9' },
      global: { plugins: [router, pinia] },
    })

    // 9 응답(80ms 지연) 도착 전 5 로 전환 — 5 는 즉시 응답
    await router.push('/recipes/5')
    await wrapper.setProps({ id: '5' })
    await new Promise((r) => setTimeout(r, 120))

    expect(wrapper.text()).toContain('김치찌개 끝판왕')
    expect(wrapper.text()).not.toContain('비빔국수 비법 공개')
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

  it('비소유자 레시피에는 수정·삭제 액션을 노출하지 않는다', async () => {
    server.use(http.get(`${BASE}/recipes/9`, () => HttpResponse.json(DETAIL)))

    const wrapper = await mountDetail(makeRouter(), pinia)

    const buttons = wrapper.findAll('button').map((b) => b.text())
    expect(buttons.some((t) => t.includes('🗑'))).toBe(false)
    expect(buttons.some((t) => t.includes('수정'))).toBe(false)
  })

  it('소유자면 수정·삭제를 노출하고, 삭제 확정 시 DELETE 후 뒤로 이동한다', async () => {
    const OWNED: RecipeDetail = { ...DETAIL, is_owner: true }
    let deleteCalled = false
    server.use(
      http.get(`${BASE}/recipes/9`, () => HttpResponse.json(OWNED)),
      http.delete(`${BASE}/recipes/9`, () => {
        deleteCalled = true
        return new HttpResponse(null, { status: 204 })
      }),
    )

    const router = makeRouter()
    const backSpy = vi.spyOn(router, 'back')
    await router.push('/recipes/9')
    // BottomSheet 가 body 로 teleport 하므로 stub 으로 인라인 렌더 → wrapper 에서 확인 버튼 탐색
    const wrapper = mount(RecipeDetailPage, {
      props: { id: '9' },
      global: { plugins: [router, pinia], stubs: { teleport: true } },
    })
    await flush()

    // 수정 액션은 활성(#23 영상 수정 허브로 이동)
    const editBtn = wrapper.findAll('button').find((b) => b.text().includes('수정'))
    expect(editBtn).toBeTruthy()
    expect(editBtn!.attributes('disabled')).toBeUndefined()

    // 삭제 트리거 → 확인 시트 노출
    const deleteTrigger = wrapper.findAll('button').find((b) => b.text().includes('🗑'))
    await deleteTrigger!.trigger('click')
    await flush()
    expect(wrapper.text()).toContain('정말 삭제할까요?')

    // 확인 시트의 "삭제" 확정 → DELETE 호출 + router.back()
    const confirmBtn = wrapper.findAll('button').find((b) => b.text().trim() === '삭제')
    await confirmBtn!.trigger('click')
    await flush()

    expect(deleteCalled).toBe(true)
    expect(backSpy).toHaveBeenCalled()
  })

  it('소유자 수정 액션은 영상 수정 허브(/me/videos/:id/edit)로 이동한다', async () => {
    const OWNED: RecipeDetail = { ...DETAIL, is_owner: true }
    server.use(http.get(`${BASE}/recipes/9`, () => HttpResponse.json(OWNED)))

    const router = makeRouter()
    await router.push('/recipes/9')
    const wrapper = mount(RecipeDetailPage, {
      props: { id: '9' },
      global: { plugins: [router, pinia], stubs: { teleport: true } },
    })
    await flush()

    const editBtn = wrapper.findAll('button').find((b) => b.text().includes('수정'))
    await editBtn!.trigger('click')
    await flush()
    expect(router.currentRoute.value.path).toBe('/me/videos/9/edit')
  })

  it('딥링크(앱 내부 back 엔트리 없음)에서 삭제 시 내 영상 목록으로 replace 한다', async () => {
    const OWNED: RecipeDetail = { ...DETAIL, is_owner: true }
    server.use(
      http.get(`${BASE}/recipes/9`, () => HttpResponse.json(OWNED)),
      http.delete(`${BASE}/recipes/9`, () => new HttpResponse(null, { status: 204 })),
    )

    const router = makeRouter()
    await router.push('/recipes/9')
    const wrapper = mount(RecipeDetailPage, {
      props: { id: '9' },
      global: { plugins: [router, pinia], stubs: { teleport: true } },
    })
    await flush()

    // 앱 내부 back 엔트리가 없는 딥링크 상황 강제(history.state.back = null)
    window.history.replaceState({ ...window.history.state, back: null }, '')
    const replaceSpy = vi.spyOn(router, 'replace')

    await wrapper.findAll('button').find((b) => b.text().includes('🗑'))!.trigger('click')
    await flush()
    await wrapper.findAll('button').find((b) => b.text().trim() === '삭제')!.trigger('click')
    await flush()

    expect(replaceSpy).toHaveBeenCalledWith('/me/recipes')
  })

  it('삭제 진행 중 param 전환 시 늦게 끝난 이전 삭제가 새 화면을 오염시키지 않는다', async () => {
    const OWNED9: RecipeDetail = { ...DETAIL, is_owner: true }
    const OWNED5: RecipeDetail = { ...DETAIL, id: 5, title: '김치찌개 끝판왕', is_owner: true }
    server.use(
      http.get(`${BASE}/recipes/9`, () => HttpResponse.json(OWNED9)),
      http.get(`${BASE}/recipes/5`, () => HttpResponse.json(OWNED5)),
      http.delete(`${BASE}/recipes/9`, async () => {
        await delay(80)
        return new HttpResponse(null, { status: 204 })
      }),
    )

    const router = makeRouter()
    const backSpy = vi.spyOn(router, 'back')
    const replaceSpy = vi.spyOn(router, 'replace')
    await router.push('/recipes/9')
    const wrapper = mount(RecipeDetailPage, {
      props: { id: '9' },
      global: { plugins: [router, pinia], stubs: { teleport: true } },
    })
    await flush()

    // 9 삭제 트리거 → 확인(80ms 지연 DELETE 진행 중) → 응답 전 5로 전환
    await wrapper.findAll('button').find((b) => b.text().includes('🗑'))!.trigger('click')
    await flush()
    await wrapper.findAll('button').find((b) => b.text().trim() === '삭제')!.trigger('click')
    await router.push('/recipes/5')
    await wrapper.setProps({ id: '5' })
    await flush()

    backSpy.mockClear()
    replaceSpy.mockClear()
    await new Promise((r) => setTimeout(r, 120)) // 9 삭제 늦게 완료

    // 5 화면에서 내비·에러 오염 없음
    expect(backSpy).not.toHaveBeenCalled()
    expect(replaceSpy).not.toHaveBeenCalled()
    expect(wrapper.text()).toContain('김치찌개 끝판왕')
    expect(wrapper.text()).not.toContain('삭제에 실패')
  })
})
