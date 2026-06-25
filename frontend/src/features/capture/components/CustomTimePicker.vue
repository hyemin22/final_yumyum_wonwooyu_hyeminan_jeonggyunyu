<script setup lang="ts">
import { computed, ref } from 'vue'
import { onClickOutside } from '@vueuse/core'

const props = defineProps<{ modelValue: string }>()
const emit = defineEmits<{
  'update:modelValue': [value: string]
  change: []
}>()

const open = ref(false)
const rootRef = ref<HTMLElement | null>(null)

onClickOutside(rootRef, () => {
  if (open.value) open.value = false
})

const period = computed(() => {
  const h = parseInt(props.modelValue.split(':')[0], 10)
  return h >= 12 ? 'PM' : 'AM'
})

const hour12 = computed(() => {
  const h = parseInt(props.modelValue.split(':')[0], 10)
  if (h === 0) return 12
  if (h > 12) return h - 12
  return h
})

const minute = computed(() => props.modelValue.split(':')[1] || '00')

function updateTime(newPeriod: 'AM' | 'PM', newHour12: number, newMin: string) {
  let h24 = newHour12
  if (newPeriod === 'AM' && newHour12 === 12) h24 = 0
  if (newPeriod === 'PM' && newHour12 < 12) h24 = newHour12 + 12

  const hh = String(h24).padStart(2, '0')
  const newTime = `${hh}:${newMin}`
  emit('update:modelValue', newTime)
  emit('change')
}

function setPeriod(p: 'AM' | 'PM') {
  updateTime(p, hour12.value, minute.value)
}

function setHour(h: number) {
  updateTime(period.value, h, minute.value)
}

function setMinute(m: string) {
  updateTime(period.value, hour12.value, m)
}

const hours = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12]
const minutes = ['00', '10', '20', '30', '40', '50']
</script>

<template>
  <div class="relative inline-block" ref="rootRef">
    <button
      type="button"
      :aria-expanded="open"
      class="relative inline-flex h-11 items-center gap-2 rounded-full border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-5 text-[length:var(--font-size-body)] font-bold text-[color:var(--color-text)] transition-colors hover:bg-[var(--color-bg-muted)]"
      @click="open = !open"
    >
      {{ modelValue }}
      <span aria-hidden="true" class="text-[11px]">▾</span>
    </button>

    <div
      v-if="open"
      class="absolute left-0 top-full z-[var(--z-dropdown)] mt-2 flex w-[280px] gap-3 rounded-[var(--radius-lg)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] p-3 shadow-[var(--shadow-md)] sm:w-[320px] sm:gap-4 sm:p-4"
    >
      <!-- AM/PM -->
      <div class="flex flex-col gap-2">
        <button
          type="button"
          :class="[
            'w-14 rounded-md py-2 text-sm font-bold transition-colors sm:w-16',
            period === 'AM'
              ? 'bg-[var(--color-brand)] text-white'
              : 'bg-[var(--color-bg-muted)] text-[color:var(--color-text-soft)] hover:bg-[var(--color-border-soft)]',
          ]"
          @click="setPeriod('AM')"
        >
          오전
        </button>
        <button
          type="button"
          :class="[
            'w-14 rounded-md py-2 text-sm font-bold transition-colors sm:w-16',
            period === 'PM'
              ? 'bg-[var(--color-brand)] text-white'
              : 'bg-[var(--color-bg-muted)] text-[color:var(--color-text-soft)] hover:bg-[var(--color-border-soft)]',
          ]"
          @click="setPeriod('PM')"
        >
          오후
        </button>
      </div>
      
      <!-- Hour -->
      <div class="grid flex-1 grid-cols-4 gap-1.5 sm:gap-2">
        <button
          v-for="h in hours"
          :key="h"
          type="button"
          :class="[
            'rounded-md py-1.5 text-[13px] font-bold transition-colors sm:text-sm',
            hour12 === h
              ? 'bg-[var(--color-brand)] text-white'
              : 'bg-[var(--color-bg-muted)] text-[color:var(--color-text)] hover:bg-[var(--color-border-soft)]',
          ]"
          @click="setHour(h)"
        >
          {{ h < 10 ? `0${h}` : h }}
        </button>
      </div>

      <!-- Minute -->
      <div class="grid flex-1 grid-cols-2 gap-1.5 border-l border-[var(--color-border-soft)] pl-3 sm:gap-2 sm:pl-4">
        <button
          v-for="m in minutes"
          :key="m"
          type="button"
          :class="[
            'rounded-md py-1.5 text-[13px] font-bold transition-colors sm:text-sm',
            minute === m
              ? 'bg-[var(--color-brand)] text-white'
              : 'bg-[var(--color-bg-muted)] text-[color:var(--color-text)] hover:bg-[var(--color-border-soft)]',
          ]"
          @click="setMinute(m)"
        >
          {{ m }}
        </button>
      </div>
    </div>
  </div>
</template>
