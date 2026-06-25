/**
 * Home 대시보드 실 배선 composable.
 *
 * - 끼니 목록(GET /meals?date=오늘) + 사용자 목표(GET /me)를 병렬 fetch.
 * - 취합한 데이터로 todayTotal(kcal·goalKcal·macros)을 조립.
 * - 최근 등록한 끼니(GET /me/photos?limit=7)·주간 추이는 독립 fetch로 실 배선.
 * - 일일 인사이트(GET /insights)는 끼니/목표 로딩과 독립 fetch(#34).
 * - 동기 composable: ref/computed를 setup() 동안 생성해 EffectScope에 귀속.
 *   fetch는 내부 load()로 분리하고 onMounted(load) 등록. (async useHome 패턴은
 *   onMounted 내 await 이후 currentInstance가 null이 돼 computed가 누수됨.)
 */
import { computed, onMounted, ref, watch } from 'vue'
import { getHomeMeals, getRecentMeals, getWeeklySummary, macroGoalGrams } from '@/features/home/api'
import type { WeeklyDay } from '@/features/home/api'
import { meService } from '@/features/me/api'
import type { MealListItem, DailyTotal, RecentMeal, HomeRecommendation } from '@/features/home/types'
import { recommendationService } from '@/features/recommend/api'
import { getInsights } from '@/shared/services/insights'
import { useCaptureStore } from '@/features/capture/store'
import type { MealSlot } from '@/features/capture/types'

const MAIN_SLOT_ORDER: readonly MealSlot[] = ['breakfast', 'lunch', 'dinner'] as const

/**
 * 오늘 날짜를 'YYYY-MM-DD' 형식으로 반환한다.
 * eaten_at은 tz-naive LocalDateTime(벽시계)이므로 백엔드가 로컬 날짜로 필터한다.
 * 로컬 날짜 질의가 의도된 동작 — UTC 변환 불필요.
 */
