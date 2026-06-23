<script setup lang="ts">
/**
 * 진입(시작 화면) — 프로토타입: AuthV2 / WebV5
 * 라우트: /
 * 다음: /auth/login, /auth/signup, kauth.kakao.com → /auth/kakao/callback (카카오로 계속)
 * #42: 웹 split-hero 정합 (AuthSplitLayout 재사용, thumbnails 모드)
 * 웹에서 auth(/)와 authLogin(/auth/login)은 동일 컴포넌트(WebV5)를 공유 — 라우트 분리 유지
 */
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { redirectToKakaoAuthorize } from '@/features/auth/kakao'
import { Button } from '@/shared/design-system'
import AuthSplitLayout from '../components/AuthSplitLayout.vue'

const router = useRouter()

const todayBadge = computed(() => {
  const s = new Intl.DateTimeFormat('en-US', { month: 'short', day: 'numeric' }).format(new Date())
  return `TODAY · ${s.toUpperCase()}`
})
</script>

<template>
  <AuthSplitLayout :thumbnails="true" :today-badge="todayBadge">
    <!-- ── 히어로 슬롯 ── -->
    <template #hero-heading>찍어두면<br />레시피가 됩니다</template>
    <template #hero-body>
      한 끼 사진 한 장이 칼로리, 영양정보,<br />비슷한 레시피 영상까지 자동으로 정리해드려요.
    </template>

    <!-- ── 모바일 상단 (lg:hidden) — 앱 진입 화면 ── -->
    <template #mobile-top>
      <!-- 앱 캡처: 배경 일러스트(에셋 미존재 → Non-goal) → 상단 여백만 확보 -->
      <div class="pt-24" aria-hidden="true" />
    </template>

    <!-- ── 폼 패널 콘텐츠: 모바일=앱 CTA, 웹=로그인 진입 ── -->
    <div class="flex flex-col gap-4">
      <!-- 모바일 전용 타이틀 -->
      <div class="mb-4 lg:hidden">
        <h1
          class="text-[length:var(--font-size-display)] font-extrabold leading-tight text-[color:var(--color-text)]"
        >
          오늘 뭐 먹었지?
        </h1>
        <p class="mt-3 text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
          찍기만 해도 영양분석부터 레시피까지
        </p>
      </div>

      <!-- 웹 전용 헤딩 -->
      <div class="mb-2 hidden lg:block">
        <h1
          class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]"
        >
          다시 오셨네요
        </h1>
        <p class="mt-1 text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
          오늘의 식단을 이어서 기록해보세요
        </p>
      </div>

      <!-- 카카오 CTA — 모바일=메인 CTA, 웹=진입 -->
      <Button size="lg" variant="kakao" @click="redirectToKakaoAuthorize()">
        🐾 카카오로 계속
      </Button>

      <!-- 이메일 버튼 -->
      <Button size="lg" variant="secondary" @click="router.push('/auth/login')">
        ✉ 이메일로 계속
      </Button>

      <!-- 이미 계정 있는 사용자 링크 -->
      <p class="text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
        이미 계정이 있나요?
        <RouterLink
          :to="{ name: 'auth-login' }"
          class="font-semibold text-[color:var(--color-brand-deep)] hover:underline"
        >
          로그인
        </RouterLink>
      </p>

      <!-- NYAMNYAM · 2026 footer (모바일 전용 — 웹은 히어로 패널에 있음) -->
      <p
        class="mt-6 text-center text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)] lg:hidden"
      >
        NYAMNYAM · 2026
      </p>
    </div>
  </AuthSplitLayout>
</template>
