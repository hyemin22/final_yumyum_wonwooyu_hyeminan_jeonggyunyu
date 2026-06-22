<script setup lang="ts">
import { Card } from '@/shared/design-system'
import MyProfileTabs from '@/features/me/components/MyProfileTabs.vue'
import MyHubSidebar from '@/features/me/components/MyHubSidebar.vue'
import { createMySidebarStats } from '@/features/me/components/mySidebarStats'

const sidebarStats = createMySidebarStats()

const pendingSections = [
  {
    title: '평균 카드',
    description: '평균 칼로리와 탄수·단백·지방 통계가 여기에 연결될 예정입니다.',
  },
  {
    title: '6개월 추이',
    description: '월간 추이 그래프와 균형 점수가 여기에 표시될 예정입니다.',
  },
  {
    title: '자주 먹은 음식 Top5',
    description: '이번 달 자주 먹은 음식 통계가 여기에 표시될 예정입니다.',
  },
  {
    title: '식사 시간대',
    description: '아침·점심·저녁 평균 식사 시각이 여기에 표시될 예정입니다.',
  },
]
</script>

<template>
  <div class="bg-[var(--color-bg)] md:hidden">
    <main class="px-5 pt-6 pb-24">
      <MyProfileTabs active="stats" />

      <section class="mt-5 flex items-center justify-between">
        <button
          type="button"
          disabled
          class="rounded-[var(--radius-pill)] bg-[var(--color-bg-muted)] px-3 py-1 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-muted)] disabled:cursor-not-allowed"
        >
          ←
        </button>
        <div class="text-center">
          <h1 class="font-extrabold text-[color:var(--color-text)]">2026년 5월</h1>
          <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">월간 통계</p>
        </div>
        <button
          type="button"
          disabled
          class="rounded-[var(--radius-pill)] bg-[var(--color-bg-muted)] px-3 py-1 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-muted)] disabled:cursor-not-allowed"
        >
          →
        </button>
      </section>

      <Card variant="accent-tint" radius="md" class="mt-5 border-[var(--color-accent)] p-4">
        <p class="text-[length:var(--font-size-label)] font-extrabold text-[color:var(--color-accent-hover)]">
          AI 코치 · 월간 인사이트
        </p>
        <p class="mt-3 text-[length:var(--font-size-label)] leading-6 text-[color:var(--color-text)]">
          월간 통계 API 연결 전까지 이 영역은 준비 중입니다.
        </p>
      </Card>

      <section class="mt-4 space-y-3">
        <Card
          v-for="section in pendingSections"
          :key="section.title"
          variant="surface"
          radius="md"
          class="p-4"
        >
          <p class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">
            {{ section.title }}
          </p>
          <p class="mt-2 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
            {{ section.description }}
          </p>
          <span class="mt-3 inline-flex rounded-full bg-[var(--color-bg-muted)] px-2 py-1 text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-text-muted)]">
            Coming Soon
          </span>
        </Card>
      </section>
    </main>
  </div>

  <div class="hidden bg-[var(--color-bg)] md:block">
    <main class="mx-auto grid max-w-screen-xl grid-cols-[220px_minmax(0,1fr)]">
      <MyHubSidebar active="stats" :stats="sidebarStats" />

      <section class="px-8 py-8">
        <header class="mb-6 flex items-center gap-4">
          <button
            type="button"
            disabled
            class="grid size-10 place-items-center rounded-[var(--radius-sm)] border border-[var(--color-border)] bg-[var(--color-bg-muted)] text-[22px] text-[color:var(--color-text-muted)] disabled:cursor-not-allowed"
          >
            ←
          </button>
          <div>
            <h1 class="text-[28px] font-extrabold text-[color:var(--color-text)]">2026년 5월</h1>
            <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
              월간 통계
            </p>
          </div>
          <button
            type="button"
            disabled
            class="grid size-10 place-items-center rounded-[var(--radius-sm)] border border-[var(--color-border)] bg-[var(--color-bg-muted)] text-[22px] text-[color:var(--color-text-muted)] disabled:cursor-not-allowed"
          >
            →
          </button>
        </header>

        <Card variant="accent-tint" radius="md" class="border-[var(--color-accent)] p-6">
          <div class="mb-4 flex items-center gap-3 text-[length:var(--font-size-label)] font-extrabold text-[color:var(--color-accent-hover)]">
            <span>AI 코치</span>
            <span>월간 인사이트</span>
          </div>
          <p class="text-[length:var(--font-size-label)] leading-6 text-[color:var(--color-text)]">
            월간 통계 대시보드는 API 연동 전까지 준비 중 상태로 유지합니다.
          </p>
        </Card>

        <section class="mt-5 grid gap-4 md:grid-cols-2 xl:grid-cols-4">
          <Card
            v-for="section in pendingSections"
            :key="section.title"
            variant="surface"
            radius="md"
            class="p-5"
          >
            <p class="font-extrabold text-[color:var(--color-text)]">{{ section.title }}</p>
            <p class="mt-2 text-[length:var(--font-size-label)] leading-6 text-[color:var(--color-text-soft)]">
              {{ section.description }}
            </p>
            <span class="mt-4 inline-flex rounded-full bg-[var(--color-bg-muted)] px-2.5 py-1 text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-text-muted)]">
              Coming Soon
            </span>
          </Card>
        </section>
      </section>
    </main>
  </div>
</template>
