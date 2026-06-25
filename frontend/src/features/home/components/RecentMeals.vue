<script setup lang="ts">
import { useRouter } from 'vue-router'
import { Card } from '@/shared/design-system'
import SectionHeader from './SectionHeader.vue'
import type { RecentMeal } from '@/features/home/types'

const LABELS = {
  title: '\uCD5C\uADFC \uAE30\uB85D',
  note: ' \uC9C0\uB09C 7\uC77C',
  all: '\uC804\uCCB4 \uAE30\uB85D \u2192',
  error: '\uCD5C\uADFC \uAE30\uB85D\uC744 \uBD88\uB7EC\uC624\uC9C0 \uBABB\uD588\uC2B5\uB2C8\uB2E4.',
  empty: '\uC544\uC9C1 \uCD5C\uADFC \uAE30\uB85D\uC774 \uC5C6\uC2B5\uB2C8\uB2E4.',
  helper: '\uC2DD\uC0AC\uB97C \uAE30\uB85D\uD558\uBA74 \uC774 \uC601\uC5ED\uC5D0 \uCD5C\uADFC \uCE74\uB4DC\uAC00 \uC313\uC785\uB2C8\uB2E4.',
  create: '\uC2DD\uC0AC \uAE30\uB85D\uD558\uAE30',
} as const

defineProps<{
  meals: RecentMeal[]
  loading: boolean
  error: boolean
}>()

const router = useRouter()
</script>

<template>
  <section class="flex flex-col gap-3">
    <SectionHeader :label="LABELS.title" :note="LABELS.note">
      <template #action>
        <button
          type="button"
          class="text-[length:var(--font-size-label)] font-semibold text-[#6ea223] hover:underline"
          @click="router.push('/me/photos')"
        >
          {{ LABELS.all }}
        </button>
      </template>
    </SectionHeader>

    <div v-if="loading" class="grid grid-cols-2 gap-3 md:grid-cols-3 lg:grid-cols-6">
      <div
        v-for="n in 6"
        :key="n"
        class="aspect-[1.18/1] animate-pulse rounded-[24px] bg-[#eef2e6]"
      />
    </div>

    <Card v-else-if="error" variant="muted" radius="md" class="px-4 py-5 text-center">
      <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
        {{ LABELS.error }}
      </p>
    </Card>

    <Card
      v-else-if="meals.length === 0"
      variant="surface"
      radius="lg"
      class="border-[#e7ebdf] bg-[#fbfcf8] px-4 py-10 text-center shadow-[0_18px_28px_rgba(42,57,26,0.06)]"
    >
      <div class="mx-auto max-w-[272px] rounded-[24px] bg-white px-5 py-4 shadow-[0_16px_26px_rgba(42,57,26,0.08)]">
        <p class="text-[15px] font-extrabold tracking-[-0.02em] text-[#213116]">
          {{ LABELS.empty }}
        </p>
        <p class="mt-1.5 text-[12px] font-medium leading-5 text-[#9cab96]">
          {{ LABELS.helper }}
        </p>
      </div>
    </Card>

    <div v-else class="grid auto-rows-fr grid-cols-2 gap-3 md:grid-cols-4 xl:grid-cols-6">
      <Card
        v-for="meal in meals"
        :key="meal.id"
        as="article"
        variant="surface"
        radius="lg"
        interactive
        class="flex h-full flex-col overflow-hidden border-[#e7ebdf] shadow-[0_18px_28px_rgba(42,57,26,0.06)]"
        @click="router.push('/meals/' + meal.id)"
      >
        <div class="relative aspect-[1.18/1] w-full bg-[var(--color-bg-muted)]">
          <img
            v-if="meal.photoUrl"
            :src="meal.photoUrl"
            :alt="`${meal.slotLabelKo} photo`"
            loading="lazy"
            class="h-full w-full object-cover"
          />
          <span
            class="absolute left-2 top-2 rounded-full bg-[#41513a] px-2 py-1 text-[11px] font-bold text-white"
          >
            {{ meal.kcal != null ? meal.kcal : 0 }}
          </span>
        </div>
        <div class="flex min-h-[72px] flex-col gap-1 px-3 py-3">
          <span
            class="line-clamp-1 text-[15px] font-extrabold tracking-[-0.03em] text-[#192414]"
          >
            {{ meal.slotLabelKo }}
          </span>
          <span class="text-[12px] font-medium text-[#9cab96]">
            {{ meal.dateLabel }}
          </span>
        </div>
      </Card>
    </div>
  </section>
</template>
