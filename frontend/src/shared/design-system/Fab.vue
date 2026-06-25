<script setup lang="ts">
import Icon from './Icon.vue'

type Variant = 'brand' | 'accent'
type Size = 'md' | 'lg'

const props = withDefaults(
  defineProps<{
    variant?: Variant
    size?: Size
    /** required for screen readers — bind via `:aria-label="..."` at call site */
    ariaLabel: string
    disabled?: boolean
  }>(),
  {
    variant: 'accent',
    size: 'md',
    disabled: false,
  },
)

const variantClass: Record<Variant, string> = {
  brand:
    'bg-[var(--color-brand)] text-[color:var(--color-text-on-brand)] shadow-[var(--shadow-brand)] hover:bg-[var(--color-brand-hover)]',
  accent:
    'bg-[var(--color-accent)] text-[color:var(--color-text-on-accent)] shadow-[var(--shadow-accent)] hover:bg-[var(--color-accent-hover)]',
}

const sizeClass: Record<Size, string> = {
  md: 'size-14 text-[24px]',
  lg: 'size-16 text-[30px]',
}
</script>

<template>
  <button
    type="button"
    :disabled="disabled"
    :aria-label="ariaLabel"
    :class="[
      'inline-flex items-center justify-center rounded-full ring-4 ring-[var(--color-bg-surface)]',
      'transition duration-[var(--duration-fast)] ease-[var(--ease-standard)]',
      'hover:scale-105 active:scale-95 motion-reduce:transition-none motion-reduce:hover:scale-100 motion-reduce:active:scale-100',
      'focus-visible:outline-none focus-visible:shadow-[var(--ring-brand)]',
      'disabled:opacity-50 disabled:cursor-not-allowed',
      variantClass[props.variant],
      sizeClass[props.size],
    ]"
  >
    <slot><Icon name="plus" /></slot>
  </button>
</template>
