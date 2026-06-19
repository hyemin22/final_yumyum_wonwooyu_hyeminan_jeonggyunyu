import { http, isApiError } from '@/shared/services/http'
import {
  recipeService,
  type RecipeListItem,
  type RecipeListResponse,
} from '@/features/recipe/api'

export interface NutritionSignal {
  name: string
  status: 'low' | 'balanced'
  percent?: number
}

export interface RecommendationInsight {
  headline: string
  description: string
  nutrients: NutritionSignal[]
}

export interface RecommendationListResponse {
  items: RecipeListItem[]
  next_cursor: string | null
}

export interface RecommendationParams {
  exclude?: number[]
  cursor?: string
  limit?: number
}

const fallbackInsight: RecommendationInsight = {
  headline: '단백질과 식이섬유를 채워보세요',
  description: '오늘 기록은 탄수화물에 비해 단백질과 식이섬유가 조금 부족해요.',
  nutrients: [
    { name: '단백질', status: 'low', percent: 62 },
    { name: '식이섬유', status: 'low', percent: 78 },
    { name: '오메가-3', status: 'low', percent: 40 },
    { name: '비타민D', status: 'balanced', percent: 110 },
  ],
}

function canUseDevelopmentFallback(error: unknown) {
  return import.meta.env.DEV && isApiError(error) && error.status === 404
}

async function getFallbackRecommendations(
  params: RecommendationParams,
): Promise<RecipeListResponse> {
  // 추천 API가 준비되기 전에는 실제 공개 레시피를 사용해 상세 이동까지 유효하게 유지한다.
  const response = await recipeService.getRecipes({ limit: 20 })
  const excluded = new Set(params.exclude ?? [])
  const available = response.items.filter((recipe) => !excluded.has(recipe.id))
  return {
    items: available.slice(0, params.limit ?? 8),
    next_cursor: response.next_cursor,
  }
}

export const recommendationService = {
  getRecommendations: async (params: RecommendationParams = {}) => {
    try {
      const response = await http.get<RecommendationListResponse>('/recommendations', {
        params: {
          exclude: params.exclude?.length ? params.exclude.join(',') : undefined,
          cursor: params.cursor,
          limit: params.limit,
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
