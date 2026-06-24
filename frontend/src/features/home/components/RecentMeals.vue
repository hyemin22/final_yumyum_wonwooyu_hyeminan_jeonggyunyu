<script setup lang="ts">
/**
 * 최근 등록한 끼니 섹션.
 * 최신 7끼 사진 그리드. "전체 기록 →" 으로 /me/photos 이동.
 */
import { useRouter } from 'vue-router'
import { Card, Icon } from '@/shared/design-system'
import SectionHeader from './SectionHeader.vue'
import type { RecentMeal } from '@/features/home/types'

defineProps<{
  meals: RecentMeal[]
  loading: boolean
  error: boolean
}>()

const router = useRouter()
</script>

<template>
  <section class="flex flex-col gap-3">
    <SectionHeader label="최근 등록한 끼니" note=" 최근 7끼">
      <template #action>
        <button
          type="button"
          class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-brand-deep)] hover:underline"
          @click="router.push({ name: 'me-photos' })"
        >
          전체 기록 →
        </button>
      </template>
    </SectionHeader>

    <!-- 로딩 -->
    <div v-if="loading" class="grid grid-cols-3 gap-2 lg:grid-cols-7">
      <div
        v-for="n in 7"
        :key="n"
        class="aspect-[4/5] animate-pulse rounded-[var(--radius-md)] bg-[var(--color-bg-muted)]"
      />
    </div>

    <!-- 에러 -->
    <Card v-else-if="error" variant="muted" radius="md" class="px-4 py-5 text-center">
      <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
        끼니를 불러오지 못했어요. 잠시 후 다시 시도해 주세요.
      </p>
    </Card>

    <!-- 빈 상태 -->
    <Card
      v-else-if="meals.length === 0"
      variant="muted"
      radius="md"
      class="flex flex-col items-center gap-2 px-4 py-6 text-center"
    >
      <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)]">
        아직 등록한 끼니가 없어요
      </p>
      <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
        첫 끼니를 기록하면 여기에 모아 보여드려요.
      </p>
      <button
        type="button"
        class="mt-1 rounded-full bg-[var(--color-accent)] px-3 py-1 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-on-accent)]"
        @click="router.push('/capture')"
      >
        <Icon name="plus" /> 끼니 기록하기
      </button>
    </Card>

    <!-- 그리드 목록 -->
    <div v-else class="grid grid-cols-3 gap-2 md:grid-cols-4 lg:grid-cols-7">
      <Card
        v-for="meal in meals"
        :key="meal.id"
        as="article"
        variant="surface"
        radius="md"
        interactive
        class="flex flex-col overflow-hidden"
        @click="router.push('/meals/' + meal.id)"
      >
        <div class="relative aspect-square w-full bg-[var(--color-bg-muted)]">
          <img
            v-if="meal.photoUrl"
            :src="meal.photoUrl"
            :alt="`${meal.slotLabelKo} 사진`"
            loading="lazy"
            class="h-full w-full object-cover"
          />
          <span
            class="absolute left-1.5 top-1.5 rounded-full bg-black/55 px-1.5 py-0.5 text-[10px] font-semibold text-white"
          >
            {{ meal.slotLabelKo }}
          </span>
        </div>
        <div class="flex flex-col gap-0.5 px-2 py-1.5">
          <span
            class="text-[length:var(--font-size-caption)] font-extrabold text-[color:var(--color-brand-deep)]"
          >
            {{ meal.kcal != null ? `${meal.kcal} kcal` : '—' }}
          </span>
          <span class="text-[10px] text-[color:var(--color-text-muted)]">
            {{ meal.dateLabel }}{{ meal.timeLabel ? ` · ${meal.timeLabel}` : '' }}
          </span>
        </div>
      </Card>
    </div>
  </section>
</template>
