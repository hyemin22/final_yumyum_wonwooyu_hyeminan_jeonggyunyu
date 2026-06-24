<script setup lang="ts">
/**
 * 이메일 로그인 — 프로토타입: AuthV1 / WebV5
 * 라우트: /auth/login
 * 다음: /home (성공, 온보딩 미완료 시 /onboard) / /auth/forgot / /auth/signup
 * #42: 웹 split-hero 정합, 카카오 노랑, 로그인 상태 유지(옵션 B)
 */
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { authService } from '@/features/auth/api'
import { redirectToKakaoAuthorize } from '@/features/auth/kakao'
import { useAuthStore } from '@/features/auth/store'
import { Button, Checkbox, Input } from '@/shared/design-system'
import { isApiError } from '@/shared/services/http'
import AuthSplitLayout from '../components/AuthSplitLayout.vue'

const router = useRouter()
const auth = useAuthStore()
const email = ref('')
const password = ref('')
// 기본 true: 캡처(authLogin-web.png)에서 체크박스 기본 체크됨. 모바일은 체크박스 hidden이라 이 기본값으로 항상 영속.
const remember = ref(true)
const submitting = ref(false)
const formError = ref<string>()

const canSubmit = computed(() => email.value.length > 0 && password.value.length > 0)

const todayBadge = computed(() => {
  const s = new Intl.DateTimeFormat('en-US', { month: 'short', day: 'numeric' }).format(new Date())
  return `TODAY · ${s.toUpperCase()}`
})

async function onSubmit() {
  if (!canSubmit.value || submitting.value) return
  formError.value = undefined
  submitting.value = true
  try {
    const data = await authService.postEmailLogin({
      email: email.value,
      password: password.value,
    })
    auth.login(data, remember.value)
    router.push(data.is_onboarded ? '/home' : '/onboard')
  } catch (e: unknown) {
    if (isApiError(e) && e.status === 401)
      formError.value = '이메일 또는 비밀번호가 맞지 않습니다.'
    else formError.value = '로그인에 실패했습니다. 잠시 후 다시 시도해주세요.'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <AuthSplitLayout :thumbnails="true" :today-badge="todayBadge">
    <!-- ── 히어로 슬롯 ── -->
    <template #hero-heading>찍어두면<br />레시피가 됩니다</template>
    <template #hero-body>
      한 끼 사진 한 장이 칼로리, 영양정보,<br />비슷한 레시피 영상까지 자동으로 정리해드려요.
    </template>

    <!-- ── 모바일 상단 (lg:hidden) ── -->
    <template #mobile-top>
      <div class="px-8 pt-12 pb-2">
        <p
          class="text-[length:var(--font-size-label)] font-bold tracking-widest text-[color:var(--color-brand-deep)]"
        >
          SnapEat
        </p>
        <h1
          class="mt-1 text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]"
        >
          오늘의 한 끼, 기록해보세요
        </h1>
      </div>
    </template>

    <!-- ── 폼 패널 콘텐츠 ── -->
    <div class="flex flex-col gap-5">
      <!-- 웹 전용 헤딩 (모바일 hidden) -->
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

      <!-- 웹 전용 카카오 버튼 (상단) -->
      <Button
        class="hidden lg:inline-flex"
        size="lg"
        variant="kakao"
        @click="redirectToKakaoAuthorize()"
      >
        🐾 카카오로 계속
      </Button>

      <!-- 웹 전용 구분선 -->
      <div
        class="hidden lg:flex items-center gap-3 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
      >
        <div class="h-px flex-1 bg-[var(--color-border)]" />
        <span>또는 이메일로</span>
        <div class="h-px flex-1 bg-[var(--color-border)]" />
      </div>

      <!-- 공통 폼 -->
      <form class="flex flex-col gap-5" novalidate @submit.prevent="onSubmit">
        <Input
          v-model="email"
          label="이메일"
          type="email"
          autocomplete="email"
          inputmode="email"
          placeholder="your@email.com"
          size="lg"
        />

        <!-- 비밀번호 필드 — 라벨 + 찾기 링크 같은 행 -->
        <div class="flex flex-col gap-1">
          <div class="flex items-center justify-between">
            <span
              class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]"
            >
              비밀번호
            </span>
            <RouterLink
              :to="{ name: 'auth-forgot' }"
              class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)] hover:underline"
            >
              비밀번호 찾기
            </RouterLink>
          </div>
          <Input
            v-model="password"
            type="password"
            autocomplete="current-password"
            placeholder="••••••••"
            size="lg"
            :error="formError"
          />
        </div>

        <!-- 로그인 상태 유지 체크박스 (웹 전용) -->
        <Checkbox
          v-model="remember"
          label="로그인 상태 유지"
          class="hidden lg:inline-flex"
        />

        <Button
          type="submit"
          size="lg"
          variant="primary"
          :disabled="!canSubmit"
          :loading="submitting"
        >
          로그인<span class="hidden lg:inline"> →</span>
        </Button>
      </form>

      <!-- 모바일 전용: 비번찾기 | 회원가입 링크 행 -->
      <div
        class="flex justify-between text-[length:var(--font-size-label)] lg:hidden"
      >
        <RouterLink
          :to="{ name: 'auth-forgot' }"
          class="font-semibold text-[color:var(--color-text-soft)] hover:underline"
        >
          비밀번호 찾기
        </RouterLink>
        <button
          type="button"
          class="font-semibold text-[color:var(--color-brand-deep)] hover:underline"
          @click="$router.push('/auth/signup')"
        >
          회원가입 →
        </button>
      </div>

      <!-- 모바일 전용: 또는 구분선 -->
      <div
        class="flex items-center gap-3 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)] lg:hidden"
      >
        <div class="h-px flex-1 bg-[var(--color-border)]" />
        <span>또는</span>
        <div class="h-px flex-1 bg-[var(--color-border)]" />
      </div>

      <!-- 모바일 전용: 카카오 버튼 (하단) -->
      <Button
        size="lg"
        variant="kakao"
        class="lg:hidden"
        @click="redirectToKakaoAuthorize()"
      >
        🐾 카카오로 계속
      </Button>

      <!-- 웹 전용: 가입 링크 -->
      <p
        class="hidden text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)] lg:block"
      >
        처음이신가요?
        <button
          type="button"
          class="font-semibold text-[color:var(--color-brand-deep)] hover:underline"
          @click="$router.push('/auth/signup')"
        >
          3분만에 가입하기
        </button>
      </p>
    </div>
  </AuthSplitLayout>
</template>
