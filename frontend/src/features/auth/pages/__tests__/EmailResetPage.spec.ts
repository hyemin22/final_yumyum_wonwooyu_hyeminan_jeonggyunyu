import { describe, it, expect, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia, type Pinia } from 'pinia'
import { createRouter, createWebHistory, type Router } from 'vue-router'
import { server } from '@/mocks/server'
import { http, HttpResponse } from 'msw'
import EmailResetPage from '../EmailResetPage.vue'

const BASE = 'http://localhost:3000'
const VALID_TOKEN = 'valid-reset-token'

function makeRouter() {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/auth/reset', name: 'auth-reset', component: EmailResetPage },
      { path: '/auth/login', name: 'auth-login', component: { template: '<div/>' } },
      { path: '/auth/forgot', name: 'auth-forgot', component: { template: '<div/>' } },
    ],
  })
}

async function mountAt(router: Router, pinia: Pinia, query = '') {
  await router.push(`/auth/reset${query}`)
  const wrapper = mount(EmailResetPage, { global: { plugins: [router, pinia] } })
  return wrapper
}

async function fillAndSubmit(wrapper: ReturnType<typeof mount>, pw: string, confirm: string) {
  const inputs = wrapper.findAll('input[autocomplete="new-password"]')
  await inputs[0]!.setValue(pw)
  await inputs[1]!.setValue(confirm)
  await wrapper.find('form').trigger('submit')
  await new Promise((r) => setTimeout(r, 50))
}

describe('EmailResetPage', () => {
  let pinia: Pinia

  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('유효 토큰 + 정책 충족 시 204 → auth-login(/auth/login)으로 라우팅하고 body가 snake_case다', async () => {
    let body: unknown
    server.use(
      http.post(`${BASE}/auth/password/reset`, async ({ request }) => {
        body = await request.json()
        return new HttpResponse(null, { status: 204 })
      }),
    )

    const router = makeRouter()
    const wrapper = await mountAt(router, pinia, `?token=${VALID_TOKEN}`)
    await fillAndSubmit(wrapper, 'newpassword1', 'newpassword1')

    expect(body).toEqual({ reset_token: VALID_TOKEN, new_password: 'newpassword1' })
    expect(router.currentRoute.value.path).toBe('/auth/login')
  })

  it('토큰 무효(400 INVALID_RESET_TOKEN) 시 인라인 에러를 노출하고 잔류한다', async () => {
    server.use(
      http.post(`${BASE}/auth/password/reset`, () =>
        HttpResponse.json(
          { code: 'INVALID_RESET_TOKEN', detail: '재설정 토큰이 유효하지 않습니다.' },
          { status: 400 },
        ),
      ),
    )

    const router = makeRouter()
    const wrapper = await mountAt(router, pinia, '?token=expired-token')
    await fillAndSubmit(wrapper, 'newpassword1', 'newpassword1')

    expect(wrapper.text()).toContain('유효하지 않거나 만료된 링크입니다. 다시 요청해 주세요.')
    expect(router.currentRoute.value.path).toBe('/auth/reset')
  })

  it('클라 검증 미충족(8자 미만) 시 인라인 에러 + 네트워크 요청 미발생 + 잔류한다', async () => {
    let requested = false
    server.use(
      http.post(`${BASE}/auth/password/reset`, () => {
        requested = true
        return new HttpResponse(null, { status: 204 })
      }),
    )

    const router = makeRouter()
    const wrapper = await mountAt(router, pinia, `?token=${VALID_TOKEN}`)
    await fillAndSubmit(wrapper, 'short', 'short')

    expect(wrapper.text()).toContain('비밀번호는 8자 이상이어야 합니다.')
    expect(requested).toBe(false)
    expect(router.currentRoute.value.path).toBe('/auth/reset')
  })

  it('클라 검증 미충족(불일치) 시 인라인 에러 + 네트워크 요청 미발생 + 잔류한다', async () => {
    let requested = false
    server.use(
      http.post(`${BASE}/auth/password/reset`, () => {
        requested = true
        return new HttpResponse(null, { status: 204 })
      }),
    )

    const router = makeRouter()
    const wrapper = await mountAt(router, pinia, `?token=${VALID_TOKEN}`)
    await fillAndSubmit(wrapper, 'newpassword1', 'different1')

    expect(wrapper.text()).toContain('비밀번호가 일치하지 않습니다.')
    expect(requested).toBe(false)
    expect(router.currentRoute.value.path).toBe('/auth/reset')
  })

  it('토큰 누락 시 안내 + 폼 미노출(요청 불가)', async () => {
    const router = makeRouter()
    const wrapper = await mountAt(router, pinia, '')

    expect(wrapper.text()).toContain('유효하지 않은 접근입니다')
    expect(wrapper.find('form').exists()).toBe(false)
  })
})
