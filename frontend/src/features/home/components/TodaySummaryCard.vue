<script setup lang="ts">
import { computed } from 'vue'
import { Card } from '@/shared/design-system'
import NutritionDonut from './NutritionDonut.vue'
import type { DailyTotal } from '@/features/home/types'

const LABELS = {
  summary: '\uC624\uB298 \uD569\uACC4',
  ratePrefix: '\uB2EC\uC131\uB960',
  emptyTitle: '\uC544\uC9C1 \uAE30\uB85D\uB41C \uC2DD\uC0AC\uAC00 \uC5C6\uC5B4\uC694',
  emptyDescription: '\uC624\uB298 \uCCAB \uC2DD\uC0AC\uB97C \uAE30\uB85D\uD558\uBA74 \uC694\uC57D\uC774 \uCC44\uC6CC\uC9D1\uB2C8\uB2E4',
} as const

const props = defineProps<{
  total: DailyTotal
  hasMeals: boolean
}>()

function macroPct(v: number, g: number): number {
  if (g <= 0) return 0
  return Math.min(100, Math.round((v / g) * 100))
}

const macroTone = {
  carb: '#7fc82d',
  protein: '#ff8a1f',
  fat: '#5ca42f',
} as const

const totalRate = computed(() => {
  if (props.total.goalKcal <= 0) return 0
  return Math.min(100, Math.round((props.total.kcal / props.total.goalKcal) * 100))
})
</script>

<template>
  <Card
    variant="surface"
    radius="lg"
    class="overflow-hidden border-[#e6efcf] bg-[linear-gradient(145deg,_rgba(240,249,210,0.98),_rgba(232,244,195,0.92))] shadow-[0_24px_44px_rgba(132,168,59,0.14)]"
  >
    <div class="relative flex flex-col gap-5 p-5 md:p-6">
      <div class="flex items-center justify-between gap-3">
        <span class="rounded-full bg-white px-3 py-1 text-[11px] font-bold text-[#70b330] shadow-[0_8px_18px_rgba(121,193,47,0.16)]">
          {{ LABELS.summary }}
        </span>
        <span class="text-[11px] font-semibold text-[#8ca567]">
          {{ LABELS.ratePrefix }} {{ totalRate }}%
        </span>
      </div>

      <div class="flex justify-center">
        <NutritionDonut
          :consumed="total.kcal"
          :goal="total.goalKcal"
          :size="170"
          class="shrink-0"
        />
      </div>

      <ul class="flex flex-col gap-3">
        <li v-for="m in total.macros" :key="m.key" class="flex flex-col gap-1.5">
          <div class="flex items-center justify-between gap-3">
            <span class="text-[14px] font-bold text-[#1b2715]">{{ m.label }}</span>
            <span class="text-[14px] font-semibold text-[#96ab73]">
              {{ m.value }}/{{ m.goal }}
            </span>
          </div>
          <div class="h-2 overflow-hidden rounded-full bg-white/85">
            <div
              class="h-full rounded-full"
              :style="{
                width: macroPct(m.value, m.goal) + '%',
                backgroundColor: macroTone[m.key as keyof typeof macroTone] ?? '#7fc82d',
              }"
            />
          </div>
        </li>
      </ul>

      <div
        v-if="!hasMeals"
        class="absolute inset-0 flex items-center justify-center bg-white/42 px-6 backdrop-blur-[1.5px]"
      >
        <div class="w-full max-w-[272px] rounded-[24px] bg-white/78 px-5 py-4 text-center shadow-[0_16px_30px_rgba(118,146,73,0.14)]">
          <p class="text-[15px] font-extrabold tracking-[-0.02em] text-[#213116]">
            {{ LABELS.emptyTitle }}
          </p>
          <p class="mt-1.5 text-[12px] font-medium leading-5 text-[#778b5d]">
            {{ LABELS.emptyDescription }}
          </p>
        </div>
      </div>
    </div>
  </Card>
</template>
