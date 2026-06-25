<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { Card, Icon } from '@/shared/design-system'
import type { HomeRecommendation, MealListItem } from '@/features/home/types'
import type { MealSlot } from '@/features/capture/types'

const LABELS = {
  title: '\uC2DD\uC0AC \uD0C0\uC784\uB77C\uC778',
  countSuffix: '\uB07C',
  loading: '\uC2DD\uC0AC \uAE30\uB85D\uC744 \uBD88\uB7EC\uC624\uB294 \uC911\uC785\uB2C8\uB2E4.',
  error: '\uC2DD\uC0AC \uC815\uBCF4\uB97C \uBD88\uB7EC\uC624\uC9C0 \uBABB\uD588\uC2B5\uB2C8\uB2E4.',
  empty: '\uC624\uB298\uC740 \uC544\uC9C1 \uAE30\uB85D\uB41C \uC2DD\uC0AC\uAC00 \uC5C6\uC5B4\uC694.',
  firstRecord: '\uCCAB \uC2DD\uC0AC \uAE30\uB85D\uD558\uAE30',
  now: '\uC9C0\uAE08',
  done: '\uC624\uB298 \uAE30\uB85D \uC644\uB8CC',
  ai: 'AI \uCD94\uCC9C',
  aiError: '\uC778\uC0AC\uC774\uD2B8\uB97C \uBD88\uB7EC\uC624\uC9C0 \uBABB\uD588\uC2B5\uB2C8\uB2E4.',
  refresh: '\uC0C8\uB85C\uACE0\uCE68',
  insightReloadTitle: 'AI \uBD84\uC11D \uB2E4\uC2DC \uBD88\uB7EC\uC624\uAE30',
  insightReloadBody: '\uCD5C\uC2E0 \uC2DD\uB2E8 \uAE30\uC900\uC73C\uB85C \uB2E4\uC2DC \uACC4\uC0B0\uD569\uB2C8\uB2E4',
  recordRefreshBody: '\uC2E4\uC81C \uC2DD\uC0AC \uAE30\uB85D\uC73C\uB85C\uB9CC \uCD94\uCC9C\uC744 \uAC31\uC2E0\uD569\uB2C8\uB2E4',
  dinnerTime: '15:30',
} as const

const SLOT_KO: Record<string, string> = {
  breakfast: '\uC544\uCE68',
  lunch: '\uC810\uC2EC',
  dinner: '\uC800\uB141',
}

const emit = defineEmits<{ reload: [] }>()

const props = defineProps<{
  meals: MealListItem[]
  nowLabel: string
  nextUnrecordedSlot: MealSlot | null
  isLoading: boolean
  error: boolean | Error | null
  dailyInsight: string | null
  dailyRecommendations: HomeRecommendation[]
  insightLoading: boolean
  insightError: boolean
  insightGeneratedAt: string | null
}>()

const router = useRouter()

const mealTone = {
  breakfast: {
    surface: 'from-[#f0cf9d] to-[#d4a561]',
    kcal: '#6ea223',
  },
  lunch: {
    surface: 'from-[#e89d99] to-[#d06c74]',
    kcal: '#6ea223',
  },
  dinner: {
    surface: 'from-[#f3c17d] to-[#eb9755]',
    kcal: '#ff7f22',
  },
  snack: {
    surface: 'from-[#cfd9a6] to-[#a8bb73]',
    kcal: '#6ea223',
  },
} as const

const nextSlotLabel = computed(() =>
  props.nextUnrecordedSlot ? SLOT_KO[props.nextUnrecordedSlot] : null,
)

const missingMealLabel = computed(() =>
  nextSlotLabel.value ? `${nextSlotLabel.value} \u00B7 \uBBF8\uAE30\uB85D` : LABELS.done,
)

const primaryActionLabel = computed(() =>
  nextSlotLabel.value
    ? `${nextSlotLabel.value} \uC2DD\uC0AC \uAE30\uB85D\uD558\uB7EC \uAC00\uAE30`
    : '\uC624\uB298 \uAE30\uB85D \uB2E4\uC2DC \uBCF4\uAE30',
)

function toneOf(slot: string) {
  return mealTone[slot as keyof typeof mealTone] ?? mealTone.snack
}

function mealTitle(meal: MealListItem) {
  return meal.foodNames.length
    ? [...new Set(meal.foodNames)].join(', ')
    : `${meal.slotLabelKo} \uAE30\uB85D`
}

