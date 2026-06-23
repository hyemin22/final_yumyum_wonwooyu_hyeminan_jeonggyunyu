<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { authService } from '@/features/auth/api'
import { Button, Card, Input } from '@/shared/design-system'
import { isApiError } from '@/shared/services/http'
import SettingsPageShell from '@/features/me/components/SettingsPageShell.vue'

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
const strength = computed(() => {
  let score = 0
  if (newPassword.value.length >= 8) score += 1
  if (/[A-Za-z]/.test(newPassword.value)) score += 1
  if (/\d/.test(newPassword.value)) score += 1
  if (/[^A-Za-z0-9]/.test(newPassword.value)) score += 1
  return score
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
  } catch (error: unknown) {
    if (isApiError(error) && error.code === 'INVALID_PASSWORD') {
      currentPasswordError.value = '현재 비밀번호가 일치하지 않습니다.'
    } else {
      formError.value = '비밀번호 변경에 실패했습니다. 잠시 후 다시 시도해주세요.'
    }
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <SettingsPageShell
    title="비밀번호 변경"
    subtitle="안전을 위해 주기적으로 변경해주세요."
    crumb="마이 · 설정 · 비밀번호 변경"
    narrow
  >
    <form class="pb-24 md:pb-0" novalidate @submit.prevent="onSubmit">
      <Card variant="surface" radius="md" class="p-5 md:p-6">
        <div class="grid gap-4">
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
            label="새 비밀번호"
            type="password"
            autocomplete="new-password"
            size="lg"
            :error="newPasswordError"
            helper="8자 이상 · 영문 / 숫자 / 특수문자 조합"
          />
          <div class="grid grid-cols-4 gap-1">
            <span
              v-for="step in 4"
              :key="step"
              class="h-1 rounded-full"
              :class="step <= strength ? 'bg-[var(--color-brand)]' : 'bg-[var(--color-bg-muted)]'"
            />
          </div>
          <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
            강도: <strong class="text-[color:var(--color-brand-deep)]">보통</strong>
          </p>
          <Input
            v-model="newPasswordConfirm"
            label="새 비밀번호 확인"
            type="password"
            autocomplete="new-password"
            size="lg"
            :error="newPasswordConfirmError"
          />
        </div>
        <p v-if="formError" class="mt-4 text-[14px] text-red-500">{{ formError }}</p>
      </Card>

      <div class="fixed inset-x-0 bottom-0 z-10 grid grid-cols-[0.45fr_1fr] gap-2 border-t border-[var(--color-border-soft)] bg-white p-4 md:static md:mt-5 md:grid-cols-2 md:border-0 md:p-0">
        <Button type="button" size="lg" variant="secondary" @click="router.back()">취소</Button>
        <Button type="submit" size="lg" variant="primary" :disabled="!canSubmit" :loading="submitting">
          변경하기
        </Button>
      </div>
    </form>
  </SettingsPageShell>
</template>
