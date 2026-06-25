<script setup lang="ts">
import { computed, ref } from 'vue'
import { BottomSheet } from '@/shared/design-system'
import { useDeviceLayout } from '@/shared/composables/useDeviceLayout'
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

// Vue는 생략된 Boolean prop을 undefined가 아니라 false로 캐스팅한다.
// showTags/showDifficulty/showTime은 "생략 시 표시"가 기본 의도이므로
// withDefaults로 true를 명시해 캐스팅(false)을 덮는다. 명시 :show-*="false"는 그대로 false.
const props = withDefaults(
  defineProps<{
    modelValue: RecipeFilterState
    tagOptions: TagCount[]
    variant?: 'chips' | 'dropdown'
    singleDifficulty?: boolean
    showSort?: boolean
    /** chips 변형: 태그 칩 렌더 여부 (기본 true). false 시 태그 행 숨김. */
    showTags?: boolean
    /** dropdown/chips 변형: 난이도 필터 표시 여부 (기본 true) */
    showDifficulty?: boolean
    /** dropdown/chips 변형: 조리시간 필터 표시 여부 (기본 true) */
    showTime?: boolean
  }>(),
  { showTags: true, showDifficulty: true, showTime: true },
)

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

const { isDesktop } = useDeviceLayout()
const menu = ref<'filter' | 'sort' | null>(null)
const filterCount = computed(
  () => props.modelValue.difficulties.length + (props.modelValue.maxMinutes === null ? 0 : 1),
)
const selectedSortLabel = computed(
  () => SORTS.find((sort) => sort.value === props.modelValue.sort)?.label ?? '최신순',
)

function toggleTag(name: string) {
  const tags = props.modelValue.tags.includes(name)
    ? props.modelValue.tags.filter((t) => t !== name)
    : [...props.modelValue.tags, name]
  emit('update:modelValue', { ...props.modelValue, tags })
}

