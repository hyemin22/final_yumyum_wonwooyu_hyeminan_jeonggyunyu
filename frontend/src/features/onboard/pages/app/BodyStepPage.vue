<script setup lang="ts">
/**
 * 앱 온보딩 STEP2 — 신체정보
 * 라우트: /onboard/body
 * PATCH /me/body → POST /me/goal/preview (preview를 GoalStepPage에 전달)
 */
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { Button, Input } from '@/shared/design-system'
import { useOnboarding } from '@/features/onboard/composables/useOnboarding'
import { useMeStore } from '@/features/me/store'
import type { GoalPreview } from '@/shared/types/api'

const router = useRouter()
const { submitBody } = useOnboarding()
const me = useMeStore()

// 서버에 저장된 값으로 prefill
const heightCm = ref(me.heightCm !== null ? String(me.heightCm) : '')
const weightKg = ref(me.weightKg !== null ? String(me.weightKg) : '')
const targetWeightKg = ref(me.targetWeightKg !== null ? String(me.targetWeightKg) : '')

const submitting = ref(false)
const formError = ref<string>()

const canSubmit = computed(
  () =>
    Number(heightCm.value) > 0 &&
    Number(weightKg.value) > 0 &&
    Number(targetWeightKg.value) > 0 &&
    !submitting.value,
)

// GoalStepPage에 preview를 넘기기 위해 sessionStorage 사용
async function onSubmit() {
  if (!canSubmit.value) return
  formError.value = undefined
  submitting.value = true
  try {
    const preview: GoalPreview = await submitBody({
      height_cm: Number(heightCm.value),
      weight_kg: Number(weightKg.value),
      target_weight_kg: Number(targetWeightKg.value),
    })
    sessionStorage.setItem('onboard_preview', JSON.stringify(preview))
    router.push({ name: 'onboard-goal' })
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
          <span class="text-[color:var(--color-accent)]">STEP 2 / 3</span>
          <span class="text-[color:var(--color-text-soft)]"> · 신체정보 입력</span>
        </p>
        <div class="flex gap-1">
          <div class="h-1 flex-1 rounded-full bg-[var(--color-accent)]" aria-hidden="true" />
          <div class="h-1 flex-1 rounded-full bg-[var(--color-accent)]" aria-hidden="true" />
          <div class="h-1 flex-1 rounded-full bg-[var(--color-border)]" aria-hidden="true" />
        </div>
      </div>
      <h1 class="mt-2 text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
        신체정보를 입력해주세요
      </h1>
      <p class="mt-3 text-[15px] leading-6 text-[color:var(--color-text-soft)]">
        목표 칼로리와 영양 비율을 계산할 수 있도록 기본 정보를 알려주세요.
      </p>
    </header>

    <form class="flex flex-1 flex-col gap-5" novalidate @submit.prevent="onSubmit">
      <Input v-model="heightCm" label="키 (cm)" type="number" size="lg" placeholder="예: 170" />
      <Input
        v-model="weightKg"
        label="현재 체중 (kg)"
        type="number"
        size="lg"
        placeholder="예: 70"
      />
      <Input
        v-model="targetWeightKg"
        label="목표 체중 (kg)"
        type="number"
        size="lg"
        placeholder="예: 65"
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
