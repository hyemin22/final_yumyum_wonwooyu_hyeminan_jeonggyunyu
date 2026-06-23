import { describe, it, expect, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia, type Pinia } from 'pinia'
import { createRouter, createWebHistory, type Router } from 'vue-router'
import { server } from '@/mocks/server'
import { http, HttpResponse } from 'msw'
import { useAuthStore } from '@/features/auth/store'
import EmailLoginPage from '../EmailLoginPage.vue'

const BASE = 'http://localhost:3000'

function makeRouter() {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/auth/login', name: 'auth-login', component: EmailLoginPage },
      { path: '/auth/forgot', name: 'auth-forgot', component: { template: '<div/>' } },
      { path: '/onboard', name: 'onboard', component: { template: '<div/>' } },
      { path: '/home', name: 'home', component: { template: '<div/>' } },
    ],
  })
}

async function mountAndSubmit(router: Router, pinia: Pinia) {
  await router.push('/auth/login')
  const wrapper = mount(EmailLoginPage, { global: { plugins: [router, pinia] } })

  await wrapper.find('input[autocomplete="email"]').setValue('a@b.com')
  await wrapper.find('input[autocomplete="current-password"]').setValue('password123')

  await wrapper.find('form').trigger('submit')
  await new Promise((r) => setTimeout(r, 50))
  return wrapper
}

describe('EmailLoginPage', () => {
  let pinia: Pinia

  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
    localStorage.clear()
    sessionStorage.clear()
  })

  it('로그인 성공(is_onboarded:false) 시 토큰 저장 후 /onboard로 push한다', async () => {
    let body: unknown
    server.use(
      http.post(`${BASE}/auth/email/login`, async ({ request }) => {
        body = await request.json()
        return HttpResponse.json({ access: 'tok', refresh: 'ref', is_onboarded: false })
      }),
    )

    const router = makeRouter()
    await mountAndSubmit(router, pinia)

    expect(body).toEqual({ email: 'a@b.com', password: 'password123' })
    expect(router.currentRoute.value.path).toBe('/onboard')
    const auth = useAuthStore()
    expect(auth.accessToken).toBe('tok')
    expect(auth.refreshToken).toBe('ref')
    expect(auth.isOnboarded).toBe(false)
    // 기본 체크박스(remember=true) 경로 → localStorage 영속 (캡처 정합, 회귀 잠금)
    expect(localStorage.getItem('nyam_remember')).toBe('1')
  })

  it('로그인 성공(is_onboarded:true) 시 /home으로 push한다', async () => {
    server.use(
      http.post(`${BASE}/auth/email/login`, () =>
        HttpResponse.json({ access: 'tok', refresh: 'ref', is_onboarded: true }),
      ),
    )

    const router = makeRouter()
    await mountAndSubmit(router, pinia)

    expect(router.currentRoute.value.path).toBe('/home')
  })

  it('401(자격 증명 실패) 시 인라인 에러를 표시하고 잔류한다', async () => {
    server.use(
      http.post(`${BASE}/auth/email/login`, () =>
        HttpResponse.json(
          { code: 'INVALID_CREDENTIALS', detail: '이메일 또는 비밀번호가 올바르지 않습니다' },
          { status: 401 },
        ),
      ),
    )

    const router = makeRouter()
    const wrapper = await mountAndSubmit(router, pinia)

    expect(wrapper.text()).toContain('이메일 또는 비밀번호가 맞지 않습니다.')
    expect(router.currentRoute.value.path).toBe('/auth/login')
    expect(useAuthStore().accessToken).toBeNull()
  })

  it('네트워크 오류 시 일반 에러를 표시하고 잔류한다', async () => {
    server.use(http.post(`${BASE}/auth/email/login`, () => HttpResponse.error()))

    const router = makeRouter()
    const wrapper = await mountAndSubmit(router, pinia)

    expect(wrapper.text()).toContain('로그인에 실패했습니다. 잠시 후 다시 시도해주세요.')
    expect(router.currentRoute.value.path).toBe('/auth/login')
    expect(useAuthStore().accessToken).toBeNull()
  })
})
