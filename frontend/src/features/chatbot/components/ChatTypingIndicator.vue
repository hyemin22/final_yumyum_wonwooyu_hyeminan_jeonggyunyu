<script setup lang="ts">
/**
 * ChatTypingIndicator — 어시스턴트 응답 대기 표식 (순수 표현).
 * ChatMessageList가 sending 상태일 때 목록 바닥에 인라인으로 렌더한다.
 */
</script>

<template>
  <li class="flex w-full justify-start" aria-live="polite">
    <div
      class="flex items-center gap-2 rounded-[var(--radius-lg)] border border-[var(--color-border-soft)] bg-[var(--color-bg-surface)] px-3.5 py-2 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)] shadow-[var(--shadow-sm)]"
    >
      <span
        aria-hidden="true"
        class="inline-block size-3.5 animate-spin rounded-full border-2 border-[var(--color-text-muted)] border-t-transparent"
      />
      <span>응답 대기중</span>
    </div>
  </li>
</template>
