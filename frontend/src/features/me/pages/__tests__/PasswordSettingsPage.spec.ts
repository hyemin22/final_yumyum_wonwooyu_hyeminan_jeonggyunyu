import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { createRouter, createWebHistory } from 'vue-router'
import { server } from '@/mocks/server'
import { http, HttpResponse } from 'msw'
import { useAuthStore } from '@/features/auth/store'
import PasswordSettingsPage from '../PasswordSettingsPage.vue'

const BASE = 'http://localhost:3000'

function makeRouter() {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/me/settings', name: 'me-settings', component: { template: '<div/>' } },
      {
        path: '/me/settings/password',
        name: 'me-settings-password',
        component: PasswordSettingsPage,
      },
    ],
  })
}

/** 폼 입력 헬퍼 — 현재/새/확인을 순서대로 채운다(모두 password 타입). */
async function fillForm(
  wrapper: ReturnType<typeof mount>,
  current: string,
  next: string,
  confirm: string,
) {
  await wrapper.find('input[autocomplete="current-password"]').setValue(current)
  const pwInputs = wrapper.findAll('input[autocomplete="new-password"]')
  await pwInputs[0]!.setValue(next)
  await pwInputs[1]!.setValue(confirm)
}

describe('PasswordSettingsPage', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    // 401 응답이 인터셉터의 refresh 단일비행을 타도 결정적으로 끝나도록 토큰을 시드한다.
    // (refresh 성공 → 1회 재시도 → 동일 401 → ApiError(401) throw, 실 router push 없음)
    const auth = useAuthStore()
    auth.setTokens('seed-access', 'seed-refresh')
  })

  it('잘못된 현재 비번(401) → 에러 표시, 허브로 이동하지 않는다', async () => {
    server.use(
      http.post(`${BASE}/auth/password/change`, () =>
        HttpResponse.json(
          { code: 'INVALID_PASSWORD', detail: '현재 비밀번호가 일치하지 않습니다.' },
          { status: 401 },
        ),
      ),
    )

    const router = makeRouter()
    await router.push('/me/settings/password')
    await router.isReady()
    const backSpy = vi.spyOn(router, 'back')
    const wrapper = mount(PasswordSettingsPage, {
      global: { plugins: [router] },
    })

    await fillForm(wrapper, 'wrong-password', 'newpassword123', 'newpassword123')
    await wrapper.find('form').trigger('submit')
    await new Promise((r) => setTimeout(r, 50))

    expect(wrapper.text()).toContain('현재 비밀번호가 일치하지 않습니다.')
    expect(backSpy).not.toHaveBeenCalled()
    expect(router.currentRoute.value.name).toBe('me-settings-password')
  })

  it('새 비번 8자 미만 → 클라이언트 검증으로 차단(서버 호출·네비 없음)', async () => {
    const handler = vi.fn<() => HttpResponse<null>>(() => new HttpResponse(null, { status: 204 }))
    server.use(http.post(`${BASE}/auth/password/change`, handler))

    const router = makeRouter()
    await router.push('/me/settings/password')
    await router.isReady()
    const backSpy = vi.spyOn(router, 'back')
    const wrapper = mount(PasswordSettingsPage, {
      global: { plugins: [router] },
    })

    await fillForm(wrapper, 'password123', 'short12', 'short12')
    await wrapper.find('form').trigger('submit')
    await new Promise((r) => setTimeout(r, 50))

    expect(wrapper.text()).toContain('비밀번호는 8자 이상이어야 합니다.')
    expect(handler).not.toHaveBeenCalled()
    expect(backSpy).not.toHaveBeenCalled()
    expect(router.currentRoute.value.name).toBe('me-settings-password')
  })

  it('확인 불일치 → 클라이언트 검증으로 차단(네비 없음)', async () => {
    const handler = vi.fn<() => HttpResponse<null>>(() => new HttpResponse(null, { status: 204 }))
    server.use(http.post(`${BASE}/auth/password/change`, handler))

    const router = makeRouter()
    await router.push('/me/settings/password')
    await router.isReady()
    const backSpy = vi.spyOn(router, 'back')
    const wrapper = mount(PasswordSettingsPage, {
      global: { plugins: [router] },
    })

    await fillForm(wrapper, 'password123', 'newpassword123', 'different456')
    await wrapper.find('form').trigger('submit')
    await new Promise((r) => setTimeout(r, 50))

    expect(wrapper.text()).toContain('비밀번호가 일치하지 않습니다.')
    expect(handler).not.toHaveBeenCalled()
    expect(backSpy).not.toHaveBeenCalled()
    expect(router.currentRoute.value.name).toBe('me-settings-password')
  })

  it('성공(204) → 설정 허브로 복귀(router.back 호출)', async () => {
    // 기본 핸들러(db.ts password 'password123' / 204)로 충분 — 명시 오버라이드로 의도 고정
    server.use(
      http.post(`${BASE}/auth/password/change`, () => new HttpResponse(null, { status: 204 })),
    )

    const router = makeRouter()
    await router.push('/me/settings/password')
    await router.isReady()
    const backSpy = vi.spyOn(router, 'back')
    const wrapper = mount(PasswordSettingsPage, {
      global: { plugins: [router] },
    })

    await fillForm(wrapper, 'password123', 'newpassword123', 'newpassword123')
    await wrapper.find('form').trigger('submit')
    await new Promise((r) => setTimeout(r, 50))

    expect(backSpy).toHaveBeenCalledTimes(1)
  })
})
