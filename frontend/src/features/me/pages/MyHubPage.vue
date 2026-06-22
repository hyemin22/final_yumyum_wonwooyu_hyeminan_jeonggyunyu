<script setup lang="ts">
import { Card } from '@/shared/design-system'
import MyProfileTabs from '@/features/me/components/MyProfileTabs.vue'
import MyHubSidebar from '@/features/me/components/MyHubSidebar.vue'
import { createMySidebarStats } from '@/features/me/components/mySidebarStats'

const sidebarStats = createMySidebarStats()
const metricCards = [
  { label: '평균 칼로리', value: '1,420', unit: 'kcal', badge: '지난달 +5%', good: true },
  { label: '탄수화물 평균', value: '167', unit: 'g', badge: '적정 47%', good: true },
  { label: '단백질 평균', value: '58', unit: 'g', badge: '부족 -12%', good: false },
  { label: '지방 평균', value: '38', unit: 'g', badge: '적정 24%', good: true },
]
const foods = [
  ['닭가슴살', '14회', 96],
  ['현미밥', '12회', 82],
  ['계란', '10회', 68],
  ['아메리카노', '9회', 58],
  ['바나나', '7회', 45],
]
const mealTimes = [
  ['아침', '08:20', 38],
  ['점심', '12:45', 72],
  ['저녁', '19:30', 58],
  ['간식', '15:00', 28],
]
</script>

