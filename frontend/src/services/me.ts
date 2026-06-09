import { http } from './http'
import type { Me, GoalPreview, PatchMeBody, PatchBodyBody, GoalPreviewRequest, PutGoalBody } from '@/types/api'

export const meService = {
  getMe: () => http.get<Me>('/me').then((r) => r.data),

  patchMe: (body: PatchMeBody) => http.patch<Me>('/me', body).then((r) => r.data),

  patchBody: (body: PatchBodyBody) => http.patch<Me>('/me/body', body).then((r) => r.data),

  postGoalPreview: (body: GoalPreviewRequest) =>
    http.post<GoalPreview>('/me/goal/preview', body).then((r) => r.data),

  putGoal: (body: PutGoalBody) => http.put<Me>('/me/goal', body).then((r) => r.data),

  postOnboardingComplete: () =>
    http.post<Me>('/me/onboarding/complete').then((r) => r.data),
}
