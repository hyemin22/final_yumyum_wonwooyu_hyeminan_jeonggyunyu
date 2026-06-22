<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { Card } from '@/shared/design-system'
import MyProfileTabs from '@/features/me/components/MyProfileTabs.vue'
import MyHubSidebar from '@/features/me/components/MyHubSidebar.vue'
import {
  meService,
  type MealTimeItem,
  type MonthlySummaryResponse,
  type TopFoodItem,
} from '@/features/me/api'
import { useMeStore } from '@/features/me/store'
import { createMySidebarStats } from '@/features/me/components/mySidebarStats'

const USE_DEV_MOCK = import.meta.env.DEV

const meStore = useMeStore()

const selectedMonth = ref(new Date(new Date().getFullYear(), new Date().getMonth(), 1))
const summary = ref<MonthlySummaryResponse | null>(null)
const topFoods = ref<TopFoodItem[]>([])
const mealTimes = ref<MealTimeItem[]>([])
const loading = ref(false)
const error = ref<string | null>(null)
const ready = ref(false)
const requestId = ref(0)

const sidebarStats = createMySidebarStats({ photos: 96, saved: 46, videos: 12, story: 24 })

const monthTitle = computed(() => {
  const value = selectedMonth.value
  return `${value.getFullYear()}년 ${value.getMonth() + 1}월`
})

const breadcrumb = computed(() => `마이 · ${monthTitle.value}`)
const recordedDays = computed(() => summary.value?.recorded_days ?? 0)
const isEmptyMonth = computed(() => recordedDays.value === 0)
const averageNutrition = computed(() => summary.value?.average?.nutrition ?? null)
const isInitialLoading = computed(() => loading.value && !summary.value)
const hasBlockingError = computed(() => !summary.value && !!error.value)
const mobileSubtitle = '32일 연속 기록'

function buildMockSummary(year: number, month: number): MonthlySummaryResponse {
  return {
    year,
    month,
    recorded_days: 18,
    total: {
      kcal: 25560,
      carb_g: 3006,
      protein_g: 1044,
      fat_g: 684,
    },
    average: {
      kcal: 1420,
      nutrition: {
        carb: { actual_g: 167, actual_pct: 47, target_g: 178, target_pct: 50 },
        protein: { actual_g: 58, actual_pct: 29, target_g: 60, target_pct: 30 },
        fat: { actual_g: 38, actual_pct: 24, target_g: 40, target_pct: 20 },
      },
    },
    balance_score: 81,
    calendar: [],
    six_month_trend: [
      { year, month: month - 5 <= 0 ? month + 7 : month - 5, kcal_achievement_rate: 42, balance_score: 58 },
      { year, month: month - 4 <= 0 ? month + 8 : month - 4, kcal_achievement_rate: 55, balance_score: 60 },
      { year, month: month - 3 <= 0 ? month + 9 : month - 3, kcal_achievement_rate: 64, balance_score: 66 },
      { year, month: month - 2 <= 0 ? month + 10 : month - 2, kcal_achievement_rate: 70, balance_score: 68 },
      { year, month: month - 1 <= 0 ? month + 11 : month - 1, kcal_achievement_rate: 75, balance_score: 72 },
      { year, month, kcal_achievement_rate: 90, balance_score: 81 },
    ],
  }
}

function buildMockTopFoods(): TopFoodItem[] {
  return [
    { rank: 1, food_id: 1, name: '닭가슴살', meal_count: 14 },
    { rank: 2, food_id: 2, name: '현미밥', meal_count: 12 },
    { rank: 3, food_id: 3, name: '계란', meal_count: 10 },
    { rank: 4, food_id: 4, name: '아메리카노', meal_count: 9 },
    { rank: 5, food_id: 5, name: '바나나', meal_count: 7 },
  ]
}

function buildMockMealTimes(): MealTimeItem[] {
  return [
    { slot: 'breakfast', average_time: '08:20', meal_count: 12 },
    { slot: 'lunch', average_time: '12:45', meal_count: 18 },
    { slot: 'dinner', average_time: '19:30', meal_count: 17 },
  ]
}

