<script setup lang="ts">
import { computed } from 'vue'

/**
 * 칼로리 소비/목표 도넛 차트.
 * SVG stroke-dasharray 기반 순수 CSS 링 — 외부 의존성 없음.
 */
const props = withDefaults(
  defineProps<{
    consumed: number
    goal: number
    /** 도넛 SVG 크기 (px, viewBox와 같은 단위) */
    size?: number
  }>(),
  { size: 120 },
)

const RADIUS = 45
const STROKE = 12
const CENTER = 60
const CIRCUMFERENCE = 2 * Math.PI * RADIUS

const progress = computed(() => {
  if (!props.goal || props.goal <= 0) return 0
  return Math.min(props.consumed / props.goal, 1)
})

const dashArray = computed(
  () => `${(progress.value * CIRCUMFERENCE).toFixed(2)} ${CIRCUMFERENCE.toFixed(2)}`,
)
</script>

<template>
  <svg
    :width="size"
    :height="size"
    viewBox="0 0 120 120"
    role="img"
    :aria-label="`칼로리 ${consumed.toLocaleString()} / ${goal.toLocaleString()} kcal`"
  >
    <!-- 트랙 링 -->
    <circle
      :cx="CENTER"
      :cy="CENTER"
      :r="RADIUS"
      :stroke-width="STROKE"
      fill="none"
      class="stroke-[var(--color-bg-muted)]"
      style="stroke: var(--color-brand-50)"
    />
    <!-- 진행 링 -->
    <circle
      :cx="CENTER"
      :cy="CENTER"
      :r="RADIUS"
      :stroke-width="STROKE"
      fill="none"
      stroke-linecap="round"
      :stroke-dasharray="dashArray"
      stroke-dashoffset="0"
      transform="rotate(-90 60 60)"
      style="stroke: var(--color-brand); transition: stroke-dasharray 0.5s ease"
    />
    <!-- 중앙 텍스트: 소비 kcal -->
    <text
      :x="CENTER"
      :y="CENTER - 6"
      text-anchor="middle"
      dominant-baseline="middle"
      font-size="18"
      font-weight="800"
      style="fill: var(--color-text); font-family: var(--font-sans)"
    >
      {{ consumed.toLocaleString() }}
    </text>
    <!-- 중앙 하단: / 목표 kcal -->
    <text
      :x="CENTER"
      :y="CENTER + 14"
      text-anchor="middle"
      dominant-baseline="middle"
      font-size="10"
      style="fill: var(--color-text-soft); font-family: var(--font-sans)"
    >
      / {{ goal.toLocaleString() }} kcal
    </text>
  </svg>
</template>