function todayDateStr(): string {
  const d = new Date()
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

/** 이번 주 월요일을 'YYYY-MM-DD' 형식으로 반환한다(주간 통계 week_start). */
function thisWeekMondayStr(): string {
  const d = new Date()
  const offset = d.getDay() === 0 ? -6 : 1 - d.getDay()
  d.setDate(d.getDate() + offset)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

export function useHome() {
  const today = ref(new Date())

  const headerLabel = computed(() =>
    new Intl.DateTimeFormat('ko-KR', {
      month: 'long',
      day: 'numeric',
      weekday: 'long',
    }).format(today.value),
  )

  const nowLabel = computed(() => {
    const h = String(today.value.getHours()).padStart(2, '0')
    const m = String(today.value.getMinutes()).padStart(2, '0')
    return `${h}:${m}`
  })

  const isLoading = ref(true)
  const error = ref<Error | null>(null)

  const todayTotal = ref<DailyTotal>({
    kcal: 0,
    goalKcal: 0,
    macros: [
      { key: 'carb', label: '탄수', value: 0, goal: 0 },
      { key: 'protein', label: '단백', value: 0, goal: 0 },
      { key: 'fat', label: '지방', value: 0, goal: 0 },
    ],
  })

  const meals = ref<MealListItem[]>([])

  // 주간 추이(이번 주 월~일, 7개 포인트) — 실 API 배선
  const weeklyTrend = ref<WeeklyDay[]>([])
  const weeklyTrendLoading = ref(false)
  const weeklyTrendError = ref(false)
  // 이번 주 집계: WeeklySummary.balance_score, total.kcal_total
  const weeklyScore = ref<number | null>(null)
  const weeklyKcalTotal = ref<number>(0)

  // 최근 등록한 끼니(최신 7끼) — 실 API 배선
  const recentMeals = ref<RecentMeal[]>([])
  const recentLoading = ref(false)
  const recentError = ref(false)

  // 일일 인사이트 — GET /insights (#34)
  const dailyInsight = ref<string | null>(null)
  const insightLoading = ref(false)
  const insightError = ref(false)
  const insightGeneratedAt = ref<string | null>(null)
  const dailyRecommendations = ref<HomeRecommendation[]>([])

  function reloadInsight() {
    insightLoading.value = true
    insightError.value = false
    getInsights()
      .then((res) => {
        dailyInsight.value = res.daily
        insightGeneratedAt.value = res.generated_at
      })
      .catch(() => {
        insightError.value = true
      })
      .finally(() => {
        insightLoading.value = false
      })
  }

  async function load() {
    isLoading.value = true
    error.value = null
    // 주간 추이는 독립 fetch — 실패해도 끼니/목표 로딩에 영향 없음.
    weeklyTrendLoading.value = true
    weeklyTrendError.value = false
    getWeeklySummary(thisWeekMondayStr())
      .then((res) => {
        weeklyTrend.value = res.days
        weeklyScore.value = res.balance_score
        weeklyKcalTotal.value = res.total.kcal_total
      })
      .catch(() => {
        weeklyTrendError.value = true
      })
      .finally(() => {
        weeklyTrendLoading.value = false
      })
    // 일일 인사이트는 독립 fetch — 실패해도 끼니/도넛 로딩에 영향 없음.
    reloadInsight()

    recommendationService
      .getRecommendations({ window: 'daily', limit: 2 })
      .then((res) => {
        dailyRecommendations.value = res.items.slice(0, 2)
      })
      .catch(() => {
        dailyRecommendations.value = []
      })

    // 최근 등록한 끼니도 독립 fetch — 실패해도 끼니/목표 로딩에 영향 없음.
    recentLoading.value = true
    recentError.value = false
    getRecentMeals(7)
      .then((res) => {
        recentMeals.value = res
      })
      .catch(() => {
        recentError.value = true
      })
      .finally(() => {
        recentLoading.value = false
      })

    try {
      const [fetchedMeals, me] = await Promise.all([
        getHomeMeals(todayDateStr()),
        meService.getMe(),
      ])

      meals.value = fetchedMeals

      const targetKcal = me.target_kcal ?? 0
      const carbPct = me.macro_carb_pct ?? 0
      const proteinPct = me.macro_protein_pct ?? 0
      const fatPct = me.macro_fat_pct ?? 0

      const totalKcal = fetchedMeals.reduce((sum, m) => sum + (m.nutrition.kcal ?? 0), 0)
      const totalCarb = fetchedMeals.reduce((sum, m) => sum + (m.nutrition.carbG ?? 0), 0)
      const totalProtein = fetchedMeals.reduce(
        (sum, m) => sum + (m.nutrition.proteinG ?? 0),
        0,
      )
      const totalFat = fetchedMeals.reduce((sum, m) => sum + (m.nutrition.fatG ?? 0), 0)

      todayTotal.value = {
        kcal: totalKcal,
        goalKcal: targetKcal,
        macros: [
          {
            key: 'carb',
            label: '탄수',
            value: Math.round(totalCarb),
            goal: macroGoalGrams(targetKcal, carbPct, 4),
          },
          {
            key: 'protein',
            label: '단백',
            value: Math.round(totalProtein),
            goal: macroGoalGrams(targetKcal, proteinPct, 4),
          },
          {
            key: 'fat',
            label: '지방',
            value: Math.round(totalFat),
            goal: macroGoalGrams(targetKcal, fatPct, 9),
          },
        ],
      }
    } catch (err) {
      error.value = err instanceof Error ? err : new Error(String(err))
    } finally {
      isLoading.value = false
    }
  }

  // 아직 기록되지 않은 첫 번째 주요 슬롯(아침→점심→저녁 순).
  // 모두 기록됐으면 null을 반환해 추천 카드를 숨기고 완료 메시지를 표시한다.
  const nextUnrecordedSlot = computed<MealSlot | null>(() => {
    const recorded = new Set(meals.value.map(m => m.slot))
    return MAIN_SLOT_ORDER.find(s => !recorded.has(s)) ?? null
  })

  onMounted(load)

  // 분석 완료 시 목록을 자동 갱신한다(이슈 #29 버그 #2).
  // GlobalAnalysisSnackbar가 done 전이를 감지해 tick을 올리면 이 watch가 반응해 load()를 재실행.
  const capture = useCaptureStore()
  watch(() => capture.analysisDoneTick, () => { void load() })

  return {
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
    load,
    nextUnrecordedSlot,
  }
}
