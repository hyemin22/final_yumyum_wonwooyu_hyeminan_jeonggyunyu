<script setup lang="ts">
/**
 * 비밀번호 찾기 (이메일) — 프로토타입: AuthForgotV1 / WebAuthForgotV1
 * 라우트: /auth/forgot
 * 다음: 인라인 "메일 확인" 안내(자동 라우팅 없음 — 토큰은 메일로만) / /auth/login
 */
import { computed, ref } from 'vue'
import { authService } from '@/features/auth/api'
import { Button, Input } from '@/shared/design-system'

const email = ref('')
const submitting = ref(false)
const sent = ref(false)
const formError = ref<string>()

const canSubmit = computed(() => email.value.trim().length > 0)

async function onSubmit() {
  if (!canSubmit.value || submitting.value) return
  formError.value = undefined
  submitting.value = true
  try {
    // 이메일 미존재도 204(열거 방지 계약) — 성공/실패 분기 없이 항상 같은 안내로 수렴
    await authService.postPasswordForgot({ email: email.value })
    sent.value = true
  } catch {
    // ApiError(4xx/5xx)·네트워크 오류 모두 동일한 일반 에러로 처리(페이지 잔류)
    formError.value = '요청에 실패했습니다. 잠시 후 다시 시도해 주세요.'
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
        SnapEat
      </p>
      <h1
        class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]"
      >
        비밀번호를 잊으셨나요?
      </h1>
    </header>

    <div v-if="sent" class="flex flex-col gap-6">
      <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
        입력하신 이메일로 재설정 링크를 보냈습니다. 메일함을 확인해 주세요.
      </p>
      <RouterLink
        :to="{ name: 'auth-login' }"
        class="font-semibold text-[color:var(--color-brand-deep)] hover:underline text-[length:var(--font-size-label)]"
      >
        ← 로그인으로 돌아가기
      </RouterLink>
    </div>

    <form v-else class="flex flex-col gap-5" novalidate @submit.prevent="onSubmit">
      <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
        가입한 이메일을 입력하시면 비밀번호 재설정 링크를 보내드립니다.
      </p>

      <Input
        v-model="email"
        label="이메일"
        type="email"
        autocomplete="email"
        inputmode="email"
        placeholder="your@email.com"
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
        재설정 링크 보내기
      </Button>

      <RouterLink
        :to="{ name: 'auth-login' }"
        class="font-semibold text-[color:var(--color-text-soft)] hover:underline text-[length:var(--font-size-label)]"
      >
        ← 로그인으로 돌아가기
      </RouterLink>
    </form>
  </main>
</template>
