import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, type VueWrapper } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { createMemoryHistory, createRouter, type Router } from 'vue-router'
import OnboardWebPage from '../OnboardWebPage.vue'
import type { GoalPreview } from '@/shared/types/api'

const mocks = vi.hoisted(() => ({
  postGoalPreview: vi.fn<() => Promise<GoalPreview>>(),
  submitAll: vi.fn<() => Promise<void>>(),
}))

vi.mock('@/features/me/api', () => ({
  meService: { postGoalPreview: mocks.postGoalPreview },
}))

vi.mock('@/features/onboard/composables/useOnboarding', () => ({
  useOnboarding: () => ({ submitAll: mocks.submitAll }),
}))

function deferred<T>() {
  let resolve!: (value: T) => void
  let reject!: (reason?: unknown) => void
  const promise = new Promise<T>((res, rej) => {
    resolve = res
    reject = rej
  })
  return { promise, resolve, reject }
}

function preview(targetKcal: number) {
  return {
    target_kcal: targetKcal,
    macro_carb_pct: 50,
    macro_protein_pct: 25,
    macro_fat_pct: 25,
    macro_g: { carb: 238, protein: 119, fat: 53 },
  }
}

function makeRouter(): Router {
  return createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/onboard', component: OnboardWebPage },
      { path: '/home', component: { template: '<div>home</div>' } },
    ],
  })
}

async function mountPage() {
  const router = makeRouter()
  await router.push('/onboard')
  await router.isReady()
  const wrapper = mount(OnboardWebPage, {
    global: { plugins: [router, createPinia()] },
  })
  return { router, wrapper }
}

async function loadInitialPreview(wrapper: VueWrapper) {
  mocks.postGoalPreview.mockResolvedValueOnce(preview(1900))
  await wrapper.get('input[placeholder="2~16자"]').setValue('냠냠이')
  const inputs = wrapper.findAll('input[type="number"]')
  await inputs[0]!.setValue('170')
  await inputs[1]!.setValue('70')
  await inputs[2]!.setValue('65')
  await vi.advanceTimersByTimeAsync(300)
  await flushPromises()
  expect((inputs[3]!.element as HTMLInputElement).value).toBe('1900')
  return inputs
}

describe('OnboardWebPage 미리보기와 제출 경합', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    mocks.postGoalPreview.mockReset()
    mocks.submitAll.mockReset()
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('제출 중 늦게 도착한 미리보기 성공 응답이 목표값을 덮어쓰지 않는다', async () => {
    const latePreview = deferred<ReturnType<typeof preview>>()
    const pendingSubmit = deferred<void>()
    mocks.submitAll.mockReturnValue(pendingSubmit.promise)
    const { wrapper } = await mountPage()
    const inputs = await loadInitialPreview(wrapper)

    mocks.postGoalPreview.mockReturnValueOnce(latePreview.promise)
    await inputs[2]!.setValue('64')
    await vi.advanceTimersByTimeAsync(300)
    await flushPromises()
    expect(wrapper.text()).toContain('계산 중…')

    await wrapper.get('form').trigger('submit')
    expect(wrapper.text()).not.toContain('계산 중…')

    latePreview.resolve(preview(1200))
    await flushPromises()

    expect((inputs[3]!.element as HTMLInputElement).value).toBe('1900')
    expect((inputs[4]!.element as HTMLInputElement).value).toBe('50')
    expect((inputs[5]!.element as HTMLInputElement).value).toBe('25')
    expect((inputs[6]!.element as HTMLInputElement).value).toBe('25')
    pendingSubmit.resolve()
    await flushPromises()
  })

  it('제출 중 늦게 실패한 미리보기 요청이 오류 배너를 표시하지 않는다', async () => {
    const latePreview = deferred<ReturnType<typeof preview>>()
    const pendingSubmit = deferred<void>()
    mocks.submitAll.mockReturnValue(pendingSubmit.promise)
    const { wrapper } = await mountPage()
    const inputs = await loadInitialPreview(wrapper)

    mocks.postGoalPreview.mockReturnValueOnce(latePreview.promise)
    await inputs[2]!.setValue('64')
    await vi.advanceTimersByTimeAsync(300)
    await flushPromises()
    await wrapper.get('form').trigger('submit')

    latePreview.reject(new Error('preview failed'))
    await flushPromises()

    expect(wrapper.text()).not.toContain('AI 추천값을 불러오지 못했어요')
    pendingSubmit.resolve()
    await flushPromises()
  })
})
