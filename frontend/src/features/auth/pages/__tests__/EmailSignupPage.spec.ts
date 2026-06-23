import { describe, it, expect, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { createRouter, createWebHistory } from 'vue-router'
import { server } from '@/mocks/server'
import { http, HttpResponse } from 'msw'
import EmailSignupPage from '../EmailSignupPage.vue'

const BASE = 'http://localhost:3000'

function makeRouter() {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/auth/signup', name: 'auth-signup', component: EmailSignupPage },
      { path: '/auth/login', name: 'auth-login', component: { template: '<div/>' } },
      { path: '/onboard', name: 'onboard', component: { template: '<div/>' } },
      { path: '/home', name: 'home', component: { template: '<div/>' } },
    ],
  })
}

/** 폼을 채우고 동의 체크박스를 체크한 뒤 제출한다 */
async function fillAndSubmit(wrapper: ReturnType<typeof mount>, email: string, password: string) {
  await wrapper.find('input[autocomplete="email"]').setValue(email)
  await wrapper.find('input[autocomplete="new-password"]').setValue(password)
  // 비밀번호 확인 필드는 두 번째 password 타입 input
  const pwInputs = wrapper.findAll('input[type="password"]')
  await pwInputs[1]!.setValue(password)
  // 동의 체크박스 체크 (실제 동의 취득 — #42 결정)
  const checkbox = wrapper.find('input[type="checkbox"]')
  await checkbox.trigger('change')
  await wrapper.find('form').trigger('submit')
  await new Promise((r) => setTimeout(r, 50))
}

describe('EmailSignupPage', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    sessionStorage.clear()
  })

  it('가입 성공 후 /onboard로 push한다 (is_onboarded:false)', async () => {
    server.use(
      http.post(`${BASE}/auth/email/signup`, () =>
        HttpResponse.json({ access: 'tok', refresh: 'ref', is_onboarded: false }),
      ),
    )

    const router = makeRouter()
    await router.push('/auth/signup')
    const wrapper = mount(EmailSignupPage, {
      global: { plugins: [router, createPinia()] },
    })

    await fillAndSubmit(wrapper, 'a@b.com', 'password123')

    expect(router.currentRoute.value.path).toBe('/onboard')
    // 가입 직후 항상 localStorage 영속 (회귀 잠금: MR #95 리뷰 #1)
    expect(localStorage.getItem('nyam_remember')).toBe('1')
  })

  it('이메일 중복(409) 시 인라인 에러를 표시한다', async () => {
    server.use(
      http.post(`${BASE}/auth/email/signup`, () =>
        HttpResponse.json({ code: 'DUPLICATE_EMAIL', detail: '이미 사용 중인 이메일' }, { status: 409 }),
      ),
    )

    const router = makeRouter()
    await router.push('/auth/signup')
    const wrapper = mount(EmailSignupPage, {
      global: { plugins: [router, createPinia()] },
    })

    await fillAndSubmit(wrapper, 'dup@b.com', 'password123')

    expect(wrapper.text()).toContain('이미 사용 중인 이메일입니다.')
    expect(router.currentRoute.value.path).toBe('/auth/signup')
  })

  it('agree_terms 미체크 시 제출이 차단된다', async () => {
    let requested = false
    server.use(
      http.post(`${BASE}/auth/email/signup`, () => {
        requested = true
        return HttpResponse.json({ access: 'tok', refresh: 'ref', is_onboarded: false })
      }),
    )

    const router = makeRouter()
    await router.push('/auth/signup')
    const wrapper = mount(EmailSignupPage, {
      global: { plugins: [router, createPinia()] },
    })

    // 체크박스 없이 제출
    await wrapper.find('input[autocomplete="email"]').setValue('a@b.com')
    await wrapper.find('input[autocomplete="new-password"]').setValue('password123')
    const pwInputs = wrapper.findAll('input[type="password"]')
    await pwInputs[1]!.setValue('password123')
    await wrapper.find('form').trigger('submit')
    await new Promise((r) => setTimeout(r, 50))

    expect(requested).toBe(false)
    expect(router.currentRoute.value.path).toBe('/auth/signup')
  })

  it('agree_terms 체크 시 agree_terms:true가 API에 전달된다', async () => {
    let body: unknown
    server.use(
      http.post(`${BASE}/auth/email/signup`, async ({ request }) => {
        body = await request.json()
        return HttpResponse.json({ access: 'tok', refresh: 'ref', is_onboarded: false })
      }),
    )

    const router = makeRouter()
    await router.push('/auth/signup')
    const wrapper = mount(EmailSignupPage, {
      global: { plugins: [router, createPinia()] },
    })

    await fillAndSubmit(wrapper, 'a@b.com', 'password123')

    expect((body as Record<string, unknown>).agree_terms).toBe(true)
  })
})
