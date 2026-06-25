<script setup lang="ts">
type Variant = 'surface' | 'muted' | 'brand-tint' | 'accent-tint'
type Radius = 'sm' | 'md' | 'lg'

const props = withDefaults(
  defineProps<{
    variant?: Variant
    radius?: Radius
    as?: 'div' | 'article' | 'section' | 'button'
    interactive?: boolean
  }>(),
  {
    variant: 'surface',
    radius: 'md',
    as: 'div',
    interactive: false,
  },
)

const variantClass: Record<Variant, string> = {
  surface: 'bg-[var(--color-bg-surface)] shadow-[var(--shadow-sm)]',
  muted: 'bg-[var(--color-bg-muted)]',
  'brand-tint': 'bg-[var(--color-brand-tint)] text-[color:var(--color-brand-deep)]',
  'accent-tint': 'bg-[var(--color-accent-tint)] text-[color:var(--color-accent-hover)]',
}

const radiusClass: Record<Radius, string> = {
  sm: 'rounded-[var(--radius-sm)]',
  md: 'rounded-[var(--radius-md)]',
  lg: 'rounded-[var(--radius-lg)]',
}

function handleKeydown(event: KeyboardEvent) {
  if (!props.interactive || props.as === 'button' || !['Enter', ' '].includes(event.key)) return

  event.preventDefault()
  ;(event.currentTarget as HTMLElement).click()
}
</script>

<template>
  <component
    :is="props.as"
    :role="interactive && as !== 'button' ? 'button' : undefined"
    :tabindex="interactive && as !== 'button' ? 0 : undefined"
    :class="[
      variantClass[props.variant],
      radiusClass[props.radius],
      'border border-[var(--color-border-soft)]',
      interactive && [
        'cursor-pointer',
        'transition duration-[var(--duration-base)] ease-[var(--ease-standard)]',
        'hover:shadow-[var(--shadow-md)] hover:-translate-y-0.5',
        'active:translate-y-0 active:scale-[0.99]',
        'focus-visible:outline-none focus-visible:shadow-[var(--ring-brand)]',
        'motion-reduce:transition-none motion-reduce:hover:translate-y-0 motion-reduce:active:scale-100',
      ],
    ]"
    @keydown="handleKeydown"
  >
    <slot />
  </component>
</template>
