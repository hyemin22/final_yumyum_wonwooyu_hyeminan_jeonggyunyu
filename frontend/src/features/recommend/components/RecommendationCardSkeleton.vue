<script setup lang="ts">
/**
 * RecommendationCard 로딩 스켈레톤 — 실제 카드(고정 h-24/md:h-[110px] 썸네일 + 제목 2줄 + 메타) 미러.
 * 초기 로드·loadMore 시 공간 예약, reduce-motion 존중.
 */
</script>

<template>
  <div
    aria-hidden="true"
    class="overflow-hidden rounded-[var(--radius-sm)] border border-[var(--color-border-soft)] bg-[var(--color-bg-surface)] shadow-[var(--shadow-sm)]"
  >
    <div class="h-24 w-full bg-[var(--color-bg-muted)] motion-safe:animate-pulse md:h-[110px]" />
    <div class="flex flex-col gap-1.5 px-2 py-2 md:p-2.5">
      <span class="h-2.5 w-full rounded-full bg-[var(--color-bg-muted)] motion-safe:animate-pulse" />
      <span class="h-2.5 w-3/5 rounded-full bg-[var(--color-bg-muted)] motion-safe:animate-pulse" />
      <span class="mt-0.5 h-2 w-2/5 rounded-full bg-[var(--color-bg-muted)] motion-safe:animate-pulse" />
    </div>
  </div>
</template>
