<script setup lang="ts">
import { useHome } from '@/features/home/composables/useHome'
import TodaySummaryCard from '@/features/home/components/TodaySummaryCard.vue'
import MealTimeline from '@/features/home/components/MealTimeline.vue'
import WeeklyTrendCard from '@/features/home/components/WeeklyTrendCard.vue'
import RecentMeals from '@/features/home/components/RecentMeals.vue'

const HOME_TITLE = '\uC624\uB298\uC758 \uAE30\uB85D'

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
  dailyRecommendations,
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
  <div class="bg-white">
    <main
      class="mx-auto max-w-[1600px] px-5 pt-6 pb-[calc(var(--tabbar-height)+max(var(--safe-area-bottom),1rem))] md:px-9 md:pt-7 md:pb-10"
    >
      <section class="mb-5 flex flex-col gap-1 md:mb-7">
        <p class="text-[length:var(--font-size-label)] font-semibold text-[#77b53b]">
          {{ headerLabel }}
        </p>
        <h1 class="text-[32px] font-extrabold tracking-[-0.04em] text-[#172412] md:text-[44px]">
          {{ HOME_TITLE }}
        </h1>
      </section>

      <div
        class="flex flex-col gap-5 md:grid md:grid-cols-[384px_minmax(0,1fr)] md:grid-rows-[auto_1fr_auto] md:items-start md:gap-x-9 md:gap-y-5"
      >
        <TodaySummaryCard
          :total="todayTotal"
          :has-meals="meals.length > 0"
          class="md:col-start-1 md:row-start-1 md:self-start motion-safe:animate-f5-fade-in-up"
          style="animation-delay: 0ms"
        />

        <MealTimeline
          :meals="meals"
          :now-label="nowLabel"
          :next-unrecorded-slot="nextUnrecordedSlot"
          :is-loading="isLoading"
          :error="!!error"
          :daily-insight="dailyInsight"
          :daily-recommendations="dailyRecommendations"
          :insight-loading="insightLoading"
          :insight-error="insightError"
          :insight-generated-at="insightGeneratedAt"
          class="md:col-start-2 md:row-start-1 md:row-span-2 motion-safe:animate-f5-fade-in-up"
          style="animation-delay: 60ms"
          @reload="reloadInsight()"
        />

        <WeeklyTrendCard
          :days="weeklyTrend"
          :week-score="weeklyScore"
          :week-kcal-total="weeklyKcalTotal"
          :today="today"
          :goal-kcal="todayTotal.goalKcal"
          :loading="weeklyTrendLoading"
          :error="weeklyTrendError"
          class="md:col-start-1 md:row-start-3 md:self-start motion-safe:animate-f5-fade-in-up"
          style="animation-delay: 120ms"
        />

        <RecentMeals
          :meals="recentMeals"
          :loading="recentLoading"
          :error="recentError"
          class="md:col-span-2 md:row-start-3 motion-safe:animate-f5-fade-in-up"
          style="animation-delay: 180ms"
        />
      </div>
    </main>
  </div>
</template>
