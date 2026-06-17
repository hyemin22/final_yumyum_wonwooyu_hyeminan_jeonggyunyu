<script setup lang="ts">
/**
 * 설정 · 목표 다시 설정 (SettingsGoalV1 / WebSettingsGoal) — 라우트: /me/settings/goal
 *
 * 목표 칼로리·탄단지 비율을 다시 설정해 PUT /me/goal 로 저장한다. 저장 즉시 store 의 Me 가
 * 갱신되어 홈/통계에 반영된다. 폼/검증은 온보딩 GoalStepPage 와 동일하게 복제한다(공용 컴포넌트
 * 추출 없음 — 온보딩 플로우 무회귀 우선, ~50줄 중복 허용).
 *
 * prefill: 마운트 시 store 의 현재 신체정보로 AI 추천을 다시 계산(postGoalPreview)해 채운다.
 * 신체정보가 비어있거나 preview 실패 시 현재 저장된 목표값(없으면 기본값)으로 폴백한다 —
 * 이 단계 실패는 하드 에러로 막지 않고 사용자가 직접 입력할 수 있게 둔다.
 *
 * 온보딩과 달리 submitGoal/completeOnboarding/onboard_preview/router.push('/home') 를 쓰지
 * 않는다(설정 맥락에선 온보딩 완료·홈 이동이 부적절). 저장 성공 시 router.back().
 */
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { Button, Input } from '@/shared/design-system'
import { useMeStore } from '@/features/me/store'
import { meService } from '@/features/me/api'

const router = useRouter()
const meStore = useMeStore()
const {
  heightCm,
  weightKg,
  targetWeightKg,
  targetKcal: storeTargetKcal,
  macroCarbPct,
  macroProteinPct,
  macroFatPct,
} = storeToRefs(meStore)

const targetKcal = ref('')
const carbPct = ref('50')
const proteinPct = ref('25')
const fatPct = ref('25')

// 현재 저장된 목표값(있으면)으로 폼을 채운다 — preview 실패/신체정보 부재 시 폴백.
function prefillFromStoredGoal() {
  if (storeTargetKcal.value != null) targetKcal.value = String(storeTargetKcal.value)
  if (macroCarbPct.value != null) carbPct.value = String(macroCarbPct.value)
  if (macroProteinPct.value != null) proteinPct.value = String(macroProteinPct.value)
  if (macroFatPct.value != null) fatPct.value = String(macroFatPct.value)
}

onMounted(async () => {
  // 신체정보가 모두 있으면 최신 AI 추천을 다시 계산해 채운다.
  if (heightCm.value != null && weightKg.value != null && targetWeightKg.value != null) {
    try {
      const preview = await meService.postGoalPreview({
        height_cm: heightCm.value,
        weight_kg: weightKg.value,
        target_weight_kg: targetWeightKg.value,
      })
      targetKcal.value = String(preview.target_kcal)
      carbPct.value = String(preview.macro_carb_pct)
      proteinPct.value = String(preview.macro_protein_pct)
      fatPct.value = String(preview.macro_fat_pct)
      return
    } catch {
      // preview 실패는 조용히 폴백 — 하드 에러로 막지 않는다.
    }
  }
  prefillFromStoredGoal()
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
  () => Number(targetKcal.value) > 0 && !macroError.value && !submitting.value,
)

async function onSubmit() {
  if (!canSubmit.value) return
  formError.value = undefined
  submitting.value = true
  try {
    await meStore.updateGoal({
      target_kcal: Number(targetKcal.value),
      macro_carb_pct: Number(carbPct.value),
      macro_protein_pct: Number(proteinPct.value),
      macro_fat_pct: Number(fatPct.value),
    })
    router.back()
  } catch (e: unknown) {
    const detail = (e as { response?: { data?: { detail?: string } } })?.response?.data?.detail
    formError.value = detail ?? '저장에 실패했습니다. 다시 시도해주세요.'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <main class="mx-auto flex min-h-dvh max-w-screen-sm flex-col px-6 pt-8 pb-10">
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
          저장
        </Button>
      </div>
    </form>
  </main>
</template>
