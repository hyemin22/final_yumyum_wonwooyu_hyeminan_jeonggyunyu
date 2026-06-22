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
      class="group relative min-w-0 overflow-hidden rounded-[8px] border bg-[#eef2e6] text-left transition"
      :class="
        selectedIds.has(source.mealEntryId)
          ? 'border-2 border-[#f5821f]'
          : 'border-[#23301a]/10 hover:border-[#f5821f]/60'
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
      <span v-if="selectedIds.has(source.mealEntryId)" class="absolute inset-0 bg-[#f5821f]/20" />
      <span
        v-if="selectedIds.has(source.mealEntryId)"
        class="absolute right-1 top-1 flex h-5 w-5 items-center justify-center rounded-full bg-[#f5821f] text-[11px] font-extrabold text-white"
      >
        {{ selectedOrder(source.mealEntryId) }}
      </span>
      <span
        class="absolute bottom-1 left-1 max-w-[calc(100%-8px)] truncate rounded-[4px] bg-black/60 px-1.5 py-0.5 text-[9px] font-semibold text-white"
      >
        {{ source.slotLabel || source.slot }}
      </span>
    </button>
  </div>
</template>
