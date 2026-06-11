import { http } from '@/shared/services/http'
import type { Me, GoalPreview, PatchMeBody, PatchBodyBody, GoalPreviewRequest, PutGoalBody } from '@/shared/types/api'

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
}
