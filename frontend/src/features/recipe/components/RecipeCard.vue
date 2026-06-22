<script setup lang="ts">
import { computed } from 'vue'
import { Card } from '@/shared/design-system'
import type { RecipeListItem } from '../api'

// 내 영상 목록(my.md#myVideos)에서만 넘기는 옵셔널 prop — 피드·저장 호출부는 미전달(기존 동작 유지).
// processing/failed = 분석 미완(메타 미확정·진입 불가), live/review·미전달 = 정상 카드.
type CardStatus = 'processing' | 'review' | 'live' | 'failed'

// layout: 'grid'(기본)=세로 카드(피드·저장·웹 내 영상), 'list'=가로 카드(모바일 내 영상, my.md#myVideos).
const props = withDefaults(
  defineProps<{ recipe: RecipeListItem; status?: CardStatus; layout?: 'grid' | 'list' }>(),
  { layout: 'grid' },
)
defineEmits<{ click: [] }>()

const DIFFICULTY_LABEL: Record<string, string> = {
  easy: '쉬움',
  medium: '보통',
  hard: '어려움',
}

// 내 영상 카드 메타 플랫폼 라벨(캡쳐: "YouTube · 480kcal · 15분").
const PLATFORM_LABEL: Record<string, string> = {
  youtube: 'YouTube',
  instagram: 'Instagram',
}

const pending = computed(() => props.status === 'processing' || props.status === 'failed')
// status prop 유무 = 내 영상 카드 여부. 내 영상은 플랫폼·저장수 메타(난이도·태그 없음), 그 외는 기존 레시피 메타.
const isVideo = computed(() => props.status !== undefined)
const platform = computed(() => PLATFORM_LABEL[props.recipe.source] ?? props.recipe.source)
const durationLabel = computed(() => {
  const s = props.recipe.duration_sec
  return s ? `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}` : null
})
</script>

<template>
  <Card
    as="button"
    variant="surface"
    radius="md"
    :interactive="!pending"
    :disabled="pending"
    class="overflow-hidden p-0 text-left"
    :class="layout === 'list' ? 'flex flex-row items-stretch' : 'flex flex-col'"
    @click="$emit('click')"
  >
    <div
      class="relative bg-[var(--color-bg-muted)]"
      :class="layout === 'list' ? 'w-32 shrink-0 min-h-[4.5rem]' : 'aspect-video w-full'"
    >
      <img
        v-if="recipe.thumbnail_url"
        :src="recipe.thumbnail_url"
        :alt="recipe.title"
        loading="lazy"
        class="absolute inset-0 size-full object-cover"
      />
      <span
        v-else
        aria-hidden="true"
        class="absolute inset-0 grid place-items-center text-[length:var(--font-size-h1)]"
      >
        🍳
      </span>

      <!-- import 상태 배지 — 분석중(accent·점멸 점)·실패(overlay). 정상(live/review)은 배지 없음. -->
      <span
        v-if="status === 'processing'"
        class="absolute top-1.5 left-1.5 flex items-center gap-1 rounded-[var(--radius-xs)] bg-[var(--color-accent)] px-1.5 py-0.5 text-[length:var(--font-size-caption)] font-bold text-white"
      >
        <span aria-hidden="true" class="size-1.5 rounded-full bg-white motion-safe:animate-pulse" />
        AI 분석중
      </span>
      <span
        v-else-if="status === 'failed'"
        class="absolute top-1.5 left-1.5 rounded-[var(--radius-xs)] bg-[var(--color-bg-overlay)] px-1.5 py-0.5 text-[length:var(--font-size-caption)] font-bold text-white"
      >
        분석 실패
      </span>

      <span
        v-if="durationLabel"
        class="absolute right-1.5 bottom-1.5 rounded-[var(--radius-xs)] bg-[var(--color-bg-overlay)] px-1.5 py-0.5 text-[length:var(--font-size-caption)] font-semibold text-white"
      >
        {{ durationLabel }}
      </span>
    </div>

    <div
      class="flex flex-col gap-1.5 p-3"
      :class="layout === 'list' ? 'min-w-0 flex-1 justify-center' : ''"
    >
      <p class="line-clamp-2 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">
        {{ recipe.title }}
      </p>

      <!-- 내 영상 카드: 플랫폼 · kcal · 분 + 🔖 저장수(난이도·태그 없음, 미분석 값은 —). -->
      <template v-if="isVideo">
        <p class="truncate text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
          {{ platform }} · {{ recipe.kcal ? `${recipe.kcal}kcal` : '—' }} ·
          {{ recipe.cook_minutes ? `${recipe.cook_minutes}분` : '—' }}
        </p>
        <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
          🔖 {{ recipe.save_count }}
        </p>
      </template>

      <!-- 레시피 카드(피드·저장): kcal · 분 · 난이도 + 🔖 저장수 + 태그. -->
      <template v-else>
        <div class="flex flex-wrap gap-x-2 gap-y-0.5 text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
          <span v-if="recipe.kcal">{{ recipe.kcal }}kcal</span>
          <span v-if="recipe.cook_minutes">{{ recipe.cook_minutes }}분</span>
          <span v-if="recipe.difficulty">{{ DIFFICULTY_LABEL[recipe.difficulty] }}</span>
          <span>🔖 {{ recipe.save_count }}</span>
        </div>
        <div v-if="recipe.tags.length" class="flex flex-wrap gap-1">
          <span
            v-for="tag in recipe.tags.slice(0, 3)"
            :key="tag"
            class="rounded-full bg-[var(--color-brand-tint)] px-2 py-0.5 text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-brand-deep)]"
          >
            {{ tag }}
          </span>
        </div>
      </template>
    </div>
  </Card>
</template>
