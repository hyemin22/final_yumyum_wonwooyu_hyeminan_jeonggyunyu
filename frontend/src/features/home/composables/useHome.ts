/**
 * Home 대시보드 실 배선 composable.
 *
 * - 끼니 목록(GET /meals?date=오늘) + 사용자 목표(GET /me)를 병렬 fetch.
 * - 취합한 데이터로 todayTotal(kcal·goalKcal·macros)을 조립.
 * - 아직 실 API 없는 영역(recent, dinnerSuggestion, weeklyTrend)은
 *   PENDING_AREAS 메타로 명시하고 mock 초기값을 그대로 유지.
 * - 반환 시그니처는 useHomeMock의 상위집합: 기존 7개 키 + isLoading·error·pendingAreas.
 */
import { computed, ref } from 'vue'
import { getHomeMeals, macroGoalGrams } from '@/features/home/api'
import { meService } from '@/features/me/api'
import type { Meal } from '@/features/capture/types'
import type { DailyTotal, RecentEntry, Recommendation } from '@/features/home/types'
import {
  MOCK_RECENT,
  MOCK_DINNER_SUGGESTION,
  MOCK_DINNER_SUGGESTION_WEB,
  PENDING_AREAS,
} from '@/features/home/types'

function todayDateStr(): string {
  const d = new Date()
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

function buildMockRecent(base: Date): RecentEntry[] {
  return MOCK_RECENT.map((e, i) => {
    const d = new Date(base)
    d.setDate(d.getDate() - Math.floor(i / 2) - 1)
    return { ...e, date: `${d.getMonth() + 1}/${d.getDate()}` }
  })
}

export async function useHome() {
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

  const meals = ref<Meal[]>([])

  // 준비중 영역: mock 초기값 유지
  const recent = computed<RecentEntry[]>(() => buildMockRecent(today.value))
  const dinnerSuggestion = ref<Recommendation>({ ...MOCK_DINNER_SUGGESTION })
  const dinnerSuggestionWeb = ref<Recommendation[]>(
    MOCK_DINNER_SUGGESTION_WEB.map((r) => ({ ...r })),
  )

  const pendingAreas = PENDING_AREAS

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
    const totalProtein = fetchedMeals.reduce((sum, m) => sum + (m.nutrition.proteinG ?? 0), 0)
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

  return {
    today,
    headerLabel,
    nowLabel,
    todayTotal,
    meals,
    recent,
    dinnerSuggestion,
    dinnerSuggestionWeb,
    isLoading,
    error,
    pendingAreas,
  }
}
