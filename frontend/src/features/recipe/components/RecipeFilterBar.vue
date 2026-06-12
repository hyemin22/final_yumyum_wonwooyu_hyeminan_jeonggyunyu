<script setup lang="ts">
import type { RecipeDifficulty, RecipeSort, TagCount } from '../api'

/**
 * feed·검색 공유 필터 — 태그(복수, AND)·난이도(복수, OR)·조리시간(15/30/60 단일)·정렬 3종.
 * 상태는 페이지가 라우트 query와 동기화하고, 이 컴포넌트는 표시·토글만 담당한다.
 */
export interface RecipeFilterState {
  tags: string[]
  difficulties: RecipeDifficulty[]
  maxMinutes: number | null
  sort: RecipeSort
}

const props = defineProps<{
  modelValue: RecipeFilterState
  tagOptions: TagCount[]
}>()

const emit = defineEmits<{ 'update:modelValue': [value: RecipeFilterState] }>()

const DIFFICULTIES: { value: RecipeDifficulty; label: string }[] = [
  { value: 'easy', label: '쉬움' },
  { value: 'medium', label: '보통' },
  { value: 'hard', label: '어려움' },
]

const MINUTES = [15, 30, 60]

const SORTS: { value: RecipeSort; label: string }[] = [
  { value: 'latest', label: '최신순' },
  { value: 'popular', label: '저장 많은 순' },
  { value: 'shortest', label: '조리시간 짧은 순' },
]

function toggleTag(name: string) {
  const tags = props.modelValue.tags.includes(name)
    ? props.modelValue.tags.filter((t) => t !== name)
    : [...props.modelValue.tags, name]
  emit('update:modelValue', { ...props.modelValue, tags })
}

function toggleDifficulty(value: RecipeDifficulty) {
  const difficulties = props.modelValue.difficulties.includes(value)
    ? props.modelValue.difficulties.filter((d) => d !== value)
    : [...props.modelValue.difficulties, value]
  emit('update:modelValue', { ...props.modelValue, difficulties })
}

function toggleMinutes(value: number) {
  emit('update:modelValue', {
    ...props.modelValue,
    maxMinutes: props.modelValue.maxMinutes === value ? null : value,
  })
}

function setSort(event: Event) {
  emit('update:modelValue', {
    ...props.modelValue,
    sort: (event.target as HTMLSelectElement).value as RecipeSort,
  })
}

const chipBase =
  'rounded-full border px-3 py-1 text-[length:var(--font-size-label)] font-semibold transition-colors'
const chipOn =
  'border-[var(--color-brand)] bg-[var(--color-brand)] text-[color:var(--color-text-on-brand)]'
const chipOff =
  'border-[var(--color-border)] bg-[var(--color-bg-surface)] text-[color:var(--color-text-soft)]'
</script>

<template>
  <div class="flex flex-col gap-2">
    <div v-if="tagOptions.length" class="flex flex-wrap gap-1.5" role="group" aria-label="태그 필터">
      <button
        v-for="tag in tagOptions"
        :key="tag.name"
        type="button"
        :aria-pressed="modelValue.tags.includes(tag.name)"
        :class="[chipBase, modelValue.tags.includes(tag.name) ? chipOn : chipOff]"
        @click="toggleTag(tag.name)"
      >
        #{{ tag.name }}
      </button>
    </div>

    <div class="flex flex-wrap items-center gap-1.5">
      <div class="flex gap-1.5" role="group" aria-label="난이도 필터">
        <button
          v-for="d in DIFFICULTIES"
          :key="d.value"
          type="button"
          :aria-pressed="modelValue.difficulties.includes(d.value)"
          :class="[chipBase, modelValue.difficulties.includes(d.value) ? chipOn : chipOff]"
          @click="toggleDifficulty(d.value)"
        >
          {{ d.label }}
        </button>
      </div>

      <span aria-hidden="true" class="mx-0.5 h-4 w-px bg-[var(--color-border)]" />

      <div class="flex gap-1.5" role="group" aria-label="조리시간 필터">
        <button
          v-for="m in MINUTES"
          :key="m"
          type="button"
          :aria-pressed="modelValue.maxMinutes === m"
          :class="[chipBase, modelValue.maxMinutes === m ? chipOn : chipOff]"
          @click="toggleMinutes(m)"
        >
          {{ m }}분↓
        </button>
      </div>

      <select
        aria-label="정렬"
        :value="modelValue.sort"
        class="ml-auto rounded-[var(--radius-sm)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-2 py-1 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)]"
        @change="setSort"
      >
        <option v-for="s in SORTS" :key="s.value" :value="s.value">{{ s.label }}</option>
      </select>
    </div>
  </div>
</template>
