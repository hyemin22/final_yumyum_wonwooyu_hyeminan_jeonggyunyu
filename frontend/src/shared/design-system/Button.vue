<script setup lang="ts">
type Variant = 'primary' | 'secondary' | 'ghost' | 'accent' | 'kakao'
type Size = 'sm' | 'md' | 'lg'

const props = withDefaults(
  defineProps<{
    variant?: Variant
    size?: Size
    disabled?: boolean
    loading?: boolean
    pill?: boolean
    type?: 'button' | 'submit' | 'reset'
  }>(),
  {
    variant: 'primary',
    size: 'md',
    type: 'button',
    disabled: false,
    loading: false,
    pill: false,
  },
)

const variantClass: Record<Variant, string> = {
  primary:
    'bg-[var(--color-brand)] hover:bg-[var(--color-brand-hover)] text-[color:var(--color-text-on-brand)] shadow-[var(--shadow-brand)]',
  secondary:
    'bg-[var(--color-bg-surface)] text-[color:var(--color-text)] border border-[var(--color-border)] hover:bg-[var(--color-bg-muted)]',
  ghost:
    'bg-transparent text-[color:var(--color-text)] hover:bg-[var(--color-bg-muted)]',
  accent:
    'bg-[var(--color-accent)] hover:bg-[var(--color-accent-hover)] text-[color:var(--color-text-on-accent)] shadow-[var(--shadow-accent)]',
  kakao:
    'bg-[var(--color-kakao)] hover:bg-[var(--color-kakao)] text-[color:var(--color-kakao-ink)] active:opacity-85',
}

const sizeClass: Record<Size, string> = {
  sm: 'h-9 px-3 text-[length:var(--font-size-label)] font-semibold',
  md: 'h-11 px-4 text-[length:var(--font-size-body)] font-semibold',
  lg: 'h-13 px-6 text-[length:var(--font-size-body)] font-bold',
}
</script>

<template>
  <button
    :type="type"
    :disabled="disabled || loading"
    :aria-disabled="disabled || undefined"
    :aria-busy="loading || undefined"
    :class="[
      'inline-flex items-center justify-center gap-2 select-none',
      'transition duration-[var(--duration-fast)] ease-[var(--ease-standard)]',
      'active:scale-[0.97] motion-reduce:transition-none motion-reduce:active:scale-100',
      'focus-visible:outline-none focus-visible:shadow-[var(--ring-brand)]',
      'disabled:opacity-50 disabled:cursor-not-allowed disabled:shadow-none',
      pill ? 'rounded-[var(--radius-pill)]' : 'rounded-[var(--radius-md)]',
      variantClass[props.variant],
      sizeClass[props.size],
    ]"
  >
    <span
      v-if="loading"
      aria-hidden="true"
      class="inline-block size-4 animate-spin rounded-full border-2 border-current border-t-transparent"
    />
    <slot v-else name="icon-leading" />
    <slot />
    <slot name="icon-trailing" />
  </button>
</template>
