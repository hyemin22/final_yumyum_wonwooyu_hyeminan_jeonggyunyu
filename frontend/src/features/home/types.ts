/**
 * Home 도메인 공유 타입.
 * useHome / 홈 컴포넌트들이 공통으로 참조한다.
 */
import type { Meal } from '@/features/capture/types'
import type { RecipeListItem } from '@/features/recipe/api'

export type { Meal }
export type { RecipeListItem as HomeRecommendation }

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
