<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ modelValue: string }>()
const emit = defineEmits<{
  'update:modelValue': [value: string]
  change: []
}>()

const period = computed({
  get() {
    const parts = props.modelValue.split(':')
    const h = parseInt(parts[0] || '0', 10)
    return h >= 12 ? 'PM' : 'AM'
  },
  set(newPeriod) {
    updateTime(newPeriod, hour12.value, minute.value)
  }
})

const hour12 = computed({
  get() {
    const parts = props.modelValue.split(':')
    const h = parseInt(parts[0] || '0', 10)
    if (h === 0) return 12
    if (h > 12) return h - 12
    return h
  },
  set(newHour) {
    updateTime(period.value, newHour, minute.value)
  }
})

const minute = computed({
  get() {
    const parts = props.modelValue.split(':')
    return parts[1] || '00'
  },
  set(newMin) {
    updateTime(period.value, hour12.value, newMin)
  }
})

function updateTime(p: 'AM' | 'PM', h12: number, m: string) {
  let h24 = h12
  if (p === 'AM' && h12 === 12) h24 = 0
  if (p === 'PM' && h12 < 12) h24 = h12 + 12

  const hh = String(h24).padStart(2, '0')
  const newTime = `${hh}:${m}`
  emit('update:modelValue', newTime)
  emit('change')
}

const hours = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12]
const minutes = Array.from({ length: 60 }, (_, i) => String(i).padStart(2, '0'))
</script>

<template>
  <div class="flex items-center gap-1.5 sm:gap-2">
    <!-- AM/PM -->
    <div class="relative">
      <select
        v-model="period"
        class="appearance-none rounded-full border border-[var(--color-border)] bg-[var(--color-bg-surface)] pl-4 pr-8 h-11 text-[14px] font-bold text-[color:var(--color-text)] outline-none focus:border-[var(--color-brand)] transition-colors hover:bg-[var(--color-bg-muted)] cursor-pointer"
      >
        <option value="AM">오전</option>
        <option value="PM">오후</option>
      </select>
      <span class="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-[9px] text-[color:var(--color-text-soft)]">▾</span>
    </div>

    <!-- Hour -->
    <div class="relative">
      <select
        v-model="hour12"
        class="appearance-none rounded-full border border-[var(--color-border)] bg-[var(--color-bg-surface)] pl-4 pr-8 h-11 text-[14px] font-bold text-[color:var(--color-text)] outline-none focus:border-[var(--color-brand)] transition-colors hover:bg-[var(--color-bg-muted)] cursor-pointer"
      >
        <option v-for="h in hours" :key="h" :value="h">{{ h < 10 ? `0${h}` : h }}</option>
      </select>
      <span class="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-[9px] text-[color:var(--color-text-soft)]">▾</span>
    </div>

    <span class="text-[length:var(--font-size-body)] font-bold text-[color:var(--color-text-soft)]">:</span>

    <!-- Minute -->
    <div class="relative">
      <select
        v-model="minute"
        class="appearance-none rounded-full border border-[var(--color-border)] bg-[var(--color-bg-surface)] pl-4 pr-8 h-11 text-[14px] font-bold text-[color:var(--color-text)] outline-none focus:border-[var(--color-brand)] transition-colors hover:bg-[var(--color-bg-muted)] cursor-pointer"
      >
        <option v-for="m in minutes" :key="m" :value="m">{{ m }}</option>
      </select>
      <span class="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-[9px] text-[color:var(--color-text-soft)]">▾</span>
    </div>
  </div>
</template>
