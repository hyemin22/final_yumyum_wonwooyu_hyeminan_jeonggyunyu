<script setup lang="ts">
/**
 * 이메일 가입 STEP1 — 프로토타입: AuthV3 / WebSignupStep1V1
 * 라우트: /auth/signup
 */
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { authService } from '@/features/auth/api'
import { useAuthStore } from '@/features/auth/store'
import { Button, Input } from '@/shared/design-system'

const router = useRouter()
const auth = useAuthStore()
const email = ref('')
const password = ref('')
const passwordConfirm = ref('')
const submitting = ref(false)
const emailError = ref<string>()
const formError = ref<string>()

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
    email.value.length > 0 &&
    password.value.length >= 8 &&
    password.value === passwordConfirm.value,
)

async function onSubmit() {
  if (!canSubmit.value || submitting.value) return
  emailError.value = undefined
  formError.value = undefined
  submitting.value = true
  try {
    const data = await authService.postEmailSignup({
      email: email.value,
      password: password.value,
      agree_terms: true,
    })
    auth.login(data)
    router.push(data.is_onboarded ? '/home' : '/onboard')
  } catch (e: unknown) {
    const status = (e as { response?: { status?: number } })?.response?.status
    if (status === 409) emailError.value = '이미 사용 중인 이메일입니다.'
    else formError.value = '가입에 실패했습니다. 잠시 후 다시 시도해주세요.'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <main class="mx-auto flex min-h-dvh max-w-screen-md flex-col px-6 pt-12 pb-10">
    <header class="mb-10 flex flex-col items-start gap-2">
      <button
        type="button"
        class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]"
        @click="router.back()"
      >
        ← 뒤로
      </button>
      <h1 class="mt-4 text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
        이메일로 가입하기
      </h1>
      <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
        가입 후 기본 정보(닉네임·목표)를 한 번만 더 입력해요.
      </p>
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
        :error="emailError"
      />
      <Input
        v-model="password"
        label="비밀번호 (8자 이상)"
        type="password"
        autocomplete="new-password"
        size="lg"
        :error="passwordError"
        helper="영문·숫자 조합 권장"
      />
      <Input
        v-model="passwordConfirm"
        label="비밀번호 확인"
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
        다음
      </Button>
    </form>
  </main>
</template>
