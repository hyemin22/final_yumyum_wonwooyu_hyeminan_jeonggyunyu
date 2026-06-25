<script setup lang="ts">
/**
 * 오늘 합계 카드.
 * NutritionDonut(칼로리 링) + 매크로 영양소 3종 진행 바.
 * C1: 오늘 합계 kcal을 최우선 브랜드 컬러 + 큰 수치로 강조.
 */
import { Card } from '@/shared/design-system'
import NutritionDonut from './NutritionDonut.vue'
import type { DailyTotal } from '@/features/home/types'

defineProps<{
  total: DailyTotal
}>()

function macroPct(v: number, g: number): number {
  if (g <= 0) return 0
  return Math.min(100, Math.round((v / g) * 100))
}
</script>

<template>
  <Card variant="surface" radius="lg" class="flex flex-col gap-4 p-5 md:p-6">
    <!-- 오늘 합계 — 최우선 강조: 브랜드 컬러 + 큰 수치 -->
    <div class="flex items-baseline justify-between gap-2">
      <span class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">오늘 합계</span>
      <span class="text-[length:var(--font-size-display)] font-extrabold text-[color:var(--color-brand)]">
        {{ total.kcal.toLocaleString() }}<span class="ml-1 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">kcal</span>
      </span>
    </div>
    <div class="flex items-center gap-5">
      <NutritionDonut
        :consumed="total.kcal"
        :goal="total.goalKcal"
        :size="100"
        class="shrink-0"
      />
      <ul class="flex flex-1 flex-col gap-3">
        <li v-for="m in total.macros" :key="m.key" class="flex flex-col gap-1">
          <div class="flex justify-between text-[length:var(--font-size-label)] font-semibold">
            <span class="text-[color:var(--color-text-soft)]">{{ m.label }}</span>
            <span class="text-[color:var(--color-text)]">{{ m.value }}/{{ m.goal }}</span>
          </div>
          <div class="h-1.5 overflow-hidden rounded-full bg-[var(--color-bg-muted)]">
            <div
              class="h-full rounded-full bg-[var(--color-brand)]"
              :style="{ width: macroPct(m.value, m.goal) + '%' }"
            />
          </div>
        </li>
      </ul>
    </div>
  </Card>
</template>
