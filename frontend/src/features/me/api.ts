import { http } from '@/shared/services/http'
import type { Me, GoalPreview, PatchMeBody, PatchBodyBody, GoalPreviewRequest, PutGoalBody, AvatarResponse } from '@/shared/types/api'
import type { RecipeListItem, RecipeListResponse } from '@/features/recipe/api'

/** GET /me/saved 정렬 — 피드(latest)와 달리 기본값이 recent (API_RECIPE_SPEC §14) */
export type SavedRecipeSort = 'recent' | 'popular' | 'shortest'

/** 내 영상(import) 상태 — RECIPE.status에 영속 (API.md §8) */
export type MyVideoStatus = 'processing' | 'review' | 'live' | 'failed'

/** GET /me/recipes 항목 — 레시피 목록 항목에 import status를 더한 형태 */
export interface MyVideoListItem extends RecipeListItem {
  status: MyVideoStatus
}

export interface MyVideoListResponse {
  items: MyVideoListItem[]
  next_cursor: string | null
}

/** POST /my-recipes/import 요청 — 현재 source는 youtube만 지원 (API.md §8) */
export interface RecipeImportRequest {
  source: 'youtube'
  source_url: string
}

/** POST /my-recipes/import 즉시 반환 — recipe_id + 초기 status(processing) */
export interface RecipeImportResponse {
  recipe_id: number
  status: MyVideoStatus
}

/**
 * GET /my-recipes/{id}/status 폴링 응답.
 * stage(transcript/ai)는 처리 중에만 존재하는 휘발성 진행 단계 — 완료 시 생략(NON_NULL).
 */
export interface RecipeImportStatusResponse {
  status: MyVideoStatus
  stage?: string | null
}

export const meService = {
  getMe: () => http.get<Me>('/me').then((r) => r.data),

  patchMe: (body: PatchMeBody) => http.patch<Me>('/me', body).then((r) => r.data),

  // POST /me/avatar (multipart) — 파일 파트명은 백엔드 @RequestParam("photo")와 일치해야 함.
  // 이 호출만으로 아바타가 영속화된다(후속 PATCH /me 없음). 응답의 url을 store에 그대로 반영.
  postAvatar: (file: File) => {
    const fd = new FormData()
    fd.append('photo', file)
    return http.post<AvatarResponse>('/me/avatar', fd).then((r) => r.data)
  },

  patchBody: (body: PatchBodyBody) => http.patch<Me>('/me/body', body).then((r) => r.data),

  postGoalPreview: (body: GoalPreviewRequest) =>
    http.post<GoalPreview>('/me/goal/preview', body).then((r) => r.data),

  putGoal: (body: PutGoalBody) => http.put<Me>('/me/goal', body).then((r) => r.data),

  // 백엔드가 204 No Content를 반환 — body 없음
  postOnboardingComplete: () =>
    http.post('/me/onboarding/complete').then(() => undefined),

  getSaved: (params: { sort?: SavedRecipeSort; cursor?: string } = {}) =>
    http.get<RecipeListResponse>('/me/saved', { params }).then((r) => r.data),

  // GET /me/recipes — 내가 가져온 영상 목록 (API.md §8). BE 미구현 → MSW 모킹.
  // 정렬 미지원(스펙은 cursor·limit만), 기본 최신순.
  getMyRecipes: (params: { cursor?: string } = {}) =>
    http.get<MyVideoListResponse>('/me/recipes', { params }).then((r) => r.data),

  // POST /my-recipes/import — 링크 등록(ASYNC). 즉시 { recipe_id, status:"processing" } 반환,
  // 클라는 getImportStatus를 폴링한다 (MyRecipeController, 실재). 중복 URL → 409(RECIPE_URL_DUPLICATE).
  startImport: (body: RecipeImportRequest) =>
    http.post<RecipeImportResponse>('/my-recipes/import', body).then((r) => r.data),

  // GET /my-recipes/{id}/status — import 진행 상태 폴링 (MyRecipeController, 실재).
  getImportStatus: (recipeId: number) =>
    http
      .get<RecipeImportStatusResponse>(`/my-recipes/${recipeId}/status`)
      .then((r) => r.data),
}
