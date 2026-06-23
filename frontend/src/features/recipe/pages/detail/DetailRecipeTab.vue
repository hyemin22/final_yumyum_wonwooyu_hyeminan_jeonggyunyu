<script setup lang="ts">
import { Card } from '@/shared/design-system'
import type { RecipeDetail } from '../../api'

defineProps<{ detail: RecipeDetail }>()

function amountText(amount: number | null, unit: string | null) {
  if (amount === null) return unit ?? ''
  return `${amount}${unit ?? ''}`
}
</script>

<template>
  <div class="flex flex-col gap-5">
    <!-- AI 요약 배너 — 재료·만드는 법은 영상에서 AI 자동 추출(my.md#myVideoDetail). -->
    <div class="flex items-center gap-2 rounded-[var(--radius-md)] bg-[var(--color-accent-tint)] px-3 py-2">
      <span class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-accent)]">
        ✨ AI 요약
      </span>
      <span class="hidden text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)] md:inline">
        영상에서 자동추출
      </span>
    </div>

    <section class="flex flex-col gap-2">
      <h2 class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-soft)]">
        재료 (1인분)
      </h2>
      <Card variant="muted" radius="md" class="p-4">
        <ul class="flex flex-col gap-2">
          <li
            v-for="ing in detail.ingredients"
            :key="ing.id"
            class="flex items-baseline justify-between gap-2 text-[length:var(--font-size-label)]"
          >
            <span class="font-semibold text-[color:var(--color-text)]">{{ ing.name }}</span>
            <span class="text-[color:var(--color-text-soft)]">{{ amountText(ing.amount, ing.unit) }}</span>
          </li>
        </ul>
      </Card>
    </section>

    <section class="flex flex-col gap-2">
      <h2 class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-soft)]">
        만드는 법
      </h2>
      <ol class="flex flex-col gap-3">
        <li v-for="step in detail.steps" :key="step.id" class="flex gap-3">
          <span
            aria-hidden="true"
            class="grid size-6 shrink-0 place-items-center rounded-full bg-[var(--color-brand-tint)] text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-brand-deep)]"
          >
            {{ step.order_idx }}
          </span>
          <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text)]">
            {{ step.text }}
          </p>
        </li>
      </ol>
    </section>
  </div>
</template>
