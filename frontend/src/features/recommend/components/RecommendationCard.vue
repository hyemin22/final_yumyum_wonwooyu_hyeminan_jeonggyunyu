<script setup lang="ts">
import type { RecipeListItem } from '@/features/recipe/api'

defineProps<{ recipe: RecipeListItem }>()
defineEmits<{ click: [] }>()

function formatDuration(seconds: number | null) {
  if (seconds === null) return null
  return `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}`
}
</script>

<template>
  <button
    type="button"
    data-testid="recommendation-card"
    class="min-w-0 overflow-hidden rounded-[10px] border border-[var(--color-border-soft)] bg-[var(--color-bg-surface)] text-left transition-colors hover:border-[var(--color-border)] focus-visible:outline-none focus-visible:shadow-[var(--ring-brand)]"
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
        ◉
      </div>
      <span
        v-if="formatDuration(recipe.duration_sec)"
        class="absolute right-1.5 bottom-1.5 rounded-[3px] bg-[var(--color-bg-overlay)] px-1.5 py-0.5 text-[9px] font-semibold text-white"
      >
        ▶ {{ formatDuration(recipe.duration_sec) }}
      </span>
    </div>
    <div class="px-2 py-2 md:p-2.5">
      <p class="line-clamp-2 text-[11px] font-semibold leading-[1.3] text-[color:var(--color-text)] md:text-[12px]">
        {{ recipe.title }}
      </p>
      <p class="mt-0.5 truncate text-[9px] text-[color:var(--color-text-muted)] md:text-[10px]">
        {{ recipe.source }}<template v-if="recipe.kcal !== null"> · {{ recipe.kcal }} kcal</template>
      </p>
    </div>
  </button>
</template>
