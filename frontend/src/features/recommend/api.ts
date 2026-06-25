import { http, isApiError } from '@/shared/services/http'
import {
  recipeService,
  type RecipeDifficulty,
  type RecipeListItem,
  type RecipeListResponse,
  type RecipeSort,
} from '@/features/recipe/api'

export interface NutritionBalanceItem {
  label: string
  percent: number
  status: string
}

export interface RecommendationInsight {
  keywords: string[]
  insight: string
  balance: NutritionBalanceItem[]
  generated_at: string
}

export interface RecommendationListResponse {
  items: RecipeListItem[]
  next_cursor: string | null
}

export interface RecommendationParams {
  cursor?: string
  limit?: number
  max_minutes?: number
  difficulty?: RecipeDifficulty
  sort?: RecipeSort
  // weekly(기본)=최근 7일 평균, daily=오늘 1일 기준. 추천 페이지는 미지정(weekly), 홈은 daily로 호출.
  window?: 'daily' | 'weekly'
}

// DEV 404 안전망. 실 BE(`/recommendations/keywords`)는 실재하나 `balance` 미반환 →
// 프로토타입(captures/recommend-web.png) 수치로 보강. 실 응답에 balance 없으면 카드는 graceful 숨김.
const fallbackInsight: RecommendationInsight = {
  keywords: ['고단백', '연어', '두부요리', '15분 요리', '한식', '저칼로리'],
  insight: '지난 7일을 보니, 단백질이 18% 부족하고 오메가-3 섭취도 적네요.',
  balance: [
    { label: '단백질', percent: 62, status: '부족' },
    { label: '식이섬유', percent: 78, status: '보통' },
    { label: '오메가-3', percent: 40, status: '부족' },
    { label: '비타민D', percent: 110, status: '충분' },
  ],
  generated_at: '',
}

function canUseDevelopmentFallback(error: unknown) {
  return import.meta.env.DEV && isApiError(error) && error.status === 404
}

async function getFallbackRecommendations(
  params: RecommendationParams,
): Promise<RecipeListResponse> {
  // 추천 API가 준비되기 전에는 실제 공개 레시피를 사용해 상세 이동까지 유효하게 유지한다.
  const response = await recipeService.getRecipes({
    cursor: params.cursor,
    sort: params.sort,
    limit: params.limit ?? 20,
  })
  const available = response.items.filter((recipe) => {
    const matchesMinutes =
      params.max_minutes === undefined ||
      (recipe.cook_minutes !== null && recipe.cook_minutes <= params.max_minutes)
    const matchesDifficulty =
      params.difficulty === undefined || recipe.difficulty === params.difficulty
    return matchesMinutes && matchesDifficulty
  })
  return {
    items: available,
    next_cursor: response.next_cursor,
  }
}

export const recommendationService = {
  getRecommendations: async (params: RecommendationParams = {}) => {
    try {
      const response = await http.get<RecommendationListResponse>('/recommendations', {
        params: {
          cursor: params.cursor,
          limit: params.limit,
          max_minutes: params.max_minutes,
          difficulty: params.difficulty,
          sort: params.sort,
          window: params.window,
        },
      })
      return response.data
    } catch (error) {
      if (canUseDevelopmentFallback(error)) return getFallbackRecommendations(params)
      throw error
    }
  },

  getInsight: async () => {
    try {
      const response = await http.get<RecommendationInsight>('/recommendations/keywords')
      return response.data
    } catch (error) {
      if (canUseDevelopmentFallback(error)) return fallbackInsight
      throw error
    }
  },
}