<template>
  <div class="bg-[var(--color-bg)] md:hidden">
    <main class="px-5 pt-6 pb-24">
      <MyProfileTabs active="stats" />
      <section class="mt-5 flex items-center justify-between">
        <button class="rounded-[var(--radius-pill)] bg-[var(--color-brand-tint)] px-3 py-1 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-brand-deep)]">
          ← 4월
        </button>
        <div class="text-center">
          <h1 class="font-extrabold text-[color:var(--color-text)]">2026년 5월</h1>
          <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">월간 통계</p>
        </div>
        <button class="rounded-[var(--radius-pill)] bg-[var(--color-brand-tint)] px-3 py-1 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-brand-deep)]">
          6월 →
        </button>
      </section>

      <Card variant="accent-tint" radius="md" class="mt-5 border-[var(--color-accent)] p-4">
        <p class="text-[length:var(--font-size-label)] font-extrabold text-[color:var(--color-accent-hover)]">
          AI 코치 · 이번 달 인사이트
        </p>
        <p class="mt-3 text-[length:var(--font-size-label)] leading-6 text-[color:var(--color-text)]">
          아침을 자주 거르고 있어요. 주 3회에서 5회로 늘리면 단백질도 자연스럽게 채워집니다.
        </p>
        <p class="mt-3 border-t border-[var(--color-accent)]/30 pt-3 text-[length:var(--font-size-label)] font-bold">
          지방 비율이 24%로 약간 높아요. 견과류와 드레싱을 줄여보세요.
        </p>
      </Card>

      <section class="mt-4 grid grid-cols-2 gap-3">
        <Card v-for="metric in metricCards" :key="metric.label" variant="surface" radius="md" class="p-4">
          <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">{{ metric.label }}</p>
          <p class="mt-1 text-[26px] font-extrabold leading-none text-[color:var(--color-text)]">
            {{ metric.value }} <span class="text-[length:var(--font-size-label)] font-medium">{{ metric.unit }}</span>
          </p>
          <span
            class="mt-2 inline-flex rounded-[var(--radius-pill)] px-2 py-1 text-[length:var(--font-size-caption)] font-bold"
            :class="metric.good ? 'bg-[var(--color-brand-tint)] text-[color:var(--color-brand-deep)]' : 'bg-red-50 text-red-500'"
          >
            {{ metric.badge }}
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
          <button class="grid size-10 place-items-center rounded-[var(--radius-sm)] border border-[var(--color-border)] bg-white text-[22px]">←</button>
          <div>
            <h1 class="text-[28px] font-extrabold text-[color:var(--color-text)]">2026년 5월</h1>
            <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
              월간 통계 · 화살표로 이전 달 보기
            </p>
          </div>
          <button class="grid size-10 place-items-center rounded-[var(--radius-sm)] border border-[var(--color-border)] bg-white text-[22px]">→</button>
        </header>

        <Card variant="accent-tint" radius="md" class="border-[var(--color-accent)] p-6">
          <div class="mb-4 flex items-center gap-6 text-[length:var(--font-size-label)] font-extrabold text-[color:var(--color-accent-hover)]">
            <span>AI 코치</span>
            <span>이번 달 인사이트</span>
          </div>
          <div class="grid gap-4 md:grid-cols-2">
            <div class="rounded-[var(--radius-sm)] bg-white p-4">
              <p class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-accent-hover)]">탄단지 비율</p>
              <p class="mt-1 text-[length:var(--font-size-label)] leading-6">단백질이 평균 29%로 권장에 거의 도달했지만 지방이 24%로 약간 높아요.</p>
            </div>
            <div class="rounded-[var(--radius-sm)] bg-white p-4">
              <p class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-accent-hover)]">6개월 추이</p>
              <p class="mt-1 text-[length:var(--font-size-label)] leading-6">영양 균형 점수가 5개월 동안 꾸준히 개선되고 있어요.</p>
            </div>
            <div class="rounded-[var(--radius-sm)] bg-white p-4">
              <p class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-accent-hover)]">식사 시간대</p>
              <p class="mt-1 text-[length:var(--font-size-label)] leading-6">아침을 자주 거르고 있어요. 단백질도 자연스럽게 채워집니다.</p>
            </div>
            <div class="rounded-[var(--radius-sm)] bg-white p-4">
              <p class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-accent-hover)]">감량 목표</p>
              <p class="mt-1 text-[length:var(--font-size-label)] leading-6">현재 페이스라면 약 10주 예상. 야식만 줄여도 2주 단축돼요.</p>
            </div>
          </div>
        </Card>

        <section class="mt-5 grid grid-cols-4 gap-4">
          <Card v-for="metric in metricCards" :key="metric.label" variant="surface" radius="md" class="p-5">
            <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">{{ metric.label }}</p>
            <p class="mt-1 text-[34px] font-extrabold leading-none text-[color:var(--color-text)]">
              {{ metric.value }} <span class="text-[length:var(--font-size-label)] font-medium">{{ metric.unit }}</span>
            </p>
            <span
              class="mt-3 inline-flex rounded-[var(--radius-pill)] px-2 py-1 text-[length:var(--font-size-caption)] font-bold"
              :class="metric.good ? 'bg-[var(--color-brand-tint)] text-[color:var(--color-brand-deep)]' : 'bg-red-50 text-red-500'"
            >
              {{ metric.badge }}
            </span>
          </Card>
        </section>

        <section class="mt-5 grid gap-4 lg:grid-cols-[1.25fr_0.9fr]">
          <Card variant="surface" radius="md" class="p-5">
            <div class="mb-4 flex items-center justify-between">
              <h2 class="font-extrabold text-[color:var(--color-text)]">최근 6개월 추이</h2>
              <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">칼로리 달성률 · 영양 균형 점수</p>
            </div>
            <div class="relative h-56 overflow-hidden rounded-[var(--radius-sm)] bg-gradient-to-b from-white to-[var(--color-bg)]">
              <div class="absolute inset-x-8 bottom-8 top-6 flex items-end justify-between">
                <span v-for="height in [42, 55, 64, 70, 75, 90]" :key="height" class="w-2 rounded-full bg-[var(--color-accent)]" :style="{ height: `${height}%` }" />
              </div>
              <div class="absolute inset-x-12 bottom-14 top-10 flex items-end justify-between">
                <span v-for="height in [58, 60, 66, 68, 72, 82]" :key="height" class="w-2 rounded-full bg-[var(--color-brand-deep)]" :style="{ height: `${height}%` }" />
              </div>
            </div>
          </Card>

          <Card variant="surface" radius="md" class="p-5">
            <h2 class="font-extrabold text-[color:var(--color-text)]">가장 많이 먹은 음식</h2>
            <div class="mt-5 space-y-3">
              <div v-for="(food, index) in foods" :key="food[0]" class="grid grid-cols-[24px_90px_1fr_40px] items-center gap-3 text-[length:var(--font-size-label)]">
                <span class="text-[color:var(--color-text-muted)]">{{ index + 1 }}</span>
                <span class="font-bold">{{ food[0] }}</span>
                <span class="h-2 rounded-full bg-[var(--color-bg-muted)]">
                  <span class="block h-2 rounded-full bg-[var(--color-brand-deep)]" :style="{ width: `${food[2]}%` }" />
                </span>
                <span class="text-right text-[color:var(--color-text-soft)]">{{ food[1] }}</span>
              </div>
            </div>
          </Card>
        </section>

        <section class="mt-5 grid gap-4 lg:grid-cols-2">
          <Card variant="surface" radius="md" class="p-5">
            <h2 class="font-extrabold text-[color:var(--color-text)]">영양소 비율</h2>
            <div class="mt-5 flex items-center gap-6">
              <div class="size-24 rounded-full border-[18px] border-[var(--color-brand)] border-b-[var(--color-accent)] border-l-[#e4b12a]" />
              <div class="text-[length:var(--font-size-label)]">
                <p>탄수 47%</p>
                <p>단백 29%</p>
                <p>지방 24%</p>
              </div>
            </div>
          </Card>
          <Card variant="surface" radius="md" class="p-5">
            <h2 class="font-extrabold text-[color:var(--color-text)]">식사 시간대</h2>
            <div class="mt-5 space-y-3">
              <div v-for="time in mealTimes" :key="time[0]" class="grid grid-cols-[46px_1fr_44px] items-center gap-3 text-[length:var(--font-size-label)]">
                <span class="text-[color:var(--color-text-muted)]">{{ time[0] }}</span>
                <span class="h-2 rounded-full bg-[var(--color-bg-muted)]">
                  <span class="block h-2 rounded-full bg-[var(--color-accent)]" :style="{ width: `${time[2]}%` }" />
                </span>
                <span class="text-right text-[color:var(--color-text-soft)]">{{ time[1] }}</span>
              </div>
            </div>
          </Card>
        </section>
      </section>
    </main>
  </div>
</template>
