import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { AuthResponse } from '@/types/api'
import { useMeStore } from './me'

export const useAuthStore = defineStore(
  'auth',
  () => {
    const accessToken = ref<string | null>(null)
    const refreshToken = ref<string | null>(null)
    const isOnboarded = ref<boolean | null>(null)

    function login(payload: AuthResponse) {
      accessToken.value = payload.access
      refreshToken.value = payload.refresh
      isOnboarded.value = payload.is_onboarded
      localStorage.setItem('access_token', payload.access)
    }

    /** refresh 성공 시 토큰 갱신 — refresh는 회전(rotation) 응답일 때만 교체 */
    function setTokens(access: string, refresh?: string) {
      accessToken.value = access
      if (refresh !== undefined) refreshToken.value = refresh
      localStorage.setItem('access_token', access)
    }

    function logout() {
      accessToken.value = null
      refreshToken.value = null
      isOnboarded.value = null
      localStorage.removeItem('access_token')
      sessionStorage.removeItem('onboard_preview')
      useMeStore().$reset()
    }

    function setOnboarded(value: boolean) {
      isOnboarded.value = value
    }

    return { accessToken, refreshToken, isOnboarded, login, logout, setOnboarded, setTokens }
  },
  { persist: true },
)
