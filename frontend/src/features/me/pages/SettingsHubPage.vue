<script setup lang="ts">
/**
 * 설정 허브 (SettingsV1 / WebSettingsV1) — 라우트: /me/settings
 *
 * 명세(my.md#settings): 섹션형 리스트. 각 행 탭 → 서브 페이지, 로그아웃 행은 마지막.
 *
 * 진입(/me/settings/account·/goal)은 path-string 으로 라우팅 — 해당 라우트 name 은
 * 후속 커밋에서 등록되므로 named-route 링크는 렌더 시 경고를 낸다(path 는 깨끗).
 * 
 * 비밀번호 변경·연결계정·데이터 내보내기는 이번 이슈 
 * 범위 밖 — 시각적 자리(비활성)만.
 * 로그아웃은 (refresh 가 있으면) 서버 POST /auth/logout 으로 refresh token 폐기를
 * best-effort 시도한 뒤, 실패·부재와 무관하게 auth.logout() 으로 로컬 정리하고 intro 로 보낸다.
 * 자동(401) 로그아웃은 이미 토큰이 무효이므로 서버 호출을 하지 않는다(http.ts logoutToIntro).
 */
import { useRouter } from 'vue-router'
import { Card } from '@/shared/design-system'
import { authService } from '@/features/auth/api'
import { useAuthStore } from '@/features/auth/store'

const router = useRouter()
const auth = useAuthStore()

async function onLogout() {
  const refresh = auth.refreshToken
  try {
    if (refresh) await authService.postLogout(refresh)
  } catch (err) {
    // best-effort — 서버 폐기 실패(오프라인·만료·서버 오류)해도 아래 로컬 정리·이동은 보장.
    // 무음 삼킴은 실제 버그(설정·인터셉터 오류)를 가리므로 관측 로그는 남긴다.
    console.warn('[auth] logout 서버 폐기 실패 — 로컬 정리는 계속한다', err)
  }
  // 로컬 정리·intro 이동은 어떤 실패에도 보장 — 스토어/라우터 예외도 흐름 밖으로 새지 않게
  // (http.ts logoutToIntro 와 동일 정책)
  try {
    auth.logout()
    await router.push({ name: 'intro' })
  } catch (err) {
    // pinia/router 미가동 등 예외 — best-effort
    console.warn('[auth] logout 로컬 정리/이동 실패', err)
  }
}
</script>

<template>
  <main class="w-full bg-[var(--color-bg)] px-5 pt-4 md:mx-auto md:max-w-screen-xl md:px-8">
    <Card variant="surface" radius="lg" class="overflow-hidden">
      <nav
        aria-label="설정 메뉴"
        class="flex flex-col divide-y divide-[var(--color-border-soft)] text-[length:var(--font-size-body)]"
      >
        <RouterLink
          to="/me/settings/account"
          class="flex items-center justify-between px-5 py-4 text-[color:var(--color-text)] hover:bg-[var(--color-bg-muted)]"
        >
          <span>프로필 편집</span>
          <span aria-hidden="true" class="text-[color:var(--color-text-muted)]">›</span>
        </RouterLink>
        <RouterLink
          to="/me/settings/goal"
          class="flex items-center justify-between px-5 py-4 text-[color:var(--color-text)] hover:bg-[var(--color-bg-muted)]"
        >
          <span>목표 다시 설정</span>
          <span aria-hidden="true" class="text-[color:var(--color-text-muted)]">›</span>
        </RouterLink>

        <RouterLink
          to="/me/settings/password"
          class="flex items-center justify-between px-5 py-4 text-[color:var(--color-text)] hover:bg-[var(--color-bg-muted)]"
        >
          <span>비밀번호 변경</span>
          <span aria-hidden="true" class="text-[color:var(--color-text-muted)]">›</span>
        </RouterLink>

        <!-- 이번 이슈 범위 밖 — 시각적 자리(비활성, 라우트 미연결). -->
        <span
          aria-disabled="true"
          class="flex items-center justify-between px-5 py-4 text-[color:var(--color-text-muted)]"
        >
          연결계정
        </span>
        <span
          aria-disabled="true"
          class="flex items-center justify-between px-5 py-4 text-[color:var(--color-text-muted)]"
        >
          데이터 내보내기
        </span>

        <button
          type="button"
          class="flex items-center px-5 py-4 text-left text-red-500 hover:bg-[var(--color-bg-muted)]"
          @click="onLogout"
        >
          로그아웃
        </button>
      </nav>
    </Card>
  </main>
</template>
