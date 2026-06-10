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

    return { accessToken, refreshToken, isOnboarded, login, logout, setOnboarded }
  },
  { persist: true },
)
