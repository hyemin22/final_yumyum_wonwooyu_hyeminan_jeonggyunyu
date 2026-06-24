<script setup lang="ts">
/**
 * 홈 · 대시보드 (F5) — 프로토타입: AppF5 / WebF5
 * 라우트: /home
 *
 * 단일 반응형 레이아웃 (이중 md:hidden / md:block 트리 제거).
 * 데이터는 useHome (실 API: GET /meals?date=오늘 + GET /me).
 * 컴포넌트: TodaySummaryCard · MealTimeline · WeeklyTrendCard · RecentMeals
 */
import { useHome } from '@/features/home/composables/useHome'
import TodaySummaryCard from '@/features/home/components/TodaySummaryCard.vue'
import MealTimeline from '@/features/home/components/MealTimeline.vue'
import WeeklyTrendCard from '@/features/home/components/WeeklyTrendCard.vue'
import RecentMeals from '@/features/home/components/RecentMeals.vue'
import AiInsightCard from '@/features/home/components/AiInsightCard.vue'

const {
  today,
  headerLabel,
  nowLabel,
  todayTotal,
  meals,
  recentMeals,
  recentLoading,
  recentError,
  weeklyTrend,
  weeklyTrendLoading,
  weeklyTrendError,
  weeklyScore,
  weeklyKcalTotal,
  dailyInsight,
  insightLoading,
  insightError,
  insightGeneratedAt,
  reloadInsight,
  isLoading,
  error,
  nextUnrecordedSlot,
} = useHome()
</script>

<template>
  <div class="bg-[var(--color-bg)]">
    <main
      class="mx-auto max-w-screen-xl px-5 pt-6 pb-[calc(var(--tabbar-height)+max(var(--safe-area-bottom),1rem))] md:px-8 md:py-8 md:pb-8"
    >
      <!-- 헤더 -->
      <section class="mb-5 flex flex-col gap-1 md:mb-6">
        <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
          {{ headerLabel }}
        </p>
        <h1 class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
          오늘의 기록
        </h1>
      </section>

      <!-- AI 영양 분석 배너 — 전체폭, 그리드 밖 -->
      <AiInsightCard
        :insight="dailyInsight"
        :loading="insightLoading"
        :error="insightError"
        :generated-at="insightGeneratedAt"
        class="mb-5 md:mb-6"
        @reload="reloadInsight()"
      />

      <!--
        단일 DOM — 모바일은 flex col 순서대로,
        데스크톱은 CSS Grid로 2열 재배치.
        순서: [TodaySummary, Timeline(right tall), WeeklyTrend, RecentMeals(full)]
      -->
      <div
        class="flex flex-col gap-5 md:grid md:gap-6 md:grid-cols-[minmax(0,1fr)_minmax(0,1.2fr)] md:grid-rows-[auto_auto_auto]"
      >
        <!-- 오늘 합계: 모바일 1위 / 데스크톱 col1 row1 -->
        <TodaySummaryCard
          :total="todayTotal"
          class="md:col-start-1 md:row-start-1"
        />

        <!-- 식사 타임라인: 모바일 2위 / 데스크톱 col2 row1~2 (tall) -->
        <MealTimeline
          :meals="meals"
          :now-label="nowLabel"
          :next-unrecorded-slot="nextUnrecordedSlot"
          :is-loading="isLoading"
          :error="!!error"
          class="md:col-start-2 md:row-start-1 md:row-span-2"
        />

        <!-- 이번 주 추이: 모바일 3위 / 데스크톱 col1 row2 -->
        <WeeklyTrendCard
          :days="weeklyTrend"
          :week-score="weeklyScore"
          :week-kcal-total="weeklyKcalTotal"
          :today="today"
          :goal-kcal="todayTotal.goalKcal"
          :loading="weeklyTrendLoading"
          :error="weeklyTrendError"
          class="md:col-start-1 md:row-start-2"
        />

        <!-- 최근 등록한 끼니: 모바일 4위 / 데스크톱 col1~2 row3 (full width) -->
        <RecentMeals
          :meals="recentMeals"
          :loading="recentLoading"
          :error="recentError"
          class="md:col-span-2 md:row-start-3"
        />
      </div>
    </main>
  </div>
</template>
