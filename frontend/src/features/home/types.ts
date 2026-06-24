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

/** 홈 "최근 등록한 끼니" 카드용 — GET /me/photos 응답(최신순)에서 추린 경량 뷰 모델 */
export interface RecentMeal {
  id: number
  /** 끼니 라벨(아침/점심/저녁/간식/기타). custom은 slot_label을 따른다. */
  slotLabelKo: string
  photoUrl: string | null
  kcal: number | null
  /** 'M/D' */
  dateLabel: string
  /** 'HH:MM' */
  timeLabel: string
}

export interface Recommendation {
  name: string
  meta: string
}

// ── 준비중 영역 목록 ─────────────────────────────────────────────────────────────
/** 아직 실 API가 연결되지 않은 홈 대시보드 영역 식별자 */
export const PENDING_AREAS = ['dinnerSuggestion'] as const
export type PendingArea = (typeof PENDING_AREAS)[number]

// ── Mock 초기값 상수 ────────────────────────────────────────────────────────────
export const MOCK_DINNER_SUGGESTION: Recommendation = {
  name: '닭가슴살 데리야끼 덮밥',
  meta: '4:32 · 480kcal · 단백 ↑',
}

export const MOCK_DINNER_SUGGESTION_WEB: Recommendation[] = [
  { name: '닭가슴살 데리야끼 덮밥', meta: '4:32 · 480kcal · 단백 ↑' },
  { name: '두부 스테이크', meta: '6:12 · 310kcal · 단백 ↑' },
]
