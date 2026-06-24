<script setup lang="ts">
import { computed } from 'vue'
import { Card } from '@/shared/design-system'
import { useMeStore } from '@/features/me/store'
import type { RecipeNutrition } from '../../api'

/**
 * 영양 탭 — 1인분 영양성분 표 + 나의 영양 목표 대비 % 막대.
 * 목표 미설정 시 식약처 RDA(성인 2,000kcal) fallback.
 * % 는 클라 계산(BE 미보유). 최고 % 행을 accent 강조.
 */
const props = defineProps<{ nutrition: RecipeNutrition }>()

const me = useMeStore()

// 식약처 1일 영양성분 기준치 — 목표 미설정 시 fallback.
const RDA_KCAL = 2000
const RDA_CARB_G = 324
const RDA_PROTEIN_G = 55
const RDA_FAT_G = 54

// 목표 4종(kcal + 탄단지 %)이 모두 있어야 개인 목표 기준, 하나라도 비면 RDA 일괄 fallback.
// MealResultPage.goalMacroG 와 동일한 all-or-nothing 패턴 — 라벨 기준 == 계산 기준 보장.
const hasGoal = computed(
  () =>
    me.targetKcal !== null &&
    me.macroCarbPct !== null &&
    me.macroProteinPct !== null &&
    me.macroFatPct !== null,
)

const targets = computed(() => {
  const kcal = me.targetKcal
  const cp = me.macroCarbPct
  const pp = me.macroProteinPct
  const fp = me.macroFatPct
  if (kcal === null || cp === null || pp === null || fp === null) {
    return { kcal: RDA_KCAL, carb_g: RDA_CARB_G, protein_g: RDA_PROTEIN_G, fat_g: RDA_FAT_G }
  }
  return {
    kcal,
    carb_g: Math.round((kcal * cp) / 100 / 4),
    protein_g: Math.round((kcal * pp) / 100 / 4),
    fat_g: Math.round((kcal * fp) / 100 / 9),
  }
})

const ROW_DEFS = [
  { key: 'kcal', label: '칼로리', unit: 'kcal' },
  { key: 'carb_g', label: '탄수화물', unit: 'g' },
  { key: 'protein_g', label: '단백질', unit: 'g' },
  { key: 'fat_g', label: '지방', unit: 'g' },
] as const

const rows = computed(() =>
  ROW_DEFS.map((d) => {
    const value = props.nutrition[d.key]
    const pct = value === null ? null : Math.round((value / targets.value[d.key]) * 100)
    return { ...d, value, pct }
  }),
)
const maxPct = computed(() => Math.max(0, ...rows.value.map((r) => r.pct ?? 0)))
</script>

<template>
  <div class="flex flex-col gap-3">
    <Card variant="surface" radius="lg" class="flex flex-col gap-4 p-5">
      <div class="flex items-baseline justify-between">
        <h2 class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">
          1인분 영양성분
        </h2>
        <span class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
          <template v-if="hasGoal">나의 목표 대비 %</template>
          <template v-else>권장량 대비 %</template>
        </span>
      </div>

      <div class="flex flex-col gap-3">
        <div v-for="row in rows" :key="row.key" class="flex items-center gap-3">
          <span class="w-16 shrink-0 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
            {{ row.label }}
          </span>
          <span class="w-20 shrink-0"><span class="text-[length:var(--font-size-label)] font-extrabold text-[color:var(--color-text)]">{{ row.value ?? '—' }}</span><span v-if="row.value !== null" class="ml-1 text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">{{ row.unit }}</span></span>
          <div class="h-2 flex-1 overflow-hidden rounded-full bg-[var(--color-bg-muted)]">
            <div
              class="h-full rounded-full"
              :class="
                row.pct !== null && row.pct === maxPct && maxPct > 0
                  ? 'bg-[var(--color-accent)]'
                  : 'bg-[var(--color-brand)]'
              "
              :style="{ width: `${Math.min(100, row.pct ?? 0)}%` }"
            />
          </div>
          <span class="w-10 shrink-0 text-right text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
            {{ row.pct === null ? '—' : `${row.pct}%` }}
          </span>
        </div>
      </div>

      <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
        <template v-if="hasGoal">* 내 영양 목표 기준</template>
        <template v-else>* 성인 1일 권장량(2,000kcal) 기준 —
          <span class="text-[color:var(--color-accent)]">목표를 설정하면 내 기준으로 바뀌어요</span>
        </template>
      </p>
    </Card>

    <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
      AI 분석 추정치예요. 재료·양에 따라 실제와 다를 수 있어요.
    </p>
  </div>
</template>
