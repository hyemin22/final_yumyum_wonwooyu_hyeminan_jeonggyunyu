import { describe, it, expect, beforeEach } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '../auth'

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
    expect(localStorage.getItem('access_token')).toBe('tok-a')
  })

  it('login() is_onboarded:true 도 올바르게 저장한다', () => {
    const store = useAuthStore()
    store.login({ access: 'tok-b', refresh: 'tok-r2', is_onboarded: true })

    expect(store.isOnboarded).toBe(true)
  })

  it('logout()이 토큰을 지우고 me 스토어를 reset한다', async () => {
    const { useMeStore } = await import('../me')
    const auth = useAuthStore()
    const me = useMeStore()

    auth.login({ access: 'tok-a', refresh: 'tok-r', is_onboarded: false })
    me.$patch({ nickname: '테스터' })

    auth.logout()

    expect(auth.accessToken).toBeNull()
    expect(auth.refreshToken).toBeNull()
    expect(auth.isOnboarded).toBeNull()
    expect(me.nickname).toBeNull()
    expect(localStorage.getItem('access_token')).toBeNull()
  })
})
