<script setup lang="ts">
/**
 * 앱 온보딩 STEP3 — 목표 칼로리·탄단지
 * 라우트: /onboard/goal
 * preview 값으로 prefill (sessionStorage 'onboard_preview')
 * PUT /me/goal → POST /me/onboarding/complete → /home
 */
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Button, Input } from '@/shared/design-system'
import { useOnboarding } from '@/features/onboard/composables/useOnboarding'
import type { GoalPreview } from '@/shared/types/api'

const router = useRouter()
const { submitGoal } = useOnboarding()

const targetKcal = ref('')
const carbPct = ref('50')
const proteinPct = ref('25')
const fatPct = ref('25')

onMounted(() => {
  const raw = sessionStorage.getItem('onboard_preview')
  if (raw) {
    try {
      const preview: GoalPreview = JSON.parse(raw)
      targetKcal.value = String(preview.target_kcal)
      carbPct.value = String(preview.macro_carb_pct)
      proteinPct.value = String(preview.macro_protein_pct)
      fatPct.value = String(preview.macro_fat_pct)
    } catch {
      // preview 파싱 실패는 조용히 무시 — 기본값 유지
    }
  }
})

const macroError = computed(() => {
  const carb = Number(carbPct.value)
  const protein = Number(proteinPct.value)
  const fat = Number(fatPct.value)
  if ([carb, protein, fat].some((p) => !(p > 0 && p <= 100)))
    return '각 비율은 1~100 사이여야 합니다.'
  if (carb + protein + fat !== 100) return '탄단지 비율의 합이 100이어야 합니다.'
  return undefined
})

const submitting = ref(false)
const formError = ref<string>()

const canSubmit = computed(
  () =>
    Number(targetKcal.value) > 0 &&
    !macroError.value &&
    !submitting.value,
)

async function onSubmit() {
  if (!canSubmit.value) return
  formError.value = undefined
  submitting.value = true
  try {
    await submitGoal({
      target_kcal: Number(targetKcal.value),
      macro_carb_pct: Number(carbPct.value),
      macro_protein_pct: Number(proteinPct.value),
      macro_fat_pct: Number(fatPct.value),
    })
    sessionStorage.removeItem('onboard_preview')
    router.push('/home')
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
          <span class="text-[color:var(--color-accent)]">STEP 3 / 3</span>
          <span class="text-[color:var(--color-text-soft)]"> · 목표 설정</span>
        </p>
        <div class="flex gap-1">
          <div class="h-1 flex-1 rounded-full bg-[var(--color-accent)]" aria-hidden="true" />
          <div class="h-1 flex-1 rounded-full bg-[var(--color-accent)]" aria-hidden="true" />
          <div class="h-1 flex-1 rounded-full bg-[var(--color-accent)]" aria-hidden="true" />
        </div>
      </div>
      <h1 class="mt-2 text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
        목표를 설정해주세요
      </h1>
      <p class="mt-1 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
        신체정보를 바탕으로 AI가 추천한 수치예요.
      </p>
    </header>

    <form class="flex flex-1 flex-col gap-5" novalidate @submit.prevent="onSubmit">
      <Input
        v-model="targetKcal"
        label="목표 칼로리 (kcal)"
        type="number"
        size="lg"
        placeholder="예: 2000"
      />

      <div class="flex flex-col gap-3">
        <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
          탄수화물 · 단백질 · 지방 비율 (합계 100%)
        </p>
        <div class="grid grid-cols-3 gap-3">
          <Input v-model="carbPct" label="탄수화물 (%)" type="number" size="lg" />
          <Input v-model="proteinPct" label="단백질 (%)" type="number" size="lg" />
          <Input v-model="fatPct" label="지방 (%)" type="number" size="lg" />
        </div>
        <p v-if="macroError" class="text-[14px] text-red-500">{{ macroError }}</p>
      </div>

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
          완료
        </Button>
      </div>
    </form>
  </main>
</template>
