<script setup lang="ts">
/**
 * 설정 · 비밀번호 변경 (#15) — 라우트: /me/settings/password
 *
 * 로그인 사용자가 현재 비밀번호 확인 후 새 비밀번호로 변경한다(POST /auth/password/change).
 * 검증은 가입(EmailSignupPage)과 동일하게 복제 — 새 비번 8자+ & 확인 일치(공용 모듈 추출 없음,
 * 단일 사용처라 인라인이 더 단순). 현재 비번 불일치는 422 code=INVALID_PASSWORD로 분기해
 * 현재 비번 필드 인라인 에러로 표시 — 401을 쓰지 않는다(전역 인터셉터가 401을 세션 만료로 보고
 * refresh→logout을 트리거하므로, 단순 오타가 토큰 회전·강제 로그아웃을 유발).
 *
 * 성공 시 형제(Account/Goal SettingsPage)와 동일하게 router.back()으로 설정 허브 복귀.
 */
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { authService } from '@/features/auth/api'
import { Button, Input } from '@/shared/design-system'
import { isApiError } from '@/shared/services/http'

const router = useRouter()

const currentPassword = ref('')
const newPassword = ref('')
const newPasswordConfirm = ref('')
const submitting = ref(false)
const currentPasswordError = ref<string>()
const formError = ref<string>()

const newPasswordError = computed(() => {
  if (!newPassword.value) return undefined
  if (newPassword.value.length < 8) return '비밀번호는 8자 이상이어야 합니다.'
  return undefined
})
const newPasswordConfirmError = computed(() => {
  if (!newPasswordConfirm.value) return undefined
  if (newPassword.value !== newPasswordConfirm.value) return '비밀번호가 일치하지 않습니다.'
  return undefined
})

const canSubmit = computed(
  () =>
    currentPassword.value.length > 0 &&
    newPassword.value.length >= 8 &&
    newPassword.value === newPasswordConfirm.value &&
    !submitting.value,
)

async function onSubmit() {
  if (!canSubmit.value) return
  currentPasswordError.value = undefined
  formError.value = undefined
  submitting.value = true
  try {
    await authService.postChangePassword({
      current_password: currentPassword.value,
      new_password: newPassword.value,
    })
    router.back()
  } catch (e: unknown) {
    if (isApiError(e) && e.code === 'INVALID_PASSWORD')
      currentPasswordError.value = '현재 비밀번호가 일치하지 않습니다.'
    else formError.value = '비밀번호 변경에 실패했습니다. 잠시 후 다시 시도해주세요.'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <main class="mx-auto flex min-h-dvh max-w-screen-sm flex-col px-6 pt-8 pb-10">
    <form class="flex flex-1 flex-col gap-5" novalidate @submit.prevent="onSubmit">
      <Input
        v-model="currentPassword"
        label="현재 비밀번호"
        type="password"
        autocomplete="current-password"
        size="lg"
        :error="currentPasswordError"
      />
      <Input
        v-model="newPassword"
        label="새 비밀번호 (8자 이상)"
        type="password"
        autocomplete="new-password"
        size="lg"
        :error="newPasswordError"
        helper="영문·숫자 조합 권장"
      />
      <Input
        v-model="newPasswordConfirm"
        label="새 비밀번호 확인"
        type="password"
        autocomplete="new-password"
        size="lg"
        :error="newPasswordConfirmError"
      />

      <p v-if="formError" class="text-[14px] text-red-500">{{ formError }}</p>

      <div class="mt-auto">
        <Button
          type="submit"
          size="lg"
          variant="primary"
          pill
          :disabled="!canSubmit"
          :loading="submitting"
          class="w-full"
        >
          비밀번호 변경
        </Button>
      </div>
    </form>
  </main>
</template>
