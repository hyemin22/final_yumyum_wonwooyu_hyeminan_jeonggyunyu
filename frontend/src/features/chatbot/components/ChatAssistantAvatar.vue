<script setup lang="ts">
/**
 * ChatAssistantAvatar — 츄츄츄 요리 선생님 아바타 (순수 표현).
 *
 * 브랜드 틴트 원형 + 포크&나이프 아이콘. 순수 장식(aria-hidden).
 * 3곳 재사용: ChatBubble(assistant 첫 메시지) · ChatTypingIndicator · ChatWelcome.
 */
import { Icon } from '@/shared/design-system'

type Size = 'sm' | 'md'

const props = withDefaults(defineProps<{ size?: Size }>(), { size: 'sm' })

const sizeClass: Record<Size, string> = {
  sm: 'size-7 text-[14px]',
  md: 'size-14 text-[28px]',
}
</script>

<template>
  <div
    :class="[
      'flex shrink-0 items-center justify-center rounded-full',
      'bg-[var(--color-brand-tint)] border border-[var(--color-border-soft)]',
      sizeClass[props.size],
    ]"
    aria-hidden="true"
  >
    <Icon name="fork-knife-fill" class="text-[color:var(--color-brand-deep)]" />
  </div>
</template>
