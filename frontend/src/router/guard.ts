import type { Router } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useMeStore } from '@/stores/me'

const PUBLIC_ROUTES = new Set(['intro', 'auth-login', 'auth-signup'])

export function applyAuthGuard(router: Router) {
  router.beforeEach(async (to) => {
    const auth = useAuthStore()
    const me = useMeStore()

    const hasToken = !!auth.accessToken

    // 공개 라우트는 통과
    if (to.name && PUBLIC_ROUTES.has(String(to.name))) return true

    // 토큰 없으면 intro로
    if (!hasToken) return { name: 'intro' }

    // me가 아직 수화되지 않았으면 GET /me로 수화
    // auth.isOnboarded가 이미 로그인 응답에서 설정된 경우 override 금지
    if (!me.hydrated) {
      try {
        await me.hydrate()
        if (auth.isOnboarded === null) {
          auth.setOnboarded(me.isOnboarded ?? false)
        }
      } catch (err: unknown) {
        const status = (err as { response?: { status?: number } })?.response?.status
        if (status === 401) {
          // 토큰 만료 → 로그아웃 후 intro로
          auth.logout()
          return { name: 'intro' }
        }
        // 네트워크/5xx 오류 — 토큰은 있으므로 현재 내비게이션 허용, 다음 진입 시 재시도
        return true
      }
    }

    const onboarded = auth.isOnboarded

    // 온보딩 미완료 → 온보딩으로 (null은 hydrate 실패 상태 — 리다이렉트 하지 않음)
    if (onboarded === false && !String(to.name ?? '').startsWith('onboard')) {
      return { name: 'onboard' }
    }

    // 온보딩 완료 → 온보딩 라우트 접근 차단
    if (onboarded === true && String(to.name ?? '').startsWith('onboard')) {
      return { name: 'home' }
    }

    return true
  })
}
