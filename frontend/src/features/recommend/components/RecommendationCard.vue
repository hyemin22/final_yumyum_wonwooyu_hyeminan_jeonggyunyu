<script setup lang="ts">
import type { RecipeListItem } from '@/features/recipe/api'
import { Card, Icon } from '@/shared/design-system'

defineProps<{ recipe: RecipeListItem }>()
defineEmits<{ click: [] }>()

function formatDuration(seconds: number | null) {
  if (seconds === null) return null
  return `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}`
}
</script>

<template>
  <Card
    as="button"
    type="button"
    radius="sm"
    interactive
    data-testid="recommendation-card"
    class="min-w-0 overflow-hidden text-left"
    @click="$emit('click')"
  >
    <div class="relative h-24 w-full bg-[var(--color-bg-muted)] md:h-[110px]">
      <img
        v-if="recipe.thumbnail_url"
        :src="recipe.thumbnail_url"
        :alt="recipe.title"
        loading="lazy"
        class="size-full object-cover"
      />
      <div
        v-else
        aria-hidden="true"
        class="grid size-full place-items-center text-[length:var(--font-size-h1)] text-[color:var(--color-text-muted)]"
      >
        <Icon name="image" />
      </div>
      <span
        v-if="formatDuration(recipe.duration_sec)"
        class="absolute right-1.5 bottom-1.5 inline-flex items-center gap-0.5 rounded-[var(--radius-xs)] bg-[var(--color-bg-overlay)] px-1.5 py-0.5 text-[length:var(--font-size-caption)] font-semibold text-white"
      >
        <Icon name="play-fill" aria-hidden="true" />{{ formatDuration(recipe.duration_sec) }}
      </span>
    </div>
    <div class="px-2 py-2 md:p-2.5">
      <!-- compact 카드: caption(11px) 기반 — 밀집 그리드에서 의도된 작은 크기 -->
      <p class="line-clamp-2 min-h-[2.5em] text-[length:var(--font-size-caption)] font-semibold leading-f5-base text-[color:var(--color-text)]">
        {{ recipe.title }}
      </p>
      <p class="mt-0.5 truncate text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
        {{ recipe.source }}<template v-if="recipe.kcal !== null"> · {{ recipe.kcal }} kcal</template>
      </p>
    </div>
  </Card>
</template>
