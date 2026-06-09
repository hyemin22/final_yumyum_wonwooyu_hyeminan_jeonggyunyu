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
      await me.hydrate()
      if (auth.isOnboarded === null) {
        auth.setOnboarded(me.isOnboarded ?? false)
      }
    }

    const onboarded = auth.isOnboarded

    // 온보딩 미완료 → 온보딩으로
    if (!onboarded && !String(to.name ?? '').startsWith('onboard')) {
      return { name: 'onboard' }
    }

    // 온보딩 완료 → 온보딩 라우트 접근 차단
    if (onboarded && String(to.name ?? '').startsWith('onboard')) {
      return { name: 'home' }
    }

    return true
  })
}
