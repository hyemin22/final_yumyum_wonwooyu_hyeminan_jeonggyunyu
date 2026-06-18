import { describe, it, expect, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia, type Pinia } from 'pinia'
import { createRouter, createWebHistory, type Router } from 'vue-router'
import { server } from '@/mocks/server'
import { http, HttpResponse } from 'msw'
import SettingsHubPage from '../SettingsHubPage.vue'
import { useAuthStore } from '@/features/auth/store'

const BASE = 'http://localhost:3000'

function makeRouter() {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/', name: 'intro', component: { template: '<div/>' } },
      { path: '/me/settings', name: 'me-settings', component: SettingsHubPage },
      // 컴포넌트의 path-string RouterLink(/me/settings/account 등) 경고 억제용 catch-all
      { path: '/:pathMatch(.*)*', name: 'catch-all', component: { template: '<div/>' } },
    ],
  })
}

async function mountSettings(router: Router, pinia: Pinia) {
  await router.push('/me/settings')
  await router.isReady()
  return mount(SettingsHubPage, { global: { plugins: [router, pinia] } })
}

function logoutButton(wrapper: ReturnType<typeof mount>) {
  return wrapper.findAll('button').find((b) => b.text() === '로그아웃')!
}

describe('SettingsHubPage onLogout', () => {
  let pinia: Pinia

  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('refresh 있음 + 서버 성공(204): 그 refresh로 폐기 호출 후 store를 비우고 intro로 이동한다', async () => {
    let captured: unknown = null
    server.use(
      http.post(`${BASE}/auth/logout`, async ({ request }) => {
        captured = await request.json()
        return new HttpResponse(null, { status: 204 })
      }),
    )

    const auth = useAuthStore()
    auth.setTokens('access-1', 'refresh-1')

    const router = makeRouter()
    const wrapper = await mountSettings(router, pinia)

    await logoutButton(wrapper).trigger('click')
    await flushPromises()

    expect(captured).toEqual({ refresh: 'refresh-1' })
    expect(auth.refreshToken).toBeNull()
    expect(auth.accessToken).toBeNull()
    expect(router.currentRoute.value.name).toBe('intro')
  })

  it('refresh 있음 + 서버 실패(500): best-effort로 store를 비우고 intro로 이동한다', async () => {
    let called = 0
    server.use(
      http.post(`${BASE}/auth/logout`, () => {
        called += 1
        return HttpResponse.json({ code: 'INTERNAL_ERROR', detail: '서버 오류' }, { status: 500 })
      }),
    )

    const auth = useAuthStore()
    auth.setTokens('access-1', 'refresh-1')

    const router = makeRouter()
    const wrapper = await mountSettings(router, pinia)

    await logoutButton(wrapper).trigger('click')
    await flushPromises()

    expect(called).toBe(1)
    expect(auth.refreshToken).toBeNull()
    expect(auth.accessToken).toBeNull()
    expect(router.currentRoute.value.name).toBe('intro')
  })

  it('refresh 없음(null): /auth/logout을 호출하지 않고 store를 비우고 intro로 이동한다', async () => {
    let called = 0
    server.use(
      http.post(`${BASE}/auth/logout`, () => {
        called += 1
        return new HttpResponse(null, { status: 204 })
      }),
    )

    const auth = useAuthStore()
    // access만 있고 refresh는 없는 상태 — postLogout 생략 경로
    auth.setTokens('access-1')
    expect(auth.refreshToken).toBeNull()

    const router = makeRouter()
    const wrapper = await mountSettings(router, pinia)

    await logoutButton(wrapper).trigger('click')
    await flushPromises()

    expect(called).toBe(0)
    expect(auth.refreshToken).toBeNull()
    expect(auth.accessToken).toBeNull()
    expect(router.currentRoute.value.name).toBe('intro')
  })
})
