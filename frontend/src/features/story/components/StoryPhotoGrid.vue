<script setup lang="ts">
import { computed } from 'vue'
import type { PhotoSource } from '../types'

const props = withDefaults(
  defineProps<{
    items: PhotoSource[]
    selectedPhotoIds: number[]
    columns?: 2 | 3
    compact?: boolean
  }>(),
  {
    columns: 3,
    compact: false,
  },
)

const emit = defineEmits<{ toggle: [mealEntryId: number] }>()
const selectedIds = computed(() => new Set(props.selectedPhotoIds))

function selectedOrder(id: number): number {
  return props.selectedPhotoIds.indexOf(id) + 1
}
</script>

<template>
  <div class="grid gap-1.5" :class="columns === 2 ? 'grid-cols-2' : 'grid-cols-3'">
    <button
      v-for="source in items"
      :key="source.mealEntryId"
      type="button"
      class="group relative min-w-0 overflow-hidden rounded-[var(--radius-sm)] border bg-[var(--color-bg-tint)] text-left transition"
      :class="
        selectedIds.has(source.mealEntryId)
          ? 'border-2 border-[var(--color-accent)]'
          : 'border-[var(--color-border-soft)] hover:border-[var(--color-accent)]/60'
      "
      :aria-label="`${source.slotLabel || source.slot} 사진 ${selectedIds.has(source.mealEntryId) ? `${selectedOrder(source.mealEntryId)}번째 선택됨` : '선택'}`"
      @click="emit('toggle', source.mealEntryId)"
    >
      <img
        :src="source.photoUrl"
        alt=""
        class="w-full object-cover"
        :class="compact ? 'aspect-square' : 'aspect-[4/3]'"
      />
      <span v-if="selectedIds.has(source.mealEntryId)" class="absolute inset-0 bg-[var(--color-accent)]/20" />
      <span
        v-if="selectedIds.has(source.mealEntryId)"
        class="absolute right-1 top-1 flex h-5 w-5 items-center justify-center rounded-full bg-[var(--color-accent)] text-[length:var(--font-size-caption)] font-extrabold text-white"
      >
        {{ selectedOrder(source.mealEntryId) }}
      </span>
      <span
        class="absolute bottom-1 left-1 max-w-[calc(100%-8px)] truncate rounded-[var(--radius-xs)] bg-black/60 px-1.5 py-0.5 text-[length:var(--font-size-caption)] font-semibold text-white"
      >
        {{ source.slotLabel || ({ breakfast: '아침', lunch: '점심', dinner: '저녁', snack: '간식', late_night: '야식' } as Record<string, string>)[source.slot] || source.slot }}
      </span>
    </button>
  </div>
</template>
