<script setup lang="ts">
/**
 * ChatTypingIndicator — 어시스턴트 응답 대기 표식 (순수 표현).
 *
 * 츄츄츄 아바타 + 점 3개 bounce 스태거 애니메이션.
 * "응답 대기중" 가시 텍스트 제거 → sr-only로 접근성 유지.
 */
import ChatAssistantAvatar from './ChatAssistantAvatar.vue'
</script>

<template>
  <li class="flex w-full justify-start" aria-live="polite">
    <ChatAssistantAvatar size="sm" class="mt-0.5 mr-2" />
    <div
      class="flex items-center gap-1.5 rounded-[var(--radius-lg)] rounded-bl-[var(--radius-xs)] border border-[var(--color-border-soft)] bg-[var(--color-bg-surface)] px-4 py-3 shadow-[var(--shadow-sm)]"
    >
      <span
        class="size-2 rounded-full bg-[var(--color-text-muted)] animate-bounce [animation-delay:0ms] motion-reduce:animate-none"
        aria-hidden="true"
      />
      <span
        class="size-2 rounded-full bg-[var(--color-text-muted)] animate-bounce [animation-delay:150ms] motion-reduce:animate-none"
        aria-hidden="true"
      />
      <span
        class="size-2 rounded-full bg-[var(--color-text-muted)] animate-bounce [animation-delay:300ms] motion-reduce:animate-none"
        aria-hidden="true"
      />
      <span class="sr-only">츄츄츄가 답변을 작성 중이에요</span>
    </div>
  </li>
</template>
