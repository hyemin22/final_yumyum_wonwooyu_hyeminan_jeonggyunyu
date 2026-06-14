import { http } from '@/shared/services/http'
import type { Me, GoalPreview, PatchMeBody, PatchBodyBody, GoalPreviewRequest, PutGoalBody } from '@/shared/types/api'
import type { RecipeListResponse } from '@/features/recipe/api'

/** GET /me/saved 정렬 — 피드(latest)와 달리 기본값이 recent (API_RECIPE_SPEC §14) */
export type SavedRecipeSort = 'recent' | 'popular' | 'shortest'

export const meService = {
  getMe: () => http.get<Me>('/me').then((r) => r.data),

  patchMe: (body: PatchMeBody) => http.patch<Me>('/me', body).then((r) => r.data),

  patchBody: (body: PatchBodyBody) => http.patch<Me>('/me/body', body).then((r) => r.data),

  postGoalPreview: (body: GoalPreviewRequest) =>
    http.post<GoalPreview>('/me/goal/preview', body).then((r) => r.data),

  putGoal: (body: PutGoalBody) => http.put<Me>('/me/goal', body).then((r) => r.data),

  // 백엔드가 204 No Content를 반환 — body 없음
  postOnboardingComplete: () =>
    http.post('/me/onboarding/complete').then(() => undefined),

  getSaved: (params: { sort?: SavedRecipeSort; cursor?: string } = {}) =>
    http.get<RecipeListResponse>('/me/saved', { params }).then((r) => r.data),
}
