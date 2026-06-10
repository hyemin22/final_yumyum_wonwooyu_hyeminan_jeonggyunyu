import { describe, it, expect, beforeEach } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '../store'

describe('authStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
  })

  it('login()이 토큰과 is_onboarded를 저장한다', () => {
    const store = useAuthStore()
    store.login({ access: 'tok-a', refresh: 'tok-r', is_onboarded: false })

    expect(store.accessToken).toBe('tok-a')
    expect(store.refreshToken).toBe('tok-r')
    expect(store.isOnboarded).toBe(false)
    // 영속은 pinia-persist 전담 — raw localStorage 미러를 쓰지 않는다
    expect(localStorage.getItem('access_token')).toBeNull()
  })

  it('login() is_onboarded:true 도 올바르게 저장한다', () => {
    const store = useAuthStore()
    store.login({ access: 'tok-b', refresh: 'tok-r2', is_onboarded: true })

    expect(store.isOnboarded).toBe(true)
  })

  it('setTokens()가 access만 갱신하고 refresh는 유지한다', () => {
    const store = useAuthStore()
    store.login({ access: 'tok-a', refresh: 'tok-r', is_onboarded: true })

    store.setTokens('tok-new')

    expect(store.accessToken).toBe('tok-new')
    expect(store.refreshToken).toBe('tok-r')
  })

  it('setTokens()가 회전 응답이면 refresh도 교체한다', () => {
    const store = useAuthStore()
    store.login({ access: 'tok-a', refresh: 'tok-r', is_onboarded: true })

    store.setTokens('tok-new', 'tok-r-new')

    expect(store.accessToken).toBe('tok-new')
    expect(store.refreshToken).toBe('tok-r-new')
  })

  it('logout()이 토큰을 지우고 me 스토어를 reset한다', async () => {
    const { useMeStore } = await import('@/features/me/store')
    const auth = useAuthStore()
    const me = useMeStore()

    auth.login({ access: 'tok-a', refresh: 'tok-r', is_onboarded: false })
    me.$patch({ nickname: '테스터' })

    auth.logout()

    expect(auth.accessToken).toBeNull()
    expect(auth.refreshToken).toBeNull()
    expect(auth.isOnboarded).toBeNull()
    expect(me.nickname).toBeNull()
  })

  it('logout()이 과거 미러 시절의 고아 access_token 키를 정리한다', () => {
    const auth = useAuthStore()
    localStorage.setItem('access_token', 'orphan-token')

    auth.logout()

    expect(localStorage.getItem('access_token')).toBeNull()
  })
})
