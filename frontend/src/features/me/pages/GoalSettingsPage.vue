<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { Button, Card, Input } from '@/shared/design-system'
import { useMeStore } from '@/features/me/store'
import { meService } from '@/features/me/api'
import SettingsPageShell from '@/features/me/components/SettingsPageShell.vue'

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

const editHeight = ref('')
const editWeight = ref('')
const editTarget = ref('')

// G2: 신체정보 변경 시 debounce 500ms → 자동 preview 호출
let previewTimer: ReturnType<typeof setTimeout> | null = null
watch([editHeight, editWeight, editTarget], () => {
  if (previewTimer) clearTimeout(previewTimer)
  previewTimer = setTimeout(() => void fetchPreview(), 500)
})
onUnmounted(() => { if (previewTimer) clearTimeout(previewTimer) })

const targetKcal = ref('1720')
const carbPct = ref('50')
const proteinPct = ref('30')
const fatPct = ref('20')
const submitting = ref(false)
const formError = ref<string>()

function prefillFromStoredGoal() {
  if (storeTargetKcal.value != null) targetKcal.value = String(storeTargetKcal.value)
  if (macroCarbPct.value != null) carbPct.value = String(macroCarbPct.value)
  if (macroProteinPct.value != null) proteinPct.value = String(macroProteinPct.value)
  if (macroFatPct.value != null) fatPct.value = String(macroFatPct.value)
}

async function fetchPreview() {
  const h = Number(editHeight.value)
  const w = Number(editWeight.value)
  const t = Number(editTarget.value)
  if (!h || !w || !t) return
  try {
    const prev = await meService.postGoalPreview({ height_cm: h, weight_kg: w, target_weight_kg: t })
    targetKcal.value = String(prev.target_kcal)
    carbPct.value = String(prev.macro_carb_pct)
    proteinPct.value = String(prev.macro_protein_pct)
    fatPct.value = String(prev.macro_fat_pct)
  } catch {
    // 실패 시 현재 값 유지
  }
}

onMounted(async () => {
  if (heightCm.value != null) editHeight.value = String(heightCm.value)
  if (weightKg.value != null) editWeight.value = String(weightKg.value)
  if (targetWeightKg.value != null) editTarget.value = String(targetWeightKg.value)
  if (editHeight.value && editWeight.value && editTarget.value) {
    await fetchPreview()
  } else {
    prefillFromStoredGoal()
  }
})

const kcal = computed(() => Number(targetKcal.value) || 0)
const carbGram = computed(() => Math.round((kcal.value * (Number(carbPct.value) / 100)) / 4))
const proteinGram = computed(() => Math.round((kcal.value * (Number(proteinPct.value) / 100)) / 4))
const fatGram = computed(() => Math.round((kcal.value * (Number(fatPct.value) / 100)) / 9))
const macroError = computed(() => {
  const values = [Number(carbPct.value), Number(proteinPct.value), Number(fatPct.value)]
  if (values.some((value) => !(value > 0 && value <= 100))) return '각 비율은 1~100 사이여야 합니다.'
  if (values.reduce((sum, value) => sum + value, 0) !== 100) return '탄단지 비율 합이 100이어야 합니다.'
  return undefined
})
const canSubmit = computed(() => kcal.value > 0 && !macroError.value && !submitting.value)

