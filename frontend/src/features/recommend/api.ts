import { http, isApiError } from '@/shared/services/http'
import {
  recipeService,
  type RecipeDifficulty,
  type RecipeListItem,
  type RecipeListResponse,
} from '@/features/recipe/api'

export interface RecommendationInsight {
  keywords: string[]
  insight: string
  generated_at: string
}

export interface RecommendationListResponse {
  items: RecipeListItem[]
  next_cursor: string | null
}

export interface RecommendationParams {
  cursor?: string
  max_minutes?: number
  difficulty?: RecipeDifficulty
}

const fallbackInsight: RecommendationInsight = {
  keywords: [],
  insight: '최근 식단을 분석하고 있어요.',
  generated_at: '',
}

function canUseDevelopmentFallback(error: unknown) {
  return import.meta.env.DEV && isApiError(error) && error.status === 404
}

async function getFallbackRecommendations(
  params: RecommendationParams,
): Promise<RecipeListResponse> {
  // 추천 API가 준비되기 전에는 실제 공개 레시피를 사용해 상세 이동까지 유효하게 유지한다.
  const response = await recipeService.getRecipes({ cursor: params.cursor, limit: 20 })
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
          max_minutes: params.max_minutes,
          difficulty: params.difficulty,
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
