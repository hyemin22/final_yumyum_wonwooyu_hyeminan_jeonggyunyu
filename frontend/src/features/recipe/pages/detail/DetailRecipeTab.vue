<script setup lang="ts">
import { Card } from '@/shared/design-system'
import type { RecipeDetail } from '../../api'

defineProps<{ detail: RecipeDetail }>()

const DIFFICULTY_LABEL: Record<string, string> = {
  easy: '쉬움',
  medium: '보통',
  hard: '어려움',
}

function amountText(amount: number | null, unit: string | null) {
  if (amount === null) return unit ?? ''
  return `${amount}${unit ?? ''}`
}
</script>

<template>
  <div class="flex flex-col gap-5">
    <div class="flex gap-3 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
      <span v-if="detail.cook_minutes">⏱ {{ detail.cook_minutes }}분</span>
      <span v-if="detail.difficulty">난이도 {{ DIFFICULTY_LABEL[detail.difficulty] }}</span>
    </div>

    <section class="flex flex-col gap-2">
      <h2 class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-soft)]">
        재료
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
        조리 단계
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
