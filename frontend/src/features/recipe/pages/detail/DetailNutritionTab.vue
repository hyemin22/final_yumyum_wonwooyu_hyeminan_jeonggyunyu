<script setup lang="ts">
import { computed } from 'vue'
import { Card } from '@/shared/design-system'
import type { RecipeNutrition } from '../../api'

/**
 * 영양 탭 — 1인분 영양성분 표 + 1일 권장량 대비 % 막대.
 * % 는 식약처 1일 영양성분 기준치(아래 RDA)로 클라 계산(BE 미보유). 최고 % 행을 accent 강조.
 */
const props = defineProps<{ nutrition: RecipeNutrition }>()

// 식약처 1일 영양성분 기준치 — 성인 1일 권장량(2,000kcal) 기준.
const RDA = { kcal: 2000, carb_g: 324, protein_g: 55, fat_g: 54 }

const ROW_DEFS = [
  { key: 'kcal', label: '칼로리', unit: 'kcal' },
  { key: 'carb_g', label: '탄수화물', unit: 'g' },
  { key: 'protein_g', label: '단백질', unit: 'g' },
  { key: 'fat_g', label: '지방', unit: 'g' },
] as const

const rows = computed(() =>
  ROW_DEFS.map((d) => {
    const value = props.nutrition[d.key]
    const pct = value === null ? null : Math.round((value / RDA[d.key]) * 100)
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
          1일 권장량 대비 %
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
        * 성인 1일 권장량(2,000kcal) 기준
      </p>
    </Card>

    <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
      AI 분석 추정치예요. 재료·양에 따라 실제와 다를 수 있어요.
    </p>
  </div>
</template>
