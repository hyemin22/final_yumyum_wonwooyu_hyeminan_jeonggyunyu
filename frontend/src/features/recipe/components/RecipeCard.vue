<script setup lang="ts">
import { Card } from '@/shared/design-system'
import type { RecipeListItem } from '../api'

defineProps<{ recipe: RecipeListItem }>()
defineEmits<{ click: [] }>()

const DIFFICULTY_LABEL: Record<string, string> = {
  easy: '쉬움',
  medium: '보통',
  hard: '어려움',
}
</script>

<template>
  <Card
    as="button"
    variant="surface"
    radius="md"
    interactive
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
    </div>
  </Card>
</template>
