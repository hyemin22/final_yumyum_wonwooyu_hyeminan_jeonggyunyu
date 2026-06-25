<script setup lang="ts">
/**
 * Checkbox — F5 디자인 시스템
 * - 네이티브 <input type="checkbox"> 위에 커스텀 박스 (a11y 유지)
 * - 체크 시 accent(주황) 배경 + 흰 체크 SVG
 * - v-model(boolean), label, disabled, id props
 */
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    modelValue?: boolean
    label?: string
    disabled?: boolean
    id?: string
  }>(),
  {
    modelValue: false,
    disabled: false,
  },
)

const emit = defineEmits<{
  'update:modelValue': [value: boolean]
}>()

const uid = computed(
  () => props.id ?? `checkbox-${Math.random().toString(36).slice(2, 8)}`,
)

function toggle() {
  if (!props.disabled) emit('update:modelValue', !props.modelValue)
}
</script>

<template>
  <label
    :for="uid"
    :class="[
      'inline-flex cursor-pointer items-center gap-2 select-none',
      disabled && 'cursor-not-allowed opacity-50',
    ]"
  >
    <!-- 네이티브 input: 시각적으로 숨기되 a11y/키보드 접근 유지. peer로 커스텀 박스 focus ring 위임 -->
    <input
      :id="uid"
      type="checkbox"
      class="sr-only peer"
      :checked="modelValue"
      :disabled="disabled"
      @change="toggle"
    />

    <!-- 커스텀 박스: peer-focus-visible로 키보드 포커스 링 표시 -->
    <span
      aria-hidden="true"
      :class="[
        'inline-flex size-5 flex-shrink-0 items-center justify-center rounded-[var(--radius-xs)] border',
        'transition-colors duration-[var(--duration-fast)] ease-[var(--ease-standard)] motion-reduce:transition-none',
        'peer-focus-visible:shadow-[var(--ring-accent)]',
        modelValue
          ? 'border-[var(--color-accent)] bg-[var(--color-accent)]'
          : 'border-[var(--color-border)] bg-[var(--color-bg-surface)]',
      ]"
    >
      <!-- 체크 SVG — 체크 상태일 때만 보임 -->
      <svg
        v-if="modelValue"
        xmlns="http://www.w3.org/2000/svg"
        viewBox="0 0 12 12"
        class="size-3 motion-safe:animate-f5-fade-in"
        fill="none"
        stroke="white"
        stroke-width="2"
        stroke-linecap="round"
        stroke-linejoin="round"
      >
        <polyline points="2,6 5,9 10,3" />
      </svg>
    </span>

    <!-- 라벨 텍스트 -->
    <span
      v-if="label"
      class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]"
    >
      {{ label }}
    </span>
    <slot v-else />
  </label>
</template>
