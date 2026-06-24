import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { createRouter, createMemoryHistory, type Router } from 'vue-router'
import GlobalAnalysisSnackbar from '../components/GlobalAnalysisSnackbar.vue'
import MealResultPage from '../pages/MealResultPage.vue'
import { useCaptureStore } from '../store'
import { captureApi } from '../api'

const stub = { template: '<div />' }

function makeRouter(): Router {
  return createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/home', name: 'home', component: stub },
      { path: '/meals/:id', name: 'meal-result', component: MealResultPage, props: true },
    ],
  })
}

describe('GlobalAnalysisSnackbar — POST→폴링→완료 통합 (실 MSW)', () => {
  let router: Router

  beforeEach(async () => {
    setActivePinia(createPinia())
    router = makeRouter()
    await router.push('/home')
    await router.isReady()
  })

  it('enqueue → 분석 중 → 폴링 done → "확인" 탭 시 /meals/:id 이동 + 스낵바 잔존 제거(B)', async () => {
    const wrapper = mount(GlobalAnalysisSnackbar, {
      props: { intervalMs: 5 },
      global: { plugins: [router] },
    })

    // 실서버(MSW 200)로 끼니 등록 → meal_id 확보
    const { id, status } = await captureApi.postMeal({
      photo: new File(['x'], 'meal.jpg', { type: 'image/jpeg' }),
      slot: 'lunch',
      time: '12:30',
    })
    expect(status).toBe('analyzing')

    useCaptureStore().enqueue({ id, status })
    await flushPromises()
    expect(wrapper.text()).toContain('분석하고 있어요')

    // 폴링이 done으로 전이할 때까지 대기
    await vi.waitFor(() => expect(wrapper.text()).toContain('분석 완료'), { timeout: 2000 })

    // A 계약: 완료 상태 스낵바 루트가 z-snackbar 토큰 클래스를 소비한다.
    expect(wrapper.get('div').classes()).toContain('z-[var(--z-snackbar)]')

    // "확인" 탭 → 결과 라우트
    await wrapper.find('button').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe(`/meals/${id}`)

    // B 회귀 고정: 확인 진입 시 openResult()가 reset()을 호출 → state=idle →
    // v-if로 스낵바 루트 제거. 구(舊) 동작(reset 미호출)이면 '분석 완료'가 잔존해 실패한다.
    // 명명 Transition leave가 jsdom에서 노드를 잠깐 잡을 수 있어 폴링으로 최종 사라짐을 대기.
    await vi.waitFor(() => expect(wrapper.text()).not.toContain('분석 완료'), { timeout: 2000 })
    expect(wrapper.find('[class*="z-[var(--z-snackbar)]"]').exists()).toBe(false)
  })

  it('분석 완료(done) 전이 시 analysisDoneTick이 증가해 홈 목록 갱신 신호를 보낸다 (#29 버그 #2)', async () => {
    const wrapper = mount(GlobalAnalysisSnackbar, {
      props: { intervalMs: 5 },
      global: { plugins: [router] },
    })
    const store = useCaptureStore()
    const tickBefore = store.analysisDoneTick

    const { id, status } = await captureApi.postMeal({
      photo: new File(['x'], 'meal.jpg', { type: 'image/jpeg' }),
      slot: 'lunch',
      time: '12:30',
    })

    store.enqueue({ id, status })
    await flushPromises()

    // 폴링이 done으로 전이할 때까지 대기 → tick이 1 증가해야 한다.
    await vi.waitFor(() => expect(store.analysisDoneTick).toBe(tickBefore + 1), { timeout: 2000 })
    // 스낵바도 "분석 완료"를 표시한다.
    expect(wrapper.text()).toContain('분석 완료')
  })

  it('상태 조회가 실패하면 실패 문구를 보여준다', async () => {
    const spy = vi
      .spyOn(captureApi, 'getMealStatus')
      .mockRejectedValue(
        Object.assign(new Error('net'), { name: 'ApiError', code: null, status: null }),
      )
    const wrapper = mount(GlobalAnalysisSnackbar, {
      props: { intervalMs: 5 },
      global: { plugins: [router] },
    })

    useCaptureStore().enqueue({ id: 999, status: 'analyzing' })
    await flushPromises()
    await vi.waitFor(() => expect(wrapper.text()).toContain('분석 상태를 불러오지 못했어요'), {
      timeout: 2000,
    })
    spy.mockRestore()
  })
})
