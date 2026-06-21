<script setup lang="ts">
import { computed } from 'vue'
import { Card } from '@/shared/design-system'
import type { RecipeListItem } from '../api'

// 내 영상 목록(my.md#myVideos)에서만 넘기는 옵셔널 prop — 피드·저장 호출부는 미전달(기존 동작 유지).
// processing/failed = 분석 미완(메타 미확정·진입 불가), live/review·미전달 = 정상 카드.
type CardStatus = 'processing' | 'review' | 'live' | 'failed'

const props = defineProps<{ recipe: RecipeListItem; status?: CardStatus }>()
defineEmits<{ click: [] }>()

const DIFFICULTY_LABEL: Record<string, string> = {
  easy: '쉬움',
  medium: '보통',
  hard: '어려움',
}

const pending = computed(() => props.status === 'processing' || props.status === 'failed')
</script>

<template>
  <Card
    as="button"
    variant="surface"
    radius="md"
    :interactive="!pending"
    :disabled="pending"
    class="flex flex-col overflow-hidden p-0 text-left"
    @click="$emit('click')"
  >
    <div class="relative aspect-video w-full bg-[var(--color-bg-muted)]">
      <img
        v-if="recipe.thumbnail_url"
        :src="recipe.thumbnail_url"
        :alt="recipe.title"
        loading="lazy"
        class="size-full object-cover"
      />
      <span
        v-else
        aria-hidden="true"
        class="grid size-full place-items-center text-[length:var(--font-size-h1)]"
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
        v-if="recipe.duration_sec"
        class="absolute right-1.5 bottom-1.5 rounded-[var(--radius-xs)] bg-[var(--color-bg-overlay)] px-1.5 py-0.5 text-[length:var(--font-size-caption)] font-semibold text-white"
      >
        {{ Math.floor(recipe.duration_sec / 60) }}:{{ String(recipe.duration_sec % 60).padStart(2, '0') }}
      </span>
    </div>

    <div class="flex flex-col gap-1.5 p-3">
      <p class="line-clamp-2 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">
        {{ recipe.title }}
      </p>

      <!-- 분석 미완 카드는 영양·시간이 미확정 → 메타 대신 상태 안내. -->
      <p
        v-if="pending"
        class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
      >
        {{ status === 'processing' ? 'AI가 영상을 분석하고 있어요' : '분석에 실패했어요' }}
      </p>
      <template v-else>
        <div class="flex flex-wrap gap-x-2 gap-y-0.5 text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
          <span v-if="recipe.kcal">{{ recipe.kcal }}kcal</span>
          <span v-if="recipe.cook_minutes">{{ recipe.cook_minutes }}분</span>
          <span v-if="recipe.difficulty">{{ DIFFICULTY_LABEL[recipe.difficulty] }}</span>
          <span>♥ {{ recipe.save_count }}</span>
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
