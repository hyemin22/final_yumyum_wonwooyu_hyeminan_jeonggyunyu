import { describe, it, expect, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { createRouter, createWebHistory } from 'vue-router'
import { server } from '../../../mocks/server'
import { http, HttpResponse } from 'msw'
import EmailSignupPage from '../EmailSignupPage.vue'

const BASE = 'http://localhost:3000'

function makeRouter() {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/auth/signup', name: 'auth-signup', component: EmailSignupPage },
      { path: '/onboard', name: 'onboard', component: { template: '<div/>' } },
      { path: '/home', name: 'home', component: { template: '<div/>' } },
    ],
  })
}

describe('EmailSignupPage', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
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

    // 폼 채우기
    await wrapper.find('input[autocomplete="email"]').setValue('a@b.com')
    await wrapper.find('input[autocomplete="new-password"]').setValue('password123')
    // 비밀번호 확인 필드는 두 번째 password 타입 input
    const pwInputs = wrapper.findAll('input[type="password"]')
    await pwInputs[1]!.setValue('password123')

    await wrapper.find('form').trigger('submit')
    await new Promise((r) => setTimeout(r, 50))

    expect(router.currentRoute.value.path).toBe('/onboard')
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

    await wrapper.find('input[autocomplete="email"]').setValue('dup@b.com')
    await wrapper.find('input[autocomplete="new-password"]').setValue('password123')
    const pwInputs = wrapper.findAll('input[type="password"]')
    await pwInputs[1]!.setValue('password123')

    await wrapper.find('form').trigger('submit')
    await new Promise((r) => setTimeout(r, 50))

    expect(wrapper.text()).toContain('이미 사용 중인 이메일입니다.')
    expect(router.currentRoute.value.path).toBe('/auth/signup')
  })
})
