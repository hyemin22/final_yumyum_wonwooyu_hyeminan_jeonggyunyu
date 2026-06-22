<script setup lang="ts">
import type { NutritionBalanceItem } from '../api'

defineProps<{ items: NutritionBalanceItem[] }>()

// status → 진행바 색 토큰. 부족=주의(accent) · 충분=양호(brand) · 그 외=중립.
function barClass(status: string) {
  if (status === '충분') return 'bg-[var(--color-brand)]'
  if (status === '부족') return 'bg-[var(--color-accent)]'
  return 'bg-[var(--color-text-muted)]'
}
</script>

<template>
  <section
    class="rounded-[12px] border border-[var(--color-border)] bg-[var(--color-bg-surface)] p-4"
  >
    <h3 class="text-[12px] font-bold text-[color:var(--color-text)]">이번 주 영양 밸런스</h3>
    <ul class="mt-3 flex flex-col gap-3">
      <li v-for="item in items" :key="item.label">
        <div class="flex items-center justify-between text-[11px]">
          <span class="font-semibold text-[color:var(--color-text-soft)]">{{ item.label }}</span>
          <span class="font-bold text-[color:var(--color-text)]">
            {{ item.percent }}%
            <span class="ml-1 font-semibold text-[color:var(--color-text-muted)]">
              · {{ item.status }}
            </span>
          </span>
        </div>
        <div class="mt-1 h-1.5 w-full overflow-hidden rounded-full bg-[var(--color-bg-muted)]">
          <div
            class="h-full rounded-full"
            :class="barClass(item.status)"
            :style="{ width: `${Math.min(item.percent, 100)}%` }"
          />
        </div>
      </li>
    </ul>
  </section>
</template>