function applyMockData(year: number, month: number) {
  summary.value = buildMockSummary(year, month)
  topFoods.value = buildMockTopFoods()
  mealTimes.value = buildMockMealTimes()
  error.value = null
}

const averageCards = computed(() => {
  const avg = summary.value?.average
  return [
    {
      key: 'kcal',
      label: '평균 칼로리',
      value: avg?.kcal ?? null,
      unit: 'kcal',
      state: getTargetState(avg?.kcal, meStore.targetKcal ?? 1720),
    },
    {
      key: 'carb',
      label: '탄수화물 평균',
      value: avg?.nutrition?.carb.actual_g ?? null,
      unit: 'g',
      state: getTargetState(avg?.nutrition?.carb.actual_pct, avg?.nutrition?.carb.target_pct),
    },
    {
      key: 'protein',
      label: '단백질 평균',
      value: avg?.nutrition?.protein.actual_g ?? null,
      unit: 'g',
      state: getTargetState(
        avg?.nutrition?.protein.actual_pct,
        avg?.nutrition?.protein.target_pct,
      ),
    },
    {
      key: 'fat',
      label: '지방 평균',
      value: avg?.nutrition?.fat.actual_g ?? null,
      unit: 'g',
      state: getTargetState(avg?.nutrition?.fat.actual_pct, avg?.nutrition?.fat.target_pct),
    },
  ]
})

const macroStats = computed(() => {
  if (!averageNutrition.value) return []

  return [
    {
      key: 'carb',
      label: '탄수',
      color: '#67ad43',
      pct: averageNutrition.value.carb.actual_pct ?? 0,
      grams: averageNutrition.value.carb.actual_g,
    },
    {
      key: 'protein',
      label: '단백',
      color: '#f28a22',
      pct: averageNutrition.value.protein.actual_pct ?? 0,
      grams: averageNutrition.value.protein.actual_g,
    },
    {
      key: 'fat',
      label: '지방',
      color: '#d8a32d',
      pct: averageNutrition.value.fat.actual_pct ?? 0,
      grams: averageNutrition.value.fat.actual_g,
    },
  ]
})

const macroGradient = computed(() => {
  if (macroStats.value.length === 0) return ''
  const [carb, protein, fat] = macroStats.value
  if (!carb || !protein || !fat) return ''
  const secondStop = carb.pct + protein.pct
  return `conic-gradient(${carb.color} 0 ${carb.pct}%, ${protein.color} ${carb.pct}% ${secondStop}%, ${fat.color} ${secondStop}% 100%)`
})

const mealTimeRows = computed(() => {
  const rows = mealTimes.value.map((item) => {
    const minutes = item.average_time ? timeToMinutes(item.average_time) : null
    return {
      ...item,
      label: slotLabel(item.slot),
      width: minutes === null ? 0 : timeBarWidth(minutes),
    }
  })

  return rows.length > 0
    ? rows
    : [
        { slot: 'breakfast' as const, label: '아침', average_time: null, meal_count: 0, width: 0 },
        { slot: 'lunch' as const, label: '점심', average_time: null, meal_count: 0, width: 0 },
        { slot: 'dinner' as const, label: '저녁', average_time: null, meal_count: 0, width: 0 },
      ]
})

const chartSeries = computed(() => {
  const items = summary.value?.six_month_trend ?? []
  const width = 520
  const height = 220
  const paddingX = 24
  const paddingY = 20
  const min = 0
  const max = 100
  const range = max - min
  const stepX = items.length > 1 ? (width - paddingX * 2) / (items.length - 1) : 0

  const yFor = (value: number) =>
    height - paddingY - ((value - min) / range) * (height - paddingY * 2)

  const pointsFor = (key: 'kcal_achievement_rate' | 'balance_score') =>
    items
      .map((item, index) => {
        const value = item[key]
        if (value == null) return null
        return {
          x: paddingX + index * stepX,
          y: yFor(value),
          value,
        }
      })
      .filter((point): point is { x: number; y: number; value: number } => point !== null)

  const kcalPoints = pointsFor('kcal_achievement_rate')
  const scorePoints = pointsFor('balance_score')

  return {
    width,
    height,
    items,
    kcalPoints,
    scorePoints,
    kcalPolyline: kcalPoints.map((point) => `${point.x},${point.y}`).join(' '),
    scorePolyline: scorePoints.map((point) => `${point.x},${point.y}`).join(' '),
    hasData: kcalPoints.length > 0 || scorePoints.length > 0,
    gridLines: [0, 25, 50, 75, 100].map((value) => yFor(value)),
  }
})