function toggleDifficulty(value: RecipeDifficulty) {
  const difficulties = props.singleDifficulty
    ? props.modelValue.difficulties.includes(value)
      ? []
      : [value]
    : props.modelValue.difficulties.includes(value)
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

function setSortValue(sort: RecipeSort) {
  emit('update:modelValue', { ...props.modelValue, sort })
  menu.value = null
}

function resetFilters() {
  emit('update:modelValue', {
    ...props.modelValue,
    difficulties: [],
    maxMinutes: null,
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
  <div v-if="variant === 'dropdown'" class="relative flex flex-col gap-2">
    <div class="flex items-center gap-2">
      <div class="relative">
        <button
          type="button"
          :aria-expanded="menu === 'filter'"
          class="inline-flex h-8 items-center gap-1.5 rounded-full border px-3 text-[11px] font-bold transition-colors md:h-9 md:px-4 md:text-[13px]"
          :class="
            filterCount || menu === 'filter'
              ? 'border-[var(--color-brand)] bg-[var(--color-brand-tint)] text-[color:var(--color-brand-deep)]'
              : 'border-[var(--color-border)] bg-[var(--color-bg-surface)] text-[color:var(--color-text-soft)]'
          "
          @click="menu = menu === 'filter' ? null : 'filter'"
        >
          필터
          <span
            v-if="filterCount"
            class="grid min-w-4 place-items-center rounded-full bg-[var(--color-brand)] px-1 text-[9px] text-white"
          >
            {{ filterCount }}
          </span>
          <span aria-hidden="true" class="text-[9px]">▾</span>
        </button>

        <div
          v-if="menu === 'filter' && isDesktop"
          class="absolute left-0 z-[var(--z-dropdown)] mt-2 w-[300px] rounded-[var(--radius-lg)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] p-4 shadow-[var(--shadow-md)]"
        >
          <div class="flex items-center justify-between">
            <strong class="text-[13px]">필터</strong>
            <button type="button" class="text-[11px] text-[color:var(--color-text-muted)]" @click="resetFilters">
              전체 해제
            </button>
          </div>
          <div v-if="showTime !== false" class="mt-4">
            <p class="text-[11px] font-semibold text-[color:var(--color-text-soft)]">조리시간</p>
            <div class="mt-2 flex flex-wrap gap-2" role="group" aria-label="조리시간 필터">
              <button
                v-for="m in MINUTES"
                :key="m"
                type="button"
                :aria-pressed="modelValue.maxMinutes === m"
                :class="[chipBase, modelValue.maxMinutes === m ? chipOn : chipOff]"
                @click="toggleMinutes(m)"
              >
                {{ m }}분 이하
              </button>
            </div>
          </div>
          <div v-if="showDifficulty !== false" class="mt-4">
            <p class="text-[11px] font-semibold text-[color:var(--color-text-soft)]">난이도</p>
            <div class="mt-2 flex flex-wrap gap-2" role="group" aria-label="난이도 필터">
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
          </div>
          <button
            type="button"
            class="mt-5 h-9 w-full rounded-[var(--radius-md)] bg-[var(--color-brand)] text-[12px] font-bold text-[color:var(--color-text-on-brand)]"
            @click="menu = null"
          >
            적용하기
          </button>
        </div>
      </div>

      <div v-if="showSort !== false" class="relative ml-auto">
        <button
          type="button"
          :aria-expanded="menu === 'sort'"
          class="inline-flex h-8 items-center gap-1.5 rounded-full border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-3 text-[11px] font-bold text-[color:var(--color-text)] md:h-9 md:px-4 md:text-[13px]"
          @click="menu = menu === 'sort' ? null : 'sort'"
        >
          <span class="text-[color:var(--color-text-muted)]">정렬</span>
          {{ selectedSortLabel }}
          <span aria-hidden="true" class="text-[9px]">▾</span>
        </button>
        <div
          v-if="menu === 'sort'"
          class="absolute right-0 z-[var(--z-dropdown)] mt-2 w-48 rounded-[var(--radius-lg)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] p-2 shadow-[var(--shadow-md)]"
        >
          <button
            v-for="sort in SORTS"
            :key="sort.value"
            type="button"
            class="flex w-full items-center gap-2 rounded-[var(--radius-sm)] px-3 py-2.5 text-left text-[12px]"
            :class="modelValue.sort === sort.value ? 'bg-[var(--color-brand-tint)] font-bold' : ''"
            @click="setSortValue(sort.value)"
          >
            <span class="w-3 text-[color:var(--color-brand-deep)]">{{ modelValue.sort === sort.value ? '✓' : '' }}</span>
            {{ sort.label }}
          </button>
        </div>
      </div>
    </div>

    <div v-if="filterCount" class="flex gap-1.5 overflow-x-auto pb-1">
      <button
        v-if="modelValue.maxMinutes !== null"
        type="button"
        class="shrink-0 rounded-full bg-[var(--color-brand-tint)] px-3 py-1.5 text-[11px] font-bold text-[color:var(--color-brand-deep)]"
        @click="toggleMinutes(modelValue.maxMinutes)"
      >
        {{ modelValue.maxMinutes }}분 이하 ×
      </button>
      <button
        v-for="difficulty in modelValue.difficulties"
        :key="difficulty"
        type="button"
        class="shrink-0 rounded-full bg-[var(--color-brand-tint)] px-3 py-1.5 text-[11px] font-bold text-[color:var(--color-brand-deep)]"
        @click="toggleDifficulty(difficulty)"
      >
        {{ DIFFICULTIES.find((item) => item.value === difficulty)?.label }} ×
      </button>
      <button type="button" class="shrink-0 px-2 text-[11px] text-[color:var(--color-text-muted)]" @click="resetFilters">
        초기화
      </button>
    </div>

    <BottomSheet
      :open="menu === 'filter' && !isDesktop"
      title="필터"
      size="md"
      @close="menu = null"
    >
      <p class="text-[11px] text-[color:var(--color-text-muted)]">조건을 선택하면 목록이 좁혀져요.</p>
      <div v-if="showTime !== false" class="mt-5">
        <p class="text-[13px] font-bold">조리시간</p>
        <div class="mt-2 flex flex-wrap gap-2" role="group" aria-label="조리시간 필터">
          <button
            v-for="m in MINUTES"
            :key="m"
            type="button"
            :aria-pressed="modelValue.maxMinutes === m"
            :class="[chipBase, modelValue.maxMinutes === m ? chipOn : chipOff]"
            @click="toggleMinutes(m)"
          >
            {{ m }}분 이하
          </button>
        </div>
      </div>
      <div v-if="showDifficulty !== false" class="mt-5">
        <p class="text-[13px] font-bold">난이도</p>
        <div class="mt-2 flex flex-wrap gap-2" role="group" aria-label="난이도 필터">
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
      </div>
      <div class="mt-6 flex gap-2">
        <button
          type="button"
          class="h-11 flex-1 rounded-[var(--radius-md)] border border-[var(--color-border)] font-semibold"
          @click="resetFilters"
        >
          초기화
        </button>
        <button
          type="button"
          class="h-11 flex-1 rounded-[var(--radius-md)] bg-[var(--color-brand)] font-bold text-[color:var(--color-text-on-brand)]"
          @click="menu = null"
        >
          적용하기
        </button>
      </div>
    </BottomSheet>
  </div>

  <div v-else class="flex flex-col gap-2">
    <!-- 태그 칩 (showTags !== false일 때만) -->
    <div v-if="showTags !== false && tagOptions.length" class="flex flex-wrap gap-1.5" role="group" aria-label="태그 필터">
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

    <div
      v-if="showDifficulty !== false || showTime !== false || showSort !== false"
      class="flex flex-wrap items-center gap-1.5"
    >
      <div v-if="showDifficulty !== false" class="flex gap-1.5" role="group" aria-label="난이도 필터">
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

      <span
        v-if="showDifficulty !== false && showTime !== false"
        aria-hidden="true"
        class="mx-0.5 h-4 w-px bg-[var(--color-border)]"
      />

      <div v-if="showTime !== false" class="flex gap-1.5" role="group" aria-label="조리시간 필터">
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
        v-if="showSort !== false"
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
