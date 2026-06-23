/**
 * Home 도메인 공유 타입 및 mock 상수.
 * useHome / HomePage / 테스트가 공통으로 참조한다.
 */
import type { Meal } from '@/features/capture/types'

export type { Meal }

/** 끼니 목록 카드용 — Meal + 대표 음식명(food_names, 삽입순, 없으면 []) */
export interface MealListItem extends Meal {
  foodNames: string[]
}

export interface Macro {
  key: string
  label: string
  value: number
  goal: number
}

export interface DailyTotal {
  kcal: number
  goalKcal: number
  macros: Macro[]
}

export interface RecentEntry {
  kcal: number
  name: string
  date: string
}

export interface Recommendation {
  name: string
  meta: string
}

// ── 준비중 영역 목록 ─────────────────────────────────────────────────────────────
/** 아직 실 API가 연결되지 않은 홈 대시보드 영역 식별자 */
export const PENDING_AREAS = ['recent', 'dinnerSuggestion', 'weeklyTrend'] as const
export type PendingArea = (typeof PENDING_AREAS)[number]

// ── Mock 초기값 상수 ────────────────────────────────────────────────────────────
/** 아직 실 API 없는 영역의 플레이스홀더 — 커밋 3에서 실 데이터로 교체 예정 */
export const MOCK_RECENT: RecentEntry[] = [
  { kcal: 320, name: '아보카도 토스트', date: '' },
  { kcal: 540, name: '연어 포케 보울', date: '' },
  { kcal: 480, name: '닭가슴살 덮밥', date: '' },
  { kcal: 310, name: '두부 스테이크', date: '' },
  { kcal: 420, name: '에그 인 헬', date: '' },
  { kcal: 610, name: '토마토 파스타', date: '' },
]

export const MOCK_DINNER_SUGGESTION: Recommendation = {
  name: '닭가슴살 데리야끼 덮밥',
  meta: '4:32 · 480kcal · 단백 ↑',
}

export const MOCK_DINNER_SUGGESTION_WEB: Recommendation[] = [
  { name: '닭가슴살 데리야끼 덮밥', meta: '4:32 · 480kcal · 단백 ↑' },
  { name: '두부 스테이크', meta: '6:12 · 310kcal · 단백 ↑' },
]