function formatDuration(seconds: number | null) {
  if (!seconds || seconds <= 0) return null
  const min = Math.floor(seconds / 60)
  const sec = seconds % 60
  return `${min}:${String(sec).padStart(2, '0')}`
}

function formatMacroGrams(value: number | null | undefined) {
  const amount = value ?? 0
  return Number.isInteger(amount) ? String(amount) : amount.toFixed(1)
}

const insightGeneratedLabel = computed(() => {
  if (!props.insightGeneratedAt) return null
  const date = new Date(props.insightGeneratedAt)
  if (Number.isNaN(date.getTime())) return null

  const hh = String(date.getHours()).padStart(2, '0')
  const mm = String(date.getMinutes()).padStart(2, '0')
  return `${hh}:${mm} \uAE30\uC900`
})
</script>

<template>
  <section class="flex flex-col gap-4">
    <div class="flex items-end justify-between gap-3 px-1">
      <div class="flex items-center gap-2">
        <h2 class="text-[21px] font-bold tracking-[-0.03em] text-[#172412] md:text-[24px]">
          {{ LABELS.title }}
        </h2>
      </div>
    </div>

    <div class="px-0 py-1 md:px-0 md:py-1">
      <div
        v-if="isLoading"
        class="rounded-[24px] bg-[#f6f8ef] px-4 py-10 text-center text-sm font-medium text-[#98a684]"
      >
        {{ LABELS.loading }}
      </div>

      <div
        v-else-if="error"
        class="rounded-[24px] bg-[#fff5f2] px-4 py-10 text-center text-sm font-medium text-[#b16855]"
      >
        {{ LABELS.error }}
      </div>

      <div
        v-else-if="!meals.length"
        class="rounded-[24px] border border-[#e3ead7] bg-white px-4 py-10 shadow-[0_18px_30px_rgba(36,52,23,0.06)]"
      >
        <div class="mx-auto flex max-w-[272px] flex-col items-center rounded-[24px] bg-[#f3f8e7] px-5 py-4 text-center shadow-[0_16px_28px_rgba(110,162,35,0.14)]">
          <p class="text-[15px] font-extrabold tracking-[-0.02em] text-[#213116]">
            {{ LABELS.empty }}
          </p>
          <button
            type="button"
            class="mt-2 inline-flex cursor-pointer items-center rounded-full bg-[#e7f2d0] px-3 py-1.5 text-[12px] font-bold leading-5 text-[#6ea223] transition-colors hover:bg-[#ddefbf] hover:text-[#5d911b]"
            @click="router.push('/capture')"
          >
            {{ LABELS.firstRecord }}
          </button>
        </div>
      </div>

      <ol v-else class="relative flex flex-col gap-6 md:gap-7">
        <div
          class="absolute bottom-12 left-[calc(48px+12px+8px)] top-4 w-px -translate-x-1/2 bg-[#dfe8ce] md:left-[calc(64px+16px+9px)]"
          aria-hidden="true"
        />

        <li
          v-for="meal in meals"
          :key="meal.id"
          class="grid grid-cols-[48px_16px_minmax(0,1fr)] items-start gap-x-3 md:grid-cols-[64px_18px_minmax(0,1fr)] md:gap-x-4"
        >
          <div class="pt-1 text-right text-[14px] font-bold text-[#6ea223] md:text-[16px]">
            {{ meal.eatenAtHHMM }}
          </div>
          <div class="relative flex justify-center pt-1.5">
            <span class="relative z-10 size-4 rounded-full border-[4px] border-[#dbefc0] bg-[#78c22b] shadow-[0_0_0_3px_white]" />
          </div>
          <Card
            variant="surface"
            radius="lg"
            interactive
            class="overflow-hidden rounded-[28px] border-[#dde4d2] bg-white px-4 py-4 shadow-[0_18px_34px_rgba(36,52,23,0.08)] md:px-4 md:py-4"
            @click="router.push('/meals/' + meal.id)"
          >
            <div class="flex items-start gap-3 md:gap-4">
              <div
                class="size-[88px] shrink-0 rounded-[20px] bg-gradient-to-br md:size-[132px]"
                :class="toneOf(meal.slot).surface"
              >
                <img
                  v-if="meal.photoUrl"
                  :src="meal.photoUrl"
                  :alt="meal.slotLabelKo"
                  class="h-full w-full rounded-[20px] object-cover"
                />
              </div>
              <div class="min-w-0 flex-1">
                <div class="flex items-start justify-between gap-3">
                  <div class="min-w-0">
                    <span class="inline-flex rounded-full bg-[#edf7da] px-2 py-1 text-[11px] font-bold text-[#76b534]">
                      {{ meal.slotLabelKo }}
                    </span>
                    <p class="mt-2 line-clamp-2 text-[18px] font-extrabold tracking-[-0.03em] text-[#182614] md:text-[20px]">
                      {{ mealTitle(meal) }}
                    </p>
                    <p class="mt-1 text-[14px] font-medium text-[#9cac8b]">
                      {{ meal.eatenAtHHMM }}
                    </p>
                  </div>
                  <div class="shrink-0 pt-1 text-right">
                    <span
                      class="text-[24px] font-extrabold md:text-[38px]"
                      :style="{ color: toneOf(meal.slot).kcal }"
                    >
                      {{ meal.nutrition.kcal ?? 0 }}
                    </span>
                    <span class="ml-1 text-[12px] font-semibold text-[#a5b196]">kcal</span>
                  </div>
                </div>

                <div class="mt-4 flex flex-wrap gap-2">
                  <span class="inline-flex items-center gap-1 rounded-full border border-[#dfe5d2] bg-white px-2.5 py-1 text-[13px] font-semibold text-[#607047]">
                    <span class="size-2 rounded-full bg-[#7fc82d]" />
                    {{ '\uD0C4\uC218\uD654\uBB3C ' + formatMacroGrams(meal.nutrition.carbG) + ' g' }}
                  </span>
                  <span class="inline-flex items-center gap-1 rounded-full border border-[#dfe5d2] bg-white px-2.5 py-1 text-[13px] font-semibold text-[#8b5a2c]">
                    <span class="size-2 rounded-full bg-[#ff8a1f]" />
                    {{ '\uB2E8\uBC31\uC9C8 ' + formatMacroGrams(meal.nutrition.proteinG) + ' g' }}
                  </span>
                  <span class="inline-flex items-center gap-1 rounded-full border border-[#dfe5d2] bg-white px-2.5 py-1 text-[13px] font-semibold text-[#4c7334]">
                    <span class="size-2 rounded-full bg-[#5ca42f]" />
                    {{ '\uC9C0\uBC29 ' + formatMacroGrams(meal.nutrition.fatG) + ' g' }}
                  </span>
                </div>
              </div>
            </div>
          </Card>
        </li>

        <li class="grid grid-cols-[48px_16px_minmax(0,1fr)] items-center gap-x-3 md:grid-cols-[64px_18px_minmax(0,1fr)] md:gap-x-4">
          <div class="text-right text-[14px] font-bold text-[#6ea223] md:text-[16px]">
            {{ nowLabel }}
          </div>
          <div class="relative flex justify-center">
            <span class="absolute size-5 rounded-full bg-[#cfeaa7] opacity-70 motion-safe:animate-ping" />
            <span class="relative z-10 size-4 rounded-full border-[4px] border-white bg-[#79c12f] shadow-[0_0_0_3px_#d9eec3]" />
          </div>
          <div>
            <span class="inline-flex rounded-full bg-[#eef7da] px-3 py-1.5 text-[13px] font-bold text-[#6ea223]">
              {{ LABELS.now }}
            </span>
          </div>
        </li>

        <li class="grid grid-cols-[48px_16px_minmax(0,1fr)] items-start gap-x-3 md:grid-cols-[64px_18px_minmax(0,1fr)] md:gap-x-4">
          <div class="pt-1 text-right text-[14px] font-bold text-[#6ea223] md:text-[16px]">
            {{ LABELS.dinnerTime }}
          </div>
          <div class="relative flex justify-center pt-1">
            <span class="relative z-10 size-4 rounded-full border-[4px] border-white bg-[#ff8a1f] shadow-[0_0_0_3px_#ffe3c0]" />
          </div>
          <div class="rounded-[28px] border border-dashed border-[#ffa75e] bg-[#fffaf3] p-3 md:p-4">
            <div class="flex items-center justify-between gap-3">
              <span class="inline-flex rounded-full bg-[#ffe2c5] px-3 py-1 text-[12px] font-bold text-[#ef7d1d]">
                {{ missingMealLabel }}
              </span>
              <button
                v-if="nextUnrecordedSlot"
                type="button"
                class="text-[14px] font-bold text-[#ef7d1d]"
                @click="router.push('/capture')"
              >
                {{ '+ \uAE30\uB85D\uD558\uAE30' }}
              </button>
            </div>

            <div class="mt-4 rounded-[22px] bg-[#ffe9d1] p-4 md:p-5">
              <div class="flex items-center gap-2">
                <span class="inline-flex rounded-full bg-white px-3 py-1 text-[12px] font-bold text-[#ef7d1d]">
                  {{ LABELS.ai }}
                </span>
                <span
                  v-if="!insightLoading && !insightError && insightGeneratedLabel"
                  class="text-[12px] font-medium text-[#c88a49]"
                >
                  {{ insightGeneratedLabel }}
                </span>
              </div>

              <p
                v-if="!insightLoading && !insightError && dailyInsight"
                class="mt-4 text-[17px] font-bold leading-7 tracking-[-0.03em] text-[#2d241b]"
              >
                {{ dailyInsight }}
              </p>
              <p
                v-else-if="!insightLoading && insightError"
                class="mt-4 text-[15px] font-semibold text-[#a96a39]"
              >
                {{ LABELS.aiError }}
              </p>
              <div v-else class="mt-4 space-y-2">
                <div class="h-4 rounded-full bg-white/70" />
                <div class="h-4 w-3/4 rounded-full bg-white/70" />
              </div>

              <div class="mt-4 flex flex-col gap-3 md:flex-row">
                <button
                  type="button"
                  class="flex min-h-[72px] flex-1 items-center justify-between rounded-[18px] bg-white px-4 py-3 text-left shadow-[0_12px_22px_rgba(119,92,53,0.08)]"
                  @click="router.push('/capture')"
                >
                  <div>
                    <p class="text-[15px] font-extrabold text-[#241a12]">
                      {{ primaryActionLabel }}
                    </p>
                    <p class="mt-1 text-[12px] font-medium text-[#82a05e]">
                      {{ LABELS.recordRefreshBody }}
                    </p>
                  </div>
                  <div class="flex size-10 items-center justify-center rounded-full bg-[#ff8a1f] text-white">
                    <Icon name="plus" />
                  </div>
                </button>
                <button
                  v-if="insightError"
                  type="button"
                  class="flex min-h-[72px] flex-1 items-center justify-between rounded-[18px] bg-white px-4 py-3 text-left shadow-[0_12px_22px_rgba(119,92,53,0.08)]"
                  @click="emit('reload')"
                >
                  <div>
                    <p class="text-[15px] font-extrabold text-[#241a12]">{{ LABELS.insightReloadTitle }}</p>
                    <p class="mt-1 text-[12px] font-medium text-[#82a05e]">{{ LABELS.insightReloadBody }}</p>
                  </div>
                  <div class="text-[14px] font-bold text-[#ef7d1d]">{{ LABELS.refresh }}</div>
                </button>
              </div>

              <div
                v-if="dailyRecommendations.length"
                class="mt-4 grid grid-cols-1 gap-2 sm:grid-cols-2"
              >
                <button
                  v-for="recipe in dailyRecommendations"
                  :key="recipe.id"
                  type="button"
                  class="flex items-center gap-3 rounded-[18px] bg-white px-3 py-3 text-left shadow-[0_12px_22px_rgba(119,92,53,0.08)] transition-transform hover:-translate-y-0.5"
                  @click="router.push(`/recipes/${recipe.id}`)"
                >
                  <div class="flex size-11 shrink-0 items-center justify-center rounded-[14px] bg-[#fff1dd] text-[#ef7d1d]">
                    <Icon name="play-fill" class="text-[18px]" />
                  </div>
                  <div class="min-w-0">
                    <p class="line-clamp-1 text-[14px] font-extrabold text-[#241a12]">
                      {{ recipe.title }}
                    </p>
                    <p class="mt-1 text-[12px] font-medium text-[#9f7b53]">
                      {{ recipe.kcal ?? 0 }} kcal
                      <template v-if="formatDuration(recipe.duration_sec)">
                        · {{ formatDuration(recipe.duration_sec) }}
                      </template>
                    </p>
                  </div>
                </button>
              </div>
            </div>
          </div>
        </li>
      </ol>
    </div>
  </section>
</template>
