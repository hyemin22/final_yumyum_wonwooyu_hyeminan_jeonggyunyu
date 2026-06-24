<script setup lang="ts">
/**
 * 홈 섹션 공통 헤더.
 * label: 섹션 이름 (예 "이번 주 추이")
 * note: 보조 설명 (예 "최근 7끼") — optional
 * #action 슬롯: 우측 액션 (예 "전체 기록 →" 버튼)
 */
defineProps<{
  label: string
  note?: string
}>()
</script>

<template>
  <header class="flex items-center justify-between">
    <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
      {{ label }}
      <span v-if="note" class="text-[color:var(--color-text-muted)]">{{ note }}</span>
    </p>
    <slot name="action" />
  </header>
</template>
