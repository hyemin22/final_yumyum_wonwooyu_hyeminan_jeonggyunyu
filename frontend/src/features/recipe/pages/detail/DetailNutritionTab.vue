<script setup lang="ts">
import { Card } from '@/shared/design-system'
import type { RecipeNutrition } from '../../api'

/**
 * 영양 탭 — kcal·탄단지 표시.
 * 명세의 grams 입력 재계산·미량성분은 백엔드에 base_amount_g·미량성분 데이터가 없어
 * 표시만 제공한다(스펙-API 드리프트 — main.md#detailNutrition 주석 참조).
 */
const props = defineProps<{ nutrition: RecipeNutrition }>()

const MACROS = [
  { key: 'carb_g', label: '탄수화물' },
  { key: 'protein_g', label: '단백질' },
  { key: 'fat_g', label: '지방' },
] as const

function gram(key: (typeof MACROS)[number]['key']) {
  const v = props.nutrition[key]
  return v === null ? '—' : `${v}g`
}
</script>

<template>
  <div class="flex flex-col gap-3">
    <Card variant="brand-tint" radius="lg" class="flex items-baseline justify-between p-5">
      <span class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-soft)]">
        총 칼로리
      </span>
      <span class="text-[length:var(--font-size-display)] font-extrabold text-[color:var(--color-text)]">
        {{ nutrition.kcal === null ? '—' : `${nutrition.kcal} kcal` }}
      </span>
    </Card>

    <div class="grid grid-cols-3 gap-2">
      <Card v-for="m in MACROS" :key="m.key" variant="muted" radius="md" class="flex flex-col gap-1 p-4">
        <span class="text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-text-soft)]">
          {{ m.label }}
        </span>
        <span class="text-[length:var(--font-size-h2)] font-extrabold text-[color:var(--color-text)]">
          {{ gram(m.key) }}
        </span>
      </Card>
    </div>

    <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
      AI 분석 추정치예요. 재료·양에 따라 실제와 다를 수 있어요.
    </p>
  </div>
</template>
