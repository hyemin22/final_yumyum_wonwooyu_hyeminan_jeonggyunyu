<script setup lang="ts">
/**
 * 웹 온보딩 — 단일 페이지.
 * 1. 닉네임
 * 2. 신체정보 (키/체중/목표체중)
 * 3. 목표 칼로리·탄단지 (preview로 prefill, hasUserEdited로 덮어쓰기 방지)
 * 제출: PATCH /me → PATCH /me/body → PUT /me/goal → POST /me/onboarding/complete
 */
import { ref, computed, watch, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { Button, Input } from '@/shared/design-system'
import { useOnboarding } from '@/features/onboard/composables/useOnboarding'

const router = useRouter()
const { submitAll } = useOnboarding()

// ── 1. 닉네임
const nickname = ref('')
const nicknameError = computed(() => {
  const t = nickname.value.trim()
  if (!t) return undefined
  if (t.length < 2 || t.length > 16) return '닉네임은 2~16자여야 합니다.'
  return undefined
})

// ── 2. 신체정보 (Input.vue modelValue는 string — submit 시 Number() 변환)
const heightCm = ref('')
const weightKg = ref('')
const targetWeightKg = ref('')

// ── 3. 목표 (preview prefill)
const targetKcal = ref('')
const carbPct = ref('50')
const proteinPct = ref('25')
const fatPct = ref('25')
const hasUserEdited = ref(false)
const previewLoading = ref(false)
const previewError = ref<string>()
const macroError = computed(() => {
  const carb = Number(carbPct.value)
  const protein = Number(proteinPct.value)
  const fat = Number(fatPct.value)
  if ([carb, protein, fat].some((p) => !(p > 0 && p <= 100)))
    return '각 비율은 1~100 사이여야 합니다.'
  if (carb + protein + fat !== 100) return '탄단지 비율의 합이 100이어야 합니다.'
  return undefined
})

// 신체 필드가 모두 valid 될 때 preview 자동 요청 (300ms 디바운스)
const bodyValid = computed(
  () =>
    Number(heightCm.value) > 0 &&
    Number(weightKg.value) > 0 &&
    Number(targetWeightKg.value) > 0,
)

let previewTimer: ReturnType<typeof setTimeout> | null = null

function cancelPreviewTimer() {
  if (!previewTimer) return
  clearTimeout(previewTimer)
  previewTimer = null
}

watch(
  () => [heightCm.value, weightKg.value, targetWeightKg.value],
  () => {
    if (!bodyValid.value || submitting.value) return
    hasUserEdited.value = false
    cancelPreviewTimer()
    previewError.value = undefined
    previewTimer = setTimeout(async () => {
      previewTimer = null
      const height = Number(heightCm.value)
      const weight = Number(weightKg.value)
      const targetWeight = Number(targetWeightKg.value)
      if (!(height > 0 && weight > 0 && targetWeight > 0) || submitting.value) return

      previewLoading.value = true
      try {
        const { meService } = await import('@/features/me/api')
        const preview = await meService.postGoalPreview({
          height_cm: height,
          weight_kg: weight,
          target_weight_kg: targetWeight,
        })
        if (!hasUserEdited.value && !submitting.value) {
          targetKcal.value = String(preview.target_kcal)
          carbPct.value = String(preview.macro_carb_pct)
          proteinPct.value = String(preview.macro_protein_pct)
          fatPct.value = String(preview.macro_fat_pct)
        }
      } catch {
        if (!submitting.value) {
          previewError.value = 'AI 추천값을 불러오지 못했어요. 직접 입력해주세요.'
        }
      } finally {
        previewLoading.value = false
      }
    }, 300)
  },
)

function onGoalInput() {
  hasUserEdited.value = true
  cancelPreviewTimer()
}

onUnmounted(cancelPreviewTimer)

// ── 제출
const submitting = ref(false)
const formError = ref<string>()

const canSubmit = computed(() => {
  const n = nickname.value.trim()
  return (
    n.length >= 2 &&
    n.length <= 16 &&
    bodyValid.value &&
    Number(targetKcal.value) > 0 &&
    !macroError.value &&
    !submitting.value
  )
})

async function onSubmit() {
  if (!canSubmit.value) return
  cancelPreviewTimer()
  formError.value = undefined
  submitting.value = true
  previewLoading.value = false
  previewError.value = undefined
  try {
    await submitAll({
      nickname: nickname.value.trim(),
      height_cm: Number(heightCm.value),
      weight_kg: Number(weightKg.value),
      target_weight_kg: Number(targetWeightKg.value),
      target_kcal: Number(targetKcal.value),
      macro_carb_pct: Number(carbPct.value),
      macro_protein_pct: Number(proteinPct.value),
      macro_fat_pct: Number(fatPct.value),
    })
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
  <main class="mx-auto flex max-w-screen-md flex-col px-6 pt-12 pb-16">
        <header class="mb-10">
          <div class="mb-6 hidden flex-col gap-2 lg:flex">
            <div class="flex flex-col gap-1">
              <p class="text-[length:var(--font-size-label)] font-semibold">
                <span class="text-[color:var(--color-accent)]">STEP 2 / 2</span>
                <span class="text-[color:var(--color-text-soft)]"> · 개인정보 입력</span>
              </p>
              <div class="flex gap-1">
                <div class="h-1 flex-1 rounded-full bg-[var(--color-accent)]" aria-hidden="true" />
                <div class="h-1 flex-1 rounded-full bg-[var(--color-accent)]" aria-hidden="true" />
              </div>
            </div>
          </div>
          <h1 class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
            기본 정보 입력
          </h1>
          <p class="mt-2 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
            닉네임, 신체정보, 목표를 한 번에 설정해요.
      </p>
    </header>

    <form class="flex flex-col gap-8" novalidate @submit.prevent="onSubmit">
      <!-- 닉네임 -->
      <section class="flex flex-col gap-4">
        <h2 class="font-semibold text-[color:var(--color-text)]">닉네임</h2>
        <Input
          v-model="nickname"
          label="닉네임"
          placeholder="2~16자"
          size="lg"
          :error="nicknameError"
        />
      </section>

      <!-- 신체정보 -->
      <section class="flex flex-col gap-4">
        <h2 class="font-semibold text-[color:var(--color-text)]">신체정보</h2>
        <div class="grid grid-cols-3 gap-3">
          <Input v-model="heightCm" label="키 (cm)" type="number" size="lg" />
          <Input v-model="weightKg" label="체중 (kg)" type="number" size="lg" />
          <Input v-model="targetWeightKg" label="목표 체중 (kg)" type="number" size="lg" />
        </div>
      </section>

      <!-- 목표 칼로리·탄단지 -->
      <section class="flex flex-col gap-4">
        <h2 class="font-semibold text-[color:var(--color-text)]">
          목표 칼로리 · 탄단지
          <span v-if="previewLoading" class="ml-2 text-[color:var(--color-text-soft)] text-[14px]">계산 중…</span>
        </h2>
        <Input
          v-model="targetKcal"
          label="목표 칼로리 (kcal)"
          type="number"
          size="lg"
          @input="onGoalInput"
        />
        <div class="grid grid-cols-3 gap-3">
          <Input
            v-model="carbPct"
            label="탄수화물 (%)"
            type="number"
            size="lg"
            @input="onGoalInput"
          />
          <Input
            v-model="proteinPct"
            label="단백질 (%)"
            type="number"
            size="lg"
            @input="onGoalInput"
          />
          <Input
            v-model="fatPct"
            label="지방 (%)"
            type="number"
            size="lg"
            @input="onGoalInput"
          />
        </div>
        <p v-if="previewError" class="text-[14px] text-[color:var(--color-text-soft)]">{{ previewError }}</p>
        <p v-if="macroError" class="text-[14px] text-red-500">{{ macroError }}</p>
      </section>

      <!-- 에러 -->
      <p v-if="formError" class="text-[14px] text-red-500">{{ formError }}</p>

      <Button
        type="submit"
        size="lg"
        variant="primary"
        :disabled="!canSubmit"
        :loading="submitting"
      >
        완료
      </Button>
    </form>
  </main>
</template>
