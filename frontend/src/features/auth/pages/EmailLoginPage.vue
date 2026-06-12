<script setup lang="ts">
/**
 * 이메일 로그인 — 프로토타입: AuthV1 / WebV5
 * 라우트: /auth/login
 * 다음: /home (성공, 온보딩 미완료 시 /onboard) / /auth/forgot (mock 미구현) / /auth/signup
 */
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { authService } from '@/features/auth/api'
import { redirectToKakaoAuthorize } from '@/features/auth/kakao'
import { useAuthStore } from '@/features/auth/store'
import { Button, Input } from '@/shared/design-system'
import { isApiError } from '@/shared/services/http'

const router = useRouter()
const auth = useAuthStore()
const email = ref('')
const password = ref('')
const submitting = ref(false)
const formError = ref<string>()

const canSubmit = computed(() => email.value.length > 0 && password.value.length > 0)

async function onSubmit() {
  if (!canSubmit.value || submitting.value) return
  formError.value = undefined
  submitting.value = true
  try {
    const data = await authService.postEmailLogin({
      email: email.value,
      password: password.value,
    })
    auth.login(data)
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
  <main class="mx-auto flex min-h-dvh max-w-screen-md flex-col px-6 pt-12 pb-10">
    <header class="mb-10 flex flex-col items-start gap-2">
      <p
        class="text-[length:var(--font-size-label)] font-bold tracking-widest text-[color:var(--color-brand-deep)]"
      >
        냠냠
      </p>
      <h1
        class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]"
      >
        오늘의 한 끼, 기록해보세요
      </h1>
    </header>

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
      <Input
        v-model="password"
        label="비밀번호"
        type="password"
        autocomplete="current-password"
        placeholder="••••••••"
        size="lg"
        :error="formError"
      />

      <Button
        type="submit"
        size="lg"
        variant="primary"
        :disabled="!canSubmit"
        :loading="submitting"
      >
        로그인
      </Button>

      <div class="flex justify-between text-[length:var(--font-size-label)]">
        <button
          type="button"
          class="font-semibold text-[color:var(--color-text-soft)] hover:underline"
          @click="$router.push('/auth/forgot')"
        >
          비밀번호 찾기
        </button>
        <button
          type="button"
          class="font-semibold text-[color:var(--color-brand-deep)] hover:underline"
          @click="$router.push('/auth/signup')"
        >
          회원가입 →
        </button>
      </div>

      <div class="my-2 flex items-center gap-3 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
        <div class="h-px flex-1 bg-[var(--color-border)]" />
        <span>또는</span>
        <div class="h-px flex-1 bg-[var(--color-border)]" />
      </div>

      <Button size="lg" variant="secondary" @click="redirectToKakaoAuthorize()">
        K · 카카오로 계속
      </Button>
    </form>
  </main>
</template>