async function loadDashboard() {
  const year = selectedMonth.value.getFullYear()
  const month = selectedMonth.value.getMonth() + 1
  const currentRequestId = ++requestId.value

  loading.value = true
  error.value = null

  try {
    const summaryRes = await meService.getMonthlySummary({ year, month })
    if (currentRequestId !== requestId.value) return

    summary.value = summaryRes
    loading.value = false

    const [topFoodsRes, mealTimesRes] = await Promise.allSettled([
      meService.getTopFoods({ year, month }),
      meService.getMealTimes({ year, month }),
    ])

    if (currentRequestId !== requestId.value) return

    topFoods.value =
      topFoodsRes.status === 'fulfilled' && topFoodsRes.value.items.length > 0
        ? topFoodsRes.value.items
        : USE_DEV_MOCK
          ? buildMockTopFoods()
          : []

    mealTimes.value =
      mealTimesRes.status === 'fulfilled' && mealTimesRes.value.items.length > 0
        ? mealTimesRes.value.items
        : USE_DEV_MOCK
          ? buildMockMealTimes()
          : []

    if (
      USE_DEV_MOCK &&
      summary.value &&
      (summary.value.recorded_days === 0 ||
        !summary.value.average ||
        !summary.value.average.nutrition ||
        summary.value.six_month_trend.length === 0)
    ) {
      summary.value = buildMockSummary(year, month)
    }
  } catch {
    if (currentRequestId !== requestId.value) return

    if (USE_DEV_MOCK) {
      applyMockData(year, month)
      loading.value = false
      return
    }

    error.value = '월간 통계를 불러오지 못했습니다.'
    summary.value = null
    topFoods.value = []
    mealTimes.value = []
    loading.value = false
  }
}

function moveMonth(delta: number) {
  selectedMonth.value = new Date(
    selectedMonth.value.getFullYear(),
    selectedMonth.value.getMonth() + delta,
    1,
  )
}

function retry() {
  void loadDashboard()
}

onMounted(async () => {
  if (!meStore.hydrated) {
    try {
      await meStore.hydrate()
    } catch {
      // Let dashboard continue with fallback values.
    }
  }

  ready.value = true
  void loadDashboard()
})

watch(
  () => `${selectedMonth.value.getFullYear()}-${selectedMonth.value.getMonth()}`,
  () => {
    if (!ready.value) return
    void loadDashboard()
  },
)

function getTargetState(actual: number | null | undefined, target: number | null | undefined) {
  if (actual == null || target == null || target === 0) {
    return { label: '데이터 없음', tone: 'muted' as const }
  }

  const ratio = actual / target
  if (ratio < 0.9) return { label: `부족 ${Math.round((1 - ratio) * 100)}%`, tone: 'low' as const }
  if (ratio > 1.1) return { label: `초과 +${Math.round((ratio - 1) * 100)}%`, tone: 'high' as const }
  return { label: `적정 ${Math.round(ratio * 100)}%`, tone: 'good' as const }
}

function toneClass(tone: 'good' | 'low' | 'high' | 'muted') {
  if (tone === 'good') return 'bg-[#e5f3c5] text-[#567b1d]'
  if (tone === 'low') return 'bg-[#ffe1de] text-[#d94938]'
  if (tone === 'high') return 'bg-[#ffe8d5] text-[#ef7c1d]'
  return 'bg-[var(--color-bg-muted)] text-[color:var(--color-text-muted)]'
}

function slotLabel(slot: MealTimeItem['slot']) {
  if (slot === 'breakfast') return '아침'
  if (slot === 'lunch') return '점심'
  return '저녁'
}

function timeToMinutes(value: string) {
  const [hour = 0, minute = 0] = value.split(':').map(Number)
  return hour * 60 + minute
}

