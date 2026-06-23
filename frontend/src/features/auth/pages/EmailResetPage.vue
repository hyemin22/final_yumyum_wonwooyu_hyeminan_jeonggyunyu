<script setup lang="ts">
/**
 * 비밀번호 재설정 — 프로토타입: AuthForgotV2 / WebAuthResetV1
 * 라우트: /auth/reset?token=<reset_token> (토큰은 메일 링크로만 전달)
 * 다음: /auth/login (성공) / 잔류(토큰 무효·정책 미충족)
 */
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { authService } from '@/features/auth/api'
import { Button, Input } from '@/shared/design-system'
import { isApiError } from '@/shared/services/http'

const route = useRoute()
const router = useRouter()

// 토큰은 메일 링크의 query(?token=)로만 진입 — 없으면 유효하지 않은 접근
const resetToken = computed(() =>
  typeof route.query.token === 'string' ? route.query.token : '',
)
const hasToken = computed(() => resetToken.value.length > 0)

const password = ref('')
const passwordConfirm = ref('')
const submitting = ref(false)
const formError = ref<string>()

// 새 비번 정책 검증(EmailSignupPage 재사용): ≥8자, 두 입력 일치
const passwordError = computed(() => {
  if (!password.value) return undefined
  if (password.value.length < 8) return '비밀번호는 8자 이상이어야 합니다.'
  return undefined
})
const passwordConfirmError = computed(() => {
  if (!passwordConfirm.value) return undefined
  if (password.value !== passwordConfirm.value) return '비밀번호가 일치하지 않습니다.'
  return undefined
})

const canSubmit = computed(
  () =>
    hasToken.value &&
    password.value.length >= 8 &&
    password.value === passwordConfirm.value,
)

async function onSubmit() {
  if (!canSubmit.value || submitting.value) return
  formError.value = undefined
  submitting.value = true
  try {
    await authService.postPasswordReset({
      reset_token: resetToken.value,
      new_password: password.value,
    })
    router.push({ name: 'auth-login' })
  } catch (e: unknown) {
    // 만료·불일치·사용됨을 백엔드가 단일 INVALID_RESET_TOKEN(400)으로 수렴 — 한 메시지로 처리
    if (isApiError(e) && e.code === 'INVALID_RESET_TOKEN')
      formError.value = '유효하지 않거나 만료된 링크입니다. 다시 요청해 주세요.'
    else formError.value = '재설정에 실패했습니다. 잠시 후 다시 시도해 주세요.'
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
        새 비밀번호 설정
      </h1>
    </header>

    <div v-if="!hasToken" class="flex flex-col gap-6">
      <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
        유효하지 않은 접근입니다. 메일로 받은 재설정 링크를 통해 다시 들어와 주세요.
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
        새 비밀번호를 입력해 주세요.
      </p>

      <Input
        v-model="password"
        label="새 비밀번호 (8자 이상)"
        type="password"
        autocomplete="new-password"
        size="lg"
        :error="passwordError"
        helper="영문·숫자 조합 권장"
      />
      <Input
        v-model="passwordConfirm"
        label="새 비밀번호 확인"
        type="password"
        autocomplete="new-password"
        size="lg"
        :error="passwordConfirmError"
      />

      <p v-if="formError" class="text-[14px] text-red-500">{{ formError }}</p>

      <Button
        type="submit"
        size="lg"
        variant="primary"
        :disabled="!canSubmit"
        :loading="submitting"
      >
        비밀번호 변경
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
