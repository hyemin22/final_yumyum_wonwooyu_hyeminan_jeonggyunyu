import { http } from '@/shared/services/http'
import type {
  AvatarResponse,
  GoalPreview,
  GoalPreviewRequest,
  Me,
  PatchBodyBody,
  PatchMeBody,
  PutGoalBody,
} from '@/shared/types/api'
import type { RecipeListItem, RecipeListResponse } from '@/features/recipe/api'

export type SavedRecipeSort = 'recent' | 'popular' | 'shortest'
export type MyVideoStatus = 'processing' | 'review' | 'live' | 'failed'

export interface MyVideoListItem extends RecipeListItem {
  status: MyVideoStatus
}

export interface MyVideoListResponse {
  items: MyVideoListItem[]
  next_cursor: string | null
}

export interface RecipeImportRequest {
  source: 'youtube'
  source_url: string
}

export interface RecipeImportResponse {
  recipe_id: number
  status: MyVideoStatus
}

export interface RecipeImportStatusResponse {
  status: MyVideoStatus
  stage?: string | null
}

export interface SummaryNutritionMetric {
  grams: number | null
  actual_pct: number | null
  target_pct: number | null
}

export interface DailySummaryItem {
  date: string
  nutrition: SummaryNutrition
  balance_score: number | null
}

export interface MonthlyTrendItem {
  year: number
  month: number
  kcal_achievement_rate: number | null
  balance_score: number | null
}

export interface SummaryNutrition {
  kcal_total: number | null
  carb: SummaryNutritionMetric
  protein: SummaryNutritionMetric
  fat: SummaryNutritionMetric
}

export interface MonthlySummaryResponse {
  year: number
  month: number
  recorded_days: number
  total: SummaryNutrition
  average: SummaryNutrition
  balance_score: number | null
  calendar: DailySummaryItem[]
  six_month_trend: MonthlyTrendItem[]
}

export interface TopFoodItem {
  rank: number
  food_id: number | null
  name: string
  meal_count: number
}

export interface TopFoodsResponse {
  items: TopFoodItem[]
}

export interface MealTimeItem {
  slot: 'breakfast' | 'lunch' | 'dinner'
  average_time: string | null
  meal_count: number
}

export interface MealTimesResponse {
  items: MealTimeItem[]
}

export interface MeSummary {
  streak_days: number
  photo_count: number
  video_count: number
  saved_count: number
  story_count: number
}

export async function getMeSummary(): Promise<MeSummary> {
  const res = await http.get<MeSummary>('/me/summary')
  return res.data
}

export const meService = {
  getMe: () => http.get<Me>('/me').then((r) => r.data),

  patchMe: (body: PatchMeBody) => http.patch<Me>('/me', body).then((r) => r.data),

  /**
   * POST /me/avatar
   * 파일 파트명은 백엔드 @RequestParam("photo")와 반드시 일치해야 한다.
   */
  postAvatar: (file: File) => {
    const fd = new FormData()
    fd.append('photo', file)
    return http.post<AvatarResponse>('/me/avatar', fd).then((r) => r.data)
  },

  patchBody: (body: PatchBodyBody) => http.patch<Me>('/me/body', body).then((r) => r.data),

  postGoalPreview: (body: GoalPreviewRequest) =>
    http.post<GoalPreview>('/me/goal/preview', body).then((r) => r.data),

  putGoal: (body: PutGoalBody) => http.put<Me>('/me/goal', body).then((r) => r.data),

  postOnboardingComplete: () => http.post('/me/onboarding/complete').then(() => undefined),

  getSaved: (params: { sort?: SavedRecipeSort; cursor?: string } = {}) =>
    http.get<RecipeListResponse>('/me/saved', { params }).then((r) => r.data),

  getMyRecipes: (params: { sort?: SavedRecipeSort; cursor?: string } = {}) =>
    http.get<MyVideoListResponse>('/me/recipes', { params }).then((r) => r.data),

  /**
   * POST /my-recipes/import
   * YouTube URL import 시작. 중복 URL은 409(RECIPE_URL_DUPLICATE)로 내려올 수 있다.
   */
  startImport: (body: RecipeImportRequest) =>
    http.post<RecipeImportResponse>('/my-recipes/import', body).then((r) => r.data),

  /**
   * GET /my-recipes/{id}/status
   * 폴링용 상태 조회 API. stage는 처리 중일 때만 존재할 수 있으며, 완료/실패 시 null 또는 누락될 수 있다.
   */
  getImportStatus: (recipeId: number) =>
    http.get<RecipeImportStatusResponse>(`/my-recipes/${recipeId}/status`).then((r) => r.data),

  getMonthlySummary: (params: { year: number; month: number }) =>
    http.get<MonthlySummaryResponse>('/summaries/monthly', { params }).then((r) => r.data),

  getTopFoods: (params: { year: number; month: number }) =>
    http.get<TopFoodsResponse>('/stats/top-foods', { params }).then((r) => r.data),

  getMealTimes: (params: { year: number; month: number }) =>
    http.get<MealTimesResponse>('/stats/meal-times', { params }).then((r) => r.data),

  deleteMe: () => http.delete('/me').then(() => undefined),
}