function timeBarWidth(minutes: number) {
  const start = 6 * 60
  const end = 22 * 60
  const clamped = Math.min(Math.max(minutes, start), end)
  return 15 + ((clamped - start) / (end - start)) * 85
}

function formatNumber(value: number | null | undefined) {
  return value == null ? '--' : value.toLocaleString('ko-KR')
}

function monthShortLabel(_year: number, month: number) {
  return `${month}월`
}
</script>

<template>
  <div class="bg-[var(--color-bg)]">
    <main class="px-5 pt-6 md:px-8 md:py-8">
      <div class="md:hidden">
        <MyProfileTabs active="stats" :subtitle="mobileSubtitle" />
      </div>

      <div class="mx-auto md:grid md:max-w-screen-xl md:grid-cols-[260px_minmax(0,1fr)] md:gap-6">
        <MyHubSidebar active="stats" :stats="sidebarStats" class="hidden md:flex" />

        <section class="flex flex-col gap-4">
          <header class="space-y-2 md:space-y-1">
            <p class="hidden text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)] md:block">
              {{ breadcrumb }}
            </p>
            <div class="flex items-center gap-3">
              <button
                type="button"
                aria-label="이전 달"
                class="grid h-10 w-10 place-items-center rounded-[var(--radius-md)] border border-[var(--color-border)] bg-white text-[color:var(--color-text-soft)]"
                @click="moveMonth(-1)"
              >
                ←
              </button>
              <div>
                <h1 class="text-[length:var(--font-size-display)] font-extrabold text-[color:var(--color-text)] md:text-[40px]">
                  {{ monthTitle }}
                </h1>
                <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
                  월간 통계 · 6개월 추이
                </p>
              </div>
              <button
                type="button"
                aria-label="다음 달"
                class="grid h-10 w-10 place-items-center rounded-[var(--radius-md)] border border-[var(--color-border)] bg-white text-[color:var(--color-text-soft)]"
                @click="moveMonth(1)"
              >
                →
              </button>
            </div>
          </header>

          <Card
            v-if="isInitialLoading"
            variant="surface"
            radius="lg"
            class="flex min-h-[240px] items-center justify-center p-6 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
          >
            월간 통계를 불러오는 중...
          </Card>

          <Card
            v-else-if="hasBlockingError"
            variant="surface"
            radius="lg"
            class="flex min-h-[240px] flex-col items-center justify-center gap-4 p-6 text-center"
          >
            <p class="text-[length:var(--font-size-body)] font-semibold text-[color:var(--color-text)]">
              {{ error }}
            </p>
            <button
              type="button"
              class="rounded-full bg-[var(--color-brand)] px-5 py-2 text-sm font-semibold text-white"
              @click="retry"
            >
              다시 시도
            </button>
          </Card>

          <template v-else-if="summary">
            <Card
              variant="surface"
              radius="lg"
              class="border border-[#f08d2d] bg-[#fff3e7] p-5 md:p-6"
            >
              <div class="flex items-center gap-2 text-sm font-semibold text-[#ef7c1d]">
                <span>AI 코치</span>
                <span>월간 인사이트</span>
              </div>
              <div class="mt-4 grid gap-3 md:grid-cols-2">
                <div class="rounded-[var(--radius-md)] bg-white p-4">
                  <p class="text-sm font-semibold text-[#ef7c1d]">현재 상태</p>
                  <p class="mt-2 text-sm leading-6 text-[color:var(--color-text)]">
                    월간 AI 인사이트 API가 아직 없어 통계 데이터를 먼저 연결했습니다.
                  </p>
                </div>
                <div class="rounded-[var(--radius-md)] bg-white p-4">
                  <p class="text-sm font-semibold text-[#ef7c1d]">개발용 안내</p>
                  <p class="mt-2 text-sm leading-6 text-[color:var(--color-text)]">
                    개발 환경에서는 응답이 비어 있거나 일부 API가 실패해도 mock 데이터로 화면이 유지됩니다.
                  </p>
                </div>
              </div>
            </Card>

            <div class="grid gap-3 md:grid-cols-4">
              <Card
                v-for="card in averageCards"
                :key="card.key"
                variant="surface"
                radius="lg"
                class="p-5"
              >
                <p class="text-sm text-[color:var(--color-text-muted)]">{{ card.label }}</p>
                <div class="mt-3 flex items-end gap-1">
                  <span class="text-[38px] font-extrabold leading-none text-[color:var(--color-text)]">
                    {{ formatNumber(card.value) }}
                  </span>
                  <span class="pb-1 text-sm text-[color:var(--color-text-soft)]">{{ card.unit }}</span>
                </div>
                <span
                  class="mt-3 inline-flex rounded-full px-2.5 py-1 text-xs font-semibold"
                  :class="toneClass(card.state.tone)"
                >
                  {{ card.state.label }}
                </span>
              </Card>
            </div>

            <div class="grid gap-4 xl:grid-cols-[minmax(0,1.35fr)_360px]">
              <Card variant="surface" radius="lg" class="p-5 md:p-6">
                <div class="flex items-center justify-between gap-3">
                  <h2 class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
                    최근 6개월 추이
                  </h2>
                  <div class="flex items-center gap-4 text-xs text-[color:var(--color-text-muted)]">
                    <span class="inline-flex items-center gap-1.5">
                      <span class="h-0.5 w-4 bg-[#ef7c1d]" />
                      칼로리 달성률
                    </span>
                    <span class="inline-flex items-center gap-1.5">
                      <span class="h-0.5 w-4 bg-[#4d8c61]" />
                      영양 균형 점수
                    </span>
                  </div>
                </div>

                <div v-if="chartSeries.hasData" class="mt-4">
                  <svg
                    class="h-auto w-full"
                    :viewBox="`0 0 ${chartSeries.width} ${chartSeries.height}`"
                    role="img"
                    aria-label="6개월 추이 꺾은선 그래프"
                  >
                    <line
                      v-for="line in chartSeries.gridLines"
                      :key="line"
                      x1="24"
                      :x2="chartSeries.width - 24"
                      :y1="line"
                      :y2="line"
                      stroke="#ece7dc"
                      stroke-dasharray="4 4"
                    />
                    <polyline
                      v-if="chartSeries.kcalPolyline"
                      :points="chartSeries.kcalPolyline"
                      fill="none"
                      stroke="#ef7c1d"
                      stroke-width="3"
                      stroke-linecap="round"
                      stroke-linejoin="round"
                    />
                    <polyline
                      v-if="chartSeries.scorePolyline"
                      :points="chartSeries.scorePolyline"
                      fill="none"
                      stroke="#4d8c61"
                      stroke-width="3"
                      stroke-linecap="round"
                      stroke-linejoin="round"
                    />
                    <g v-for="point in chartSeries.kcalPoints" :key="`k-${point.x}`">
                      <circle :cx="point.x" :cy="point.y" r="4" fill="#ef7c1d" />
                      <text
                        :x="point.x"
                        :y="point.y - 10"
                        text-anchor="middle"
                        font-size="12"
                        fill="#ef7c1d"
                        font-weight="700"
                      >
                        {{ point.value }}
                      </text>
                    </g>
                    <g v-for="point in chartSeries.scorePoints" :key="`s-${point.x}`">
                      <circle :cx="point.x" :cy="point.y" r="4" fill="#4d8c61" />
                    </g>
                    <g v-for="(item, index) in chartSeries.items" :key="`${item.year}-${item.month}`">
                      <text
                        :x="24 + (chartSeries.items.length > 1 ? ((chartSeries.width - 48) / (chartSeries.items.length - 1)) * index : 0)"
                        :y="chartSeries.height - 2"
                        text-anchor="middle"
                        font-size="12"
                        fill="#8d8b83"
                      >
                        {{ monthShortLabel(item.year, item.month) }}
                      </text>
                    </g>
                  </svg>
                </div>
                <p
                  v-else
                  class="mt-6 rounded-[var(--radius-md)] bg-[var(--color-bg-muted)] px-4 py-10 text-center text-sm text-[color:var(--color-text-muted)]"
                >
                  6개월 추이를 표시할 기록이 아직 없어요.
                </p>
              </Card>

              <Card variant="surface" radius="lg" class="p-5 md:p-6">
                <h2 class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
                  가장 많이 먹은 음식
                </h2>
                <div
                  v-if="topFoods.length === 0"
                  class="mt-6 rounded-[var(--radius-md)] bg-[var(--color-bg-muted)] px-4 py-10 text-center text-sm text-[color:var(--color-text-muted)]"
                >
                  기록된 음식이 아직 없어요.
                </div>
                <ol v-else class="mt-4 space-y-4">
                  <li
                    v-for="item in topFoods"
                    :key="item.rank"
                    class="grid grid-cols-[24px_minmax(0,1fr)_44%_48px] items-center gap-3"
                  >
                    <span class="text-sm text-[color:var(--color-text-muted)]">{{ item.rank }}</span>
                    <span class="truncate text-sm font-semibold text-[color:var(--color-text)]">
                      {{ item.name }}
                    </span>
                    <span class="h-2 rounded-full bg-[#ececec]">
                      <span
                        class="block h-full rounded-full bg-[#67ad43]"
                        :style="{ width: `${(item.meal_count / Math.max(topFoods[0]?.meal_count ?? 1, 1)) * 100}%` }"
                      />
                    </span>
                    <span class="text-right text-sm text-[color:var(--color-text-soft)]">
                      {{ item.meal_count }}회
                    </span>
                  </li>
                </ol>
              </Card>
            </div>

            <div class="grid gap-4 xl:grid-cols-2">
              <Card variant="surface" radius="lg" class="p-5 md:p-6">
                <h2 class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
                  영양소 비율
                </h2>

                <div
                  v-if="isEmptyMonth || !averageNutrition"
                  class="mt-6 rounded-[var(--radius-md)] bg-[var(--color-bg-muted)] px-4 py-10 text-center text-sm text-[color:var(--color-text-muted)]"
                >
                  영양 비율을 계산할 기록이 아직 없어요.
                </div>

                <div v-else class="mt-6 flex flex-col gap-5 sm:flex-row sm:items-center">
                  <div
                    class="mx-auto grid h-32 w-32 place-items-center rounded-full"
                    :style="{ background: macroGradient }"
                  >
                    <div class="grid h-20 w-20 place-items-center rounded-full bg-white text-sm font-semibold text-[color:var(--color-text-soft)]">
                      평균
                    </div>
                  </div>

                  <div class="flex-1 space-y-3">
                    <div
                      v-for="legend in macroStats"
                      :key="legend.key"
                      class="flex items-center justify-between gap-4"
                    >
                      <div class="inline-flex items-center gap-2 text-sm font-semibold text-[color:var(--color-text)]">
                        <span class="h-3 w-3 rounded-[2px]" :style="{ backgroundColor: legend.color }" />
                        {{ legend.label }}
                      </div>
                      <div class="text-sm text-[color:var(--color-text-soft)]">
                        {{ `${legend.pct}% · ${formatNumber(legend.grams)}g` }}
                      </div>
                    </div>
                  </div>
                </div>
              </Card>

              <Card variant="surface" radius="lg" class="p-5 md:p-6">
                <h2 class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
                  식사 시간대
                </h2>
                <div class="mt-6 space-y-5">
                  <div
                    v-for="item in mealTimeRows"
                    :key="item.slot"
                    class="grid grid-cols-[36px_minmax(0,1fr)_56px] items-center gap-3"
                  >
                    <span class="text-sm text-[color:var(--color-text-muted)]">{{ item.label }}</span>
                    <div class="h-2 rounded-full bg-[#ececec]">
                      <span
                        class="block h-full rounded-full bg-[#f28a22]"
                        :style="{ width: `${item.width}%` }"
                      />
                    </div>
                    <span class="text-right text-sm text-[color:var(--color-text-soft)]">
                      {{ item.average_time ?? '--' }}
                    </span>
                  </div>
                </div>
              </Card>
            </div>

            <Card
              v-if="isEmptyMonth"
              variant="surface"
              radius="lg"
              class="p-5 text-sm text-[color:var(--color-text-muted)]"
            >
              아직 이번 달에 기록된 식사가 없어서 평균, 상위 음식, 식사 시간대가 비어 있어요.
            </Card>
          </template>
        </section>
      </div>
    </main>
  </div>
</template>
