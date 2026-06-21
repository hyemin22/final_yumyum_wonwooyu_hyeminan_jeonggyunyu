<script setup lang="ts">
import { computed } from 'vue'
import { Card } from '@/shared/design-system'
import type { PhotoSource } from '../types'

const props = defineProps<{
  items: PhotoSource[]
  selectedPhotoIds: number[]
  maxSelection?: number
}>()

const emit = defineEmits<{
  toggle: [mealEntryId: number]
}>()

const selectedIdSet = computed(() => new Set(props.selectedPhotoIds))

function selectionIndex(mealEntryId: number): number {
  return props.selectedPhotoIds.indexOf(mealEntryId)
}
</script>

<template>
  <div class="grid gap-3 sm:grid-cols-2">
    <Card
      v-for="source in items"
      :key="source.mealEntryId"
      as="button"
      interactive
      radius="lg"
      class="overflow-hidden text-left"
      @click="emit('toggle', source.mealEntryId)"
    >
      <img :src="source.photoUrl" alt="" class="aspect-[4/5] w-full object-cover" />
      <div class="space-y-2 p-3">
        <div class="flex items-center justify-between gap-2">
          <strong class="text-[length:var(--font-size-body)] text-[color:var(--color-text)]">
            {{ source.slotLabel || source.slot }}
          </strong>
          <span
            class="rounded-[var(--radius-pill)] px-2 py-1 text-[length:var(--font-size-caption)] font-semibold"
            :class="
              selectedIdSet.has(source.mealEntryId)
                ? 'bg-[var(--color-brand)] text-[color:var(--color-text-on-brand)]'
                : 'bg-[var(--color-bg-muted)] text-[color:var(--color-text-soft)]'
            "
          >
            {{ selectedIdSet.has(source.mealEntryId) ? selectionIndex(source.mealEntryId) + 1 : '선택' }}
          </span>
        </div>
        <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
          {{ source.eatenAt }}
        </p>
        <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
          {{ source.nutrition.kcal ?? '-' }} kcal
        </p>
      </div>
    </Card>
  </div>
</template>
