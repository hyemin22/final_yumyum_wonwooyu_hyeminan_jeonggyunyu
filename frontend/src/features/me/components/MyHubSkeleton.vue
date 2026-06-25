<template>
  <!-- 월간 통계 로딩 skeleton — 실제 레이아웃 grid 클래스를 그대로 미러해 레이아웃 점프 0 -->
  <div class="flex flex-col gap-4">
    <!-- 인사이트 카드 자리 -->
    <div class="rounded-[var(--radius-lg)] border border-[var(--color-border-soft)] bg-[var(--color-bg-muted)] p-5 motion-safe:animate-pulse">
      <div class="h-4 w-24 rounded-full bg-[var(--color-bg-tint)]" />
      <div class="mt-3 space-y-2">
        <div class="h-3 w-full rounded-full bg-[var(--color-bg-tint)]" />
        <div class="h-3 w-4/5 rounded-full bg-[var(--color-bg-tint)]" />
      </div>
    </div>

    <!-- 4-up 아바카드 row -->
    <div class="grid gap-3 md:grid-cols-4">
      <div
        v-for="i in 4"
        :key="i"
        class="rounded-[var(--radius-lg)] border border-[var(--color-border-soft)] bg-[var(--color-bg-muted)] p-5 motion-safe:animate-pulse"
      >
        <div class="h-3 w-16 rounded-full bg-[var(--color-bg-tint)]" />
        <div class="mt-3 h-9 w-20 rounded-[var(--radius-sm)] bg-[var(--color-bg-tint)]" />
        <div class="mt-3 h-5 w-12 rounded-full bg-[var(--color-bg-tint)]" />
      </div>
    </div>

    <!-- 차트 + 사이드 row -->
    <div class="grid gap-4 xl:grid-cols-[minmax(0,1.35fr)_360px]">
      <!-- 차트 카드 -->
      <div class="rounded-[var(--radius-lg)] border border-[var(--color-border-soft)] bg-[var(--color-bg-muted)] p-5 motion-safe:animate-pulse md:p-6">
        <div class="h-5 w-32 rounded-full bg-[var(--color-bg-tint)]" />
        <div class="mt-4 h-48 w-full rounded-[var(--radius-md)] bg-[var(--color-bg-tint)]" />
      </div>

      <!-- 사이드 카드 (상위 식품) -->
      <div class="rounded-[var(--radius-lg)] border border-[var(--color-border-soft)] bg-[var(--color-bg-muted)] p-5 motion-safe:animate-pulse md:p-6">
        <div class="h-5 w-24 rounded-full bg-[var(--color-bg-tint)]" />
        <div class="mt-4 space-y-3">
          <div v-for="j in 5" :key="j" class="flex items-center gap-3">
            <div class="h-4 w-4 rounded-full bg-[var(--color-bg-tint)]" />
            <div class="h-3 flex-1 rounded-full bg-[var(--color-bg-tint)]" />
            <div class="h-3 w-10 rounded-full bg-[var(--color-bg-tint)]" />
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
