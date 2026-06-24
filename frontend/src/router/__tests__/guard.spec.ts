import { describe, it, expect, beforeEach, vi } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/features/auth/store'
import { useMeStore } from '@/features/me/store'
import { ApiError } from '@/shared/services/http'
import { applyAuthGuard } from '../guard'

// 경량 라우터 픽스처
function makeRouter() {
  const router = createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/', name: 'intro', component: { template: '<div/>' } },
      { path: '/home', name: 'home', component: { template: '<div/>' } },
      { path: '/onboard', name: 'onboard', component: { template: '<div/>' } },
      { path: '/onboard/profile', name: 'onboard-profile', component: { template: '<div/>' } },
      { path: '/auth/login', name: 'auth-login', component: { template: '<div/>' } },
      {
        path: '/auth/kakao/callback',
        name: 'auth-kakao-callback',
        component: { template: '<div/>' },
      },
    ],
  })
  applyAuthGuard(router)
  return router
}

describe('라우터 가드', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('토큰 없으면 /home 진입 시 /로 redirect한다', async () => {
    const router = makeRouter()
    await router.push('/home')
    expect(router.currentRoute.value.path).toBe('/')
  })

  it('토큰 없어도 카카오 콜백 라우트는 공개로 통과한다', async () => {
    const router = makeRouter()
    await router.push('/auth/kakao/callback?code=abc')
    expect(router.currentRoute.value.path).toBe('/auth/kakao/callback')
  })

  it('토큰 있고 is_onboarded=false면 /home 진입 시 /onboard로 redirect한다', async () => {
    const auth = useAuthStore()
    auth.login({ access: 'tok', refresh: 'ref', is_onboarded: false })

    const router = makeRouter()
    await router.push('/home')
    expect(router.currentRoute.value.path).toMatch(/^\/onboard/)
  })

  it('토큰 있고 is_onboarded=true면 /onboard 진입 시 /home으로 redirect한다', async () => {
    const auth = useAuthStore()
    auth.login({ access: 'tok', refresh: 'ref', is_onboarded: true })

    const router = makeRouter()
    await router.push('/onboard')
    expect(router.currentRoute.value.path).toBe('/home')
  })

  it('me 미수화 상태에서 hydrate()를 await한 후 분기한다', async () => {
    const auth = useAuthStore()
    auth.login({ access: 'tok', refresh: 'ref', is_onboarded: false })

    const me = useMeStore()
    let hydrateCalled = false
    vi.spyOn(me, 'hydrate').mockImplementation(async () => {
      hydrateCalled = true
      me.$patch({ isOnboarded: false })
    })

    const router = makeRouter()
    await router.push('/home')
    expect(hydrateCalled).toBe(true)
  })

  it('hydrate가 401 ApiError로 실패하면 logout 후 /로 redirect한다', async () => {
    const auth = useAuthStore()
    auth.login({ access: 'tok', refresh: 'ref', is_onboarded: true })

    const me = useMeStore()
    vi.spyOn(me, 'hydrate').mockRejectedValue(
      new ApiError({
        message: '토큰 만료',
        status: 401,
        code: 'TOKEN_EXPIRED',
        detail: '토큰 만료',
        isNetworkError: false,
      }),
    )

    const router = makeRouter()
    await router.push('/home')

    expect(router.currentRoute.value.path).toBe('/')
    expect(auth.accessToken).toBeNull()
  })

  it('hydrate가 네트워크/5xx ApiError로 실패하면 내비게이션을 허용한다', async () => {
    const auth = useAuthStore()
    auth.login({ access: 'tok', refresh: 'ref', is_onboarded: true })

    const me = useMeStore()
    vi.spyOn(me, 'hydrate').mockRejectedValue(
      new ApiError({
        message: 'Network Error',
        status: null,
        code: null,
        detail: null,
        isNetworkError: true,
      }),
    )

    const router = makeRouter()
    await router.push('/home')

    expect(router.currentRoute.value.path).toBe('/home')
    expect(auth.accessToken).toBe('tok')
  })

  it('hydrate가 404 USER_NOT_FOUND ApiError로 실패하면 logout 후 /로 redirect한다', async () => {
    const auth = useAuthStore()
    auth.login({ access: 'tok', refresh: 'ref', is_onboarded: true })

    const me = useMeStore()
    vi.spyOn(me, 'hydrate').mockRejectedValue(
      new ApiError({
        message: '유저 없음',
        status: 404,
        code: 'USER_NOT_FOUND',
        detail: '유저 없음',
        isNetworkError: false,
      }),
    )

    const router = makeRouter()
    await router.push('/home')

    expect(router.currentRoute.value.path).toBe('/')
    expect(auth.accessToken).toBeNull()
  })

  it('hydrate가 404 MEAL_NOT_FOUND ApiError로 실패하면 내비게이션을 허용한다', async () => {
    const auth = useAuthStore()
    auth.login({ access: 'tok', refresh: 'ref', is_onboarded: true })

    const me = useMeStore()
    vi.spyOn(me, 'hydrate').mockRejectedValue(
      new ApiError({
        message: '끼니 없음',
        status: 404,
        code: 'MEAL_NOT_FOUND',
        detail: '끼니 없음',
        isNetworkError: false,
      }),
    )

    const router = makeRouter()
    await router.push('/home')

    expect(router.currentRoute.value.path).toBe('/home')
    expect(auth.accessToken).toBe('tok')
  })

  // P1 회귀: 온보딩 미완료 사용자가 /auth/login 재방문 시 /onboard로 가야 한다
  it('토큰 있고 is_onboarded=false면 /auth/login 진입 시 /onboard로 redirect한다', async () => {
    const auth = useAuthStore()
    auth.login({ access: 'tok', refresh: 'ref', is_onboarded: false })

    const router = makeRouter()
    await router.push('/auth/login')
    expect(router.currentRoute.value.path).toMatch(/^\/onboard/)
  })

  // 온보딩 완료 사용자가 /auth/login 재방문 시 /home으로 바운스해야 한다
  it('토큰 있고 is_onboarded=true면 /auth/login 진입 시 /home으로 redirect한다', async () => {
    const auth = useAuthStore()
    auth.login({ access: 'tok', refresh: 'ref', is_onboarded: true })

    const router = makeRouter()
    await router.push('/auth/login')
    expect(router.currentRoute.value.path).toBe('/home')
  })
})
