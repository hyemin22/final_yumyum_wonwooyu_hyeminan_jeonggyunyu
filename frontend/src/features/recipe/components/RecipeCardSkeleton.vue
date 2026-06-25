<script setup lang="ts">
/**
 * RecipeCard 로딩 스켈레톤 — 실제 카드 레이아웃(aspect-video 썸네일 + 제목 2줄 + 메타) 미러.
 * 피드 그리드 초기 로드·무한스크롤 append 시 공간을 예약해 팝인/높이 점프를 막는다.
 * 색·펄스는 repo 관용구(SavedRecipesPage) 따름. reduce-motion 시 펄스 정지.
 */
</script>

<template>
  <div
    aria-hidden="true"
    class="flex flex-col overflow-hidden rounded-[var(--radius-md)] border border-[var(--color-border-soft)] bg-[var(--color-bg-surface)] shadow-[var(--shadow-sm)]"
  >
    <div class="aspect-video w-full bg-[var(--color-bg-muted)] motion-safe:animate-pulse" />
    <div class="flex flex-col gap-2 p-3">
      <!-- 제목 2줄 자리 (실제 카드 title min-h와 같은 높이 예약) -->
      <div class="flex flex-col gap-1.5">
        <span class="h-3 w-full rounded-full bg-[var(--color-bg-muted)] motion-safe:animate-pulse" />
        <span class="h-3 w-3/5 rounded-full bg-[var(--color-bg-muted)] motion-safe:animate-pulse" />
      </div>
      <!-- 메타 자리 -->
      <span class="h-2.5 w-2/5 rounded-full bg-[var(--color-bg-muted)] motion-safe:animate-pulse" />
    </div>
  </div>
</template>
