import type { Router } from 'vue-router'
import { useAuthStore } from '@/features/auth/store'
import { useMeStore } from '@/features/me/store'
import { isApiError } from '@/shared/services/http'

const PUBLIC_ROUTES = new Set([
  'intro',
  'auth-login',
  'auth-signup',
  'auth-forgot',
  'auth-reset',
  'auth-kakao-callback',
])

export function applyAuthGuard(router: Router) {
  router.beforeEach(async (to) => {
    const auth = useAuthStore()
    const me = useMeStore()

    const hasToken = !!auth.accessToken

    // 공개 라우트 처리
    if (to.name && PUBLIC_ROUTES.has(String(to.name))) {
      // 이미 인증된 사용자가 auth 진입 페이지(login 등)를 재방문하면 홈으로 바운스
      // kakao-callback은 토큰 교환 중이므로 제외
      if (hasToken && to.name !== 'auth-kakao-callback') return { name: 'home' }
      return true
    }

    // 토큰 없으면 진입 화면으로 (intro는 /auth/login으로 redirect됨)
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
        // 인터셉터가 401에서 refresh→실패 시 logout+intro 이동까지 처리하므로,
        // 여기 도달한 401은 세션 만료 확정 — 동일 정책으로 마무리(logout은 멱등).
        // 404 USER_NOT_FOUND: 유효 JWT의 principal user가 DB에 없음(재초기화·탈퇴) — 동일하게 세션 무효.
        if (
          isApiError(err) &&
          (err.status === 401 || (err.status === 404 && err.code === 'USER_NOT_FOUND'))
        ) {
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
