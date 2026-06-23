import { defineStore } from 'pinia'
import { ref } from 'vue'
// persist 옵션 타입 증강 로드 — main.ts를 포함하지 않는 컴파일(vitest 프로젝트)에서도 유효하도록
import type {} from 'pinia-plugin-persistedstate'
import type { AuthResponse } from '@/shared/types/api'
import { useMeStore } from '@/features/me/store'
import { rememberStorage, setRemember, clearRemember } from './persist'

// 토큰 영속은 pinia-persist + rememberStorage 어댑터가 단일 진실원으로 전담한다.
// remember=true  → localStorage 영속 (브라우저 닫아도 유지)
// remember=false → sessionStorage (브라우저 종료 시 만료)
// raw localStorage 'access_token' 미러는 제거됨 — logout의 removeItem은 고아 키 1회 정리용.
export const useAuthStore = defineStore(
  'auth',
  () => {
    const accessToken = ref<string | null>(null)
    const refreshToken = ref<string | null>(null)
    const isOnboarded = ref<boolean | null>(null)

    /**
     * @param remember true → localStorage 영속, false(기본) → sessionStorage
     */
    function login(payload: AuthResponse, remember = false) {
      setRemember(remember)
      accessToken.value = payload.access
      refreshToken.value = payload.refresh
      isOnboarded.value = payload.is_onboarded
    }

    /** refresh 성공 시 토큰 갱신 — refresh는 회전(rotation) 응답일 때만 교체 */
    function setTokens(access: string, refresh?: string) {
      accessToken.value = access
      if (refresh !== undefined) refreshToken.value = refresh
    }

    function logout() {
      accessToken.value = null
      refreshToken.value = null
      isOnboarded.value = null
      // 고아 미러 키 정리 (과거 구현 호환)
      localStorage.removeItem('access_token')
      // pinia-persist 키 양쪽 제거 (스토리지 전환 잔류 방지)
      localStorage.removeItem('auth')
      sessionStorage.removeItem('auth')
      clearRemember()
      sessionStorage.removeItem('onboard_preview')
      useMeStore().$reset()
    }

    function setOnboarded(value: boolean) {
      isOnboarded.value = value
    }

    return { accessToken, refreshToken, isOnboarded, login, logout, setOnboarded, setTokens }
  },
  { persist: { storage: rememberStorage } },
)