async function onSubmit() {
  if (!canSubmit.value) return
  formError.value = undefined
  submitting.value = true
  try {
    const h = Number(editHeight.value)
    const w = Number(editWeight.value)
    const t = Number(editTarget.value)
    if (h && w && t) {
      try {
        await meStore.updateBody({
          height_cm: h,
          weight_kg: w,
          target_weight_kg: t,
        })
      } catch {
        // 신체정보 저장 실패는 목표 저장을 막지 않음
      }
    }
    await meStore.updateGoal({
      target_kcal: kcal.value,
      macro_carb_pct: Number(carbPct.value),
      macro_protein_pct: Number(proteinPct.value),
      macro_fat_pct: Number(fatPct.value),
    })
    router.back()
  } catch (error: unknown) {
    const detail = (error as { response?: { data?: { detail?: string } } })?.response?.data?.detail
    formError.value = detail ?? '저장에 실패했습니다. 다시 시도해주세요.'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <SettingsPageShell
    title="목표 다시 설정"
    subtitle="목표 칼로리와 탄단지를 자동으로 다시 계산해요. 필드를 탭해 직접 수정할 수 있어요."
    leaf="목표 다시 설정"
  >
    <form class="pb-24 md:pb-0" novalidate @submit.prevent="onSubmit" @keydown.enter.prevent>
      <div class="grid gap-5 md:grid-cols-[1.1fr_1fr]">
        <Card variant="surface" radius="md" class="p-5 md:p-6">
          <h2 class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">
            신체정보 · 목표
          </h2>
          <div class="mt-4 grid grid-cols-3 gap-3">
            <div class="rounded-[var(--radius-md)] border border-[var(--color-border)] bg-white p-3 text-center">
              <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">키</p>
              <Input type="number" v-model="editHeight" placeholder="172" min="100" max="250" size="md" class="mt-1" />
              <span class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">cm</span>
            </div>
            <div class="rounded-[var(--radius-md)] border border-[var(--color-border)] bg-white p-3 text-center">
              <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">현재</p>
              <Input type="number" v-model="editWeight" placeholder="68" min="20" max="300" size="md" class="mt-1" />
              <span class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">kg</span>
            </div>
            <div class="rounded-[var(--radius-md)] border border-[var(--color-border)] bg-white p-3 text-center">
              <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">목표</p>
              <Input type="number" v-model="editTarget" placeholder="62" min="20" max="300" size="md" class="mt-1" />
              <span class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">kg</span>
            </div>
          </div>

          <label class="mt-6 block text-[length:var(--font-size-label)] font-bold text-[color:var(--color-accent-hover)]">
            일일 목표 칼로리
          </label>
          <div class="mt-2 rounded-[var(--radius-md)] border border-[var(--color-accent)] bg-[var(--color-accent-tint)] p-4">
            <Input v-model="targetKcal" type="number" inputmode="numeric" size="lg" />
          </div>
        </Card>

        <Card variant="surface" radius="md" class="p-5 md:p-6">
          <div class="flex items-center justify-between">
            <h2 class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">
              탄단지 · 그램과 비율
            </h2>
            <button
              type="button"
              class="text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-accent-hover)]"
              @click="fetchPreview"
            >
              추천값으로 리셋
            </button>
          </div>
          <div class="mt-4 grid grid-cols-3 gap-3">
            <div class="rounded-[var(--radius-md)] border border-[var(--color-accent)] bg-[var(--color-accent-tint)] p-3 text-center">
              <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">탄수화물</p>
              <strong class="text-[length:var(--font-size-h1)]">{{ carbGram }}g</strong>
              <Input v-model="carbPct" type="number" inputmode="numeric" size="md" class="mt-2" />
            </div>
            <div class="rounded-[var(--radius-md)] border border-[var(--color-accent)] bg-[var(--color-accent-tint)] p-3 text-center">
              <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">단백질</p>
              <strong class="text-[length:var(--font-size-h1)]">{{ proteinGram }}g</strong>
              <Input v-model="proteinPct" type="number" inputmode="numeric" size="md" class="mt-2" />
            </div>
            <div class="rounded-[var(--radius-md)] border border-[var(--color-accent)] bg-[var(--color-accent-tint)] p-3 text-center">
              <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">지방</p>
              <strong class="text-[length:var(--font-size-h1)]">{{ fatGram }}g</strong>
              <Input v-model="fatPct" type="number" inputmode="numeric" size="md" class="mt-2" />
            </div>
          </div>
          <p class="mt-4 rounded-[var(--radius-md)] bg-[var(--color-brand-tint)] p-3 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
            탄단지 비율 합이 100이 되도록 입력하세요. 그램 수는 칼로리와 비율에 따라 자동 계산돼요.
          </p>
          <p v-if="macroError" class="mt-3 text-[14px] text-red-500">{{ macroError }}</p>
          <p v-if="formError" class="mt-3 text-[14px] text-red-500">{{ formError }}</p>
        </Card>
      </div>

      <div class="fixed inset-x-0 bottom-0 z-10 grid grid-cols-[0.45fr_1fr] gap-2 border-t border-[var(--color-border-soft)] bg-white p-4 md:static md:mt-5 md:grid-cols-2 md:border-0 md:p-0">
        <Button type="button" size="lg" variant="secondary" @click="router.back()">취소</Button>
        <Button type="submit" size="lg" variant="primary" :disabled="!canSubmit" :loading="submitting">
          목표 저장
        </Button>
      </div>
    </form>
  </SettingsPageShell>
</template>
