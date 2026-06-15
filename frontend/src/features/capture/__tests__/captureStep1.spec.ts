import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { createRouter, createMemoryHistory, type Router } from 'vue-router'
import CaptureStep1Page from '../pages/CaptureStep1Page.vue'
import { useCaptureStore } from '../store'
import { captureApi } from '../api'

vi.mock('../api', () => ({
  captureApi: {
    postMeal:
      vi.fn<
        (p: { photo: File; slot: string; time: string }) => Promise<{ id: number; status: string }>
      >(),
  },
}))

const postMeal = vi.mocked(captureApi.postMeal)

function makeRouter(): Router {
  return createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/capture', name: 'capture', component: CaptureStep1Page },
      { path: '/home', name: 'home', component: { template: '<div>home</div>' } },
    ],
  })
}

async function selectFile(wrapper: ReturnType<typeof mount>) {
  const input = wrapper.find('input[type="file"]')
  const file = new File(['x'], 'meal.jpg', { type: 'image/jpeg' })
  Object.defineProperty(input.element, 'files', { value: [file], configurable: true })
  await input.trigger('change')
  await flushPromises()
  return file
}

function submitButton(wrapper: ReturnType<typeof mount>) {
  return wrapper.findAll('button').find((b) => b.text().includes('등록'))!
}

describe('CaptureStep1Page — 제출 배선', () => {
  let router: Router

  beforeEach(async () => {
    setActivePinia(createPinia())
    postMeal.mockReset()
    router = makeRouter()
    await router.push('/capture')
    await router.isReady()
  })

  it('사진 미선택 시 [등록] 비활성', () => {
    const wrapper = mount(CaptureStep1Page, { global: { plugins: [router] } })
    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
  })

  it('제출 → postMeal 호출 + store.enqueue + /home 이동', async () => {
    postMeal.mockResolvedValue({ id: 42, status: 'analyzing' })
    const wrapper = mount(CaptureStep1Page, { global: { plugins: [router] } })

    const file = await selectFile(wrapper)
    expect(submitButton(wrapper).attributes('disabled')).toBeUndefined()

    await submitButton(wrapper).trigger('click')
    await flushPromises()

    expect(postMeal).toHaveBeenCalledWith({ photo: file, slot: 'dinner', time: '19:00' })
    expect(useCaptureStore().pending).toEqual({ id: 42, status: 'analyzing' })
    expect(router.currentRoute.value.path).toBe('/home')
  })

  it('이전 분석이 진행 중이면 [등록] 비활성 + 안내 표시', async () => {
    const wrapper = mount(CaptureStep1Page, { global: { plugins: [router] } })
    await selectFile(wrapper)
    expect(submitButton(wrapper).attributes('disabled')).toBeUndefined()

    useCaptureStore().setAnalyzing(true)
    await flushPromises()

    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
    expect(wrapper.text()).toContain('이전 끼니를 분석하고 있어요')
  })

  it('업로드 실패 시 폼에 에러를 표시하고 머문다', async () => {
    const { ApiError } = await import('@/shared/services/http')
    postMeal.mockRejectedValue(
      new ApiError({
        message: '10MB 이하 사진만',
        status: 422,
        code: 'INVALID_INPUT',
        detail: 'photo: size exceeds limit', // 내부 진단 — 사용자에게 노출되면 안 됨
        isNetworkError: false,
      }),
    )
    const wrapper = mount(CaptureStep1Page, { global: { plugins: [router] } })
    await selectFile(wrapper)
    await submitButton(wrapper).trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.path).toBe('/capture')
    // 안전 문구로 매핑되고 서버 detail은 노출되지 않는다.
    expect(wrapper.text()).toContain('사진을 등록할 수 없어요')
    expect(wrapper.text()).not.toContain('size exceeds limit')
    expect(useCaptureStore().pending).toBeNull()
  })
})
