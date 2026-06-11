<script setup lang="ts">
/**
 * 진입(시작 화면) — 프로토타입: AuthV2 / WebV5
 * 라우트: /
 * 다음: /auth/login, /auth/signup, kauth.kakao.com → /auth/kakao/callback (카카오로 계속)
 */
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { redirectToKakaoAuthorize } from '@/features/auth/kakao'
import { Button } from '@/shared/design-system'

const router = useRouter()

const todayBadge = computed(() => {
  const s = new Intl.DateTimeFormat('en-US', { month: 'short', day: 'numeric' }).format(new Date())
  return `TODAY · ${s.toUpperCase()}`
})
</script>

<template>
  <main
    class="mx-auto flex min-h-dvh max-w-screen-md flex-col items-center justify-between gap-10 px-6 pt-16 pb-10"
  >
    <header class="flex flex-col items-center gap-3">
      <div
        aria-hidden="true"
        class="grid size-16 place-items-center rounded-[var(--radius-lg)] bg-[var(--color-brand)] text-[30px] font-extrabold text-[color:var(--color-text-on-brand)] shadow-[var(--shadow-brand)]"
      >
        n
      </div>
      <p class="text-[length:var(--font-size-label)] font-semibold tracking-widest text-[color:var(--color-text-soft)]">
        {{ todayBadge }}
      </p>
    </header>

    <section class="flex flex-1 flex-col items-center justify-center text-center">
      <h1 class="text-[length:var(--font-size-display)] font-extrabold leading-tight text-[color:var(--color-text)]">
        찍어두면<br />레시피가 됩니다
      </h1>
      <p class="mt-4 max-w-sm text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
        한 끼 사진 한 장이 칼로리, 영양정보,<br />비슷한 레시피 영상까지 자동으로 정리해드려요.
      </p>
    </section>

    <section class="flex w-full max-w-sm flex-col gap-3">
      <Button size="lg" variant="primary" @click="redirectToKakaoAuthorize()">K · 카카오로 계속</Button>
      <Button size="lg" variant="secondary" @click="router.push('/auth/login')">
        이메일로 로그인
      </Button>
      <button
        type="button"
        class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)] underline-offset-4 hover:underline"
        @click="router.push('/auth/signup')"
      >
        아직 회원이 아니신가요? 가입하기 →
      </button>
    </section>

    <footer class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
      NYAMNYAM · 2026
    </footer>
  </main>
</template>
