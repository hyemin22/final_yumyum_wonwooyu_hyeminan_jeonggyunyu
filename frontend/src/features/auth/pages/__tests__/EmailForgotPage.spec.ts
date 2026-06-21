import { describe, it, expect, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia, type Pinia } from 'pinia'
import { createRouter, createWebHistory, type Router } from 'vue-router'
import { server } from '@/mocks/server'
import { http, HttpResponse } from 'msw'
import EmailForgotPage from '../EmailForgotPage.vue'

const BASE = 'http://localhost:3000'

function makeRouter() {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/auth/forgot', name: 'auth-forgot', component: EmailForgotPage },
      { path: '/auth/login', name: 'auth-login', component: { template: '<div/>' } },
    ],
  })
}

async function mountAndSubmit(router: Router, pinia: Pinia) {
  await router.push('/auth/forgot')
  const wrapper = mount(EmailForgotPage, { global: { plugins: [router, pinia] } })

  await wrapper.find('input[autocomplete="email"]').setValue('a@b.com')

  await wrapper.find('form').trigger('submit')
  await new Promise((r) => setTimeout(r, 50))
  return wrapper
}

describe('EmailForgotPage', () => {
  let pinia: Pinia

  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('성공(204) 시 안내 메시지를 노출하고 라우팅하지 않는다', async () => {
    let body: unknown
    server.use(
      http.post(`${BASE}/auth/password/forgot`, async ({ request }) => {
        body = await request.json()
        return new HttpResponse(null, { status: 204 })
      }),
    )

    const router = makeRouter()
    const wrapper = await mountAndSubmit(router, pinia)

    expect(body).toEqual({ email: 'a@b.com' })
    expect(wrapper.text()).toContain(
      '입력하신 이메일로 재설정 링크를 보냈습니다. 메일함을 확인해 주세요.',
    )
    // 자동 라우팅 없이 현재 경로 잔류(토큰은 메일로만 전달)
    expect(router.currentRoute.value.path).toBe('/auth/forgot')
  })

  it('네트워크 오류 시 일반 에러를 표시하고 잔류한다', async () => {
    server.use(http.post(`${BASE}/auth/password/forgot`, () => HttpResponse.error()))

    const router = makeRouter()
    const wrapper = await mountAndSubmit(router, pinia)

    expect(wrapper.text()).toContain('요청에 실패했습니다. 잠시 후 다시 시도해 주세요.')
    expect(wrapper.text()).not.toContain('재설정 링크를 보냈습니다')
    expect(router.currentRoute.value.path).toBe('/auth/forgot')
  })
})
