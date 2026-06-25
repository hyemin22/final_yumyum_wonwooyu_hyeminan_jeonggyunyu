<script setup lang="ts">
/**
 * 앱 온보딩 STEP1 — 닉네임
 * 라우트: /onboard/profile
 */
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { Button, Input } from '@/shared/design-system'
import { useOnboarding } from '@/features/onboard/composables/useOnboarding'

const router = useRouter()
const { submitProfile } = useOnboarding()

const nickname = ref('')
const submitting = ref(false)
const formError = ref<string>()

const nicknameError = computed(() => {
  const t = nickname.value.trim()
  if (!t) return undefined
  if (t.length < 2 || t.length > 16) return '닉네임은 2~16자여야 합니다.'
  return undefined
})

const canSubmit = computed(() => {
  const t = nickname.value.trim()
  return t.length >= 2 && t.length <= 16 && !submitting.value
})

async function onSubmit() {
  if (!canSubmit.value) return
  formError.value = undefined
  submitting.value = true
  try {
    await submitProfile({ nickname: nickname.value.trim() })
    router.push({ name: 'onboard-body' })
  } catch (e: unknown) {
    const detail = (e as { response?: { data?: { detail?: string } } })?.response?.data?.detail
    formError.value = detail ?? '저장에 실패했습니다. 다시 시도해주세요.'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <main class="mx-auto flex min-h-dvh max-w-screen-sm flex-col px-6 pt-14 pb-10">
    <header class="mb-10">
      <div class="flex flex-col gap-1">
        <p class="text-[length:var(--font-size-label)] font-semibold">
          <span class="text-[color:var(--color-accent)]">STEP 1 / 3</span>
          <span class="text-[color:var(--color-text-soft)]"> · 프로필 입력</span>
        </p>
        <div class="flex gap-1">
          <div class="h-1 flex-1 rounded-full bg-[var(--color-accent)]" aria-hidden="true" />
          <div class="h-1 flex-1 rounded-full bg-[var(--color-border)]" aria-hidden="true" />
          <div class="h-1 flex-1 rounded-full bg-[var(--color-border)]" aria-hidden="true" />
        </div>
      </div>
      <h1 class="mt-2 text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
        닉네임을 입력해주세요
      </h1>
    </header>

    <form class="flex flex-1 flex-col gap-5" novalidate @submit.prevent="onSubmit">
      <Input
        v-model="nickname"
        label="닉네임"
        placeholder="2~16자"
        size="lg"
        :error="nicknameError"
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
          다음
        </Button>
      </div>
    </form>
  </main>
</template>
