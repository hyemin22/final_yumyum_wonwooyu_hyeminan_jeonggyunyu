import { describe, it, expect, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia, type Pinia } from 'pinia'
import { createRouter, createWebHistory, type Router } from 'vue-router'
import { server } from '@/mocks/server'
import { http, HttpResponse } from 'msw'
import { useAuthStore } from '@/features/auth/store'
import { buildKakaoAuthorizeUrl } from '@/features/auth/kakao'
import KakaoCallbackPage from '../KakaoCallbackPage.vue'

const BASE = 'http://localhost:3000'

function makeRouter() {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/', name: 'intro', component: { template: '<div/>' } },
      {
        path: '/auth/kakao/callback',
        name: 'auth-kakao-callback',
        component: KakaoCallbackPage,
      },
      { path: '/onboard', name: 'onboard', component: { template: '<div/>' } },
      { path: '/home', name: 'home', component: { template: '<div/>' } },
    ],
  })
}

/** 실제 authorize 시작 흐름과 동일하게 state를 발급·저장하고 그 값을 반환 */
function seedState(): string {
  return new URL(buildKakaoAuthorizeUrl()).searchParams.get('state')!
}

async function mountAt(router: Router, pinia: Pinia, url: string) {
  await router.push(url)
  const wrapper = mount(KakaoCallbackPage, { global: { plugins: [router, pinia] } })
  // onMounted의 비동기 교환 완료 대기
  await new Promise((r) => setTimeout(r, 50))
  return wrapper
}

describe('KakaoCallbackPage', () => {
  let pinia: Pinia

  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
    localStorage.clear()
    sessionStorage.clear()
  })

  it('code 교환 성공(is_onboarded:false) 시 토큰 저장 후 /onboard로 replace한다', async () => {
    let body: unknown
    server.use(
      http.post(`${BASE}/auth/kakao`, async ({ request }) => {
        body = await request.json()
        return HttpResponse.json({ access: 'tok', refresh: 'ref', is_onboarded: false })
      }),
    )

    const state = seedState()
    const router = makeRouter()
    await mountAt(router, pinia, `/auth/kakao/callback?code=abc&state=${state}`)

    expect(body).toEqual({
      code: 'abc',
      redirect_uri: 'http://localhost:3000/auth/kakao/callback',
    })
    expect(router.currentRoute.value.path).toBe('/onboard')
    const auth = useAuthStore()
    expect(auth.accessToken).toBe('tok')
    expect(auth.refreshToken).toBe('ref')
    expect(auth.isOnboarded).toBe(false)
    // 소셜 로그인 항상 localStorage 영속 (회귀 잠금: MR #95 리뷰 #1)
    expect(localStorage.getItem('nyam_remember')).toBe('1')
  })

  it('code 교환 성공(is_onboarded:true) 시 /home으로 replace한다', async () => {
    server.use(
      http.post(`${BASE}/auth/kakao`, () =>
        HttpResponse.json({ access: 'tok', refresh: 'ref', is_onboarded: true }),
      ),
    )

    const state = seedState()
    const router = makeRouter()
    await mountAt(router, pinia, `/auth/kakao/callback?code=abc&state=${state}`)

    expect(router.currentRoute.value.path).toBe('/home')
  })

  it('동의 취소(?error=access_denied) 시 API 호출 없이 취소 안내를 표시한다', async () => {
    // /auth/kakao 핸들러 미등록 — 호출되면 onUnhandledRequest:'error'로 교환이 실패해
    // "실패했습니다" 문구가 뜨므로, 아래 단언이 API 미호출까지 검증한다
    const router = makeRouter()
    const wrapper = await mountAt(router, pinia, '/auth/kakao/callback?error=access_denied')

    expect(wrapper.text()).toContain('카카오 로그인이 취소되었습니다.')
    expect(router.currentRoute.value.path).toBe('/auth/kakao/callback')
  })

  it('code 없이 직접 진입하면 잘못된 접근 안내를 표시한다', async () => {
    const router = makeRouter()
    const wrapper = await mountAt(router, pinia, '/auth/kakao/callback')

    expect(wrapper.text()).toContain('잘못된 접근입니다.')
  })

  it('state가 저장값과 다르면(외부 주입 콜백 URL) API 호출 없이 거부한다', async () => {
    seedState()
    const router = makeRouter()
    const wrapper = await mountAt(router, pinia, '/auth/kakao/callback?code=abc&state=forged')

    expect(wrapper.text()).toContain('잘못된 접근입니다.')
    expect(useAuthStore().accessToken).toBeNull()
  })

  it('백엔드 401(code 만료·재사용) 시 실패 안내를 표시하고 잔류한다', async () => {
    server.use(
      http.post(`${BASE}/auth/kakao`, () =>
        HttpResponse.json(
          { code: 'INVALID_TOKEN', detail: '유효하지 않은 토큰입니다' },
          { status: 401 },
        ),
      ),
    )

    const state = seedState()
    const router = makeRouter()
    const wrapper = await mountAt(router, pinia, `/auth/kakao/callback?code=expired&state=${state}`)

    expect(wrapper.text()).toContain('카카오 로그인에 실패했습니다.')
    expect(router.currentRoute.value.path).toBe('/auth/kakao/callback')
    expect(useAuthStore().accessToken).toBeNull()
  })
})
