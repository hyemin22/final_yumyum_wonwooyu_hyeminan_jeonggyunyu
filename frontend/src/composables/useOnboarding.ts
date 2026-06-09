import { meService } from '@/services/me'
import { useMeStore } from '@/stores/me'
import { useAuthStore } from '@/stores/auth'
import type { PatchMeBody, PatchBodyBody, PutGoalBody, GoalPreview } from '@/types/api'

export interface SubmitAllPayload {
  nickname: string
  height_cm: number
  weight_kg: number
  target_weight_kg: number
  target_kcal: number
  macro_carb_pct: number
  macro_protein_pct: number
  macro_fat_pct: number
}

export function useOnboarding() {
  const me = useMeStore()
  const auth = useAuthStore()

  // Web: 단일 제출, 5개 엔드포인트 순차 호출 — 중간 실패 시 throw
  async function submitAll(payload: SubmitAllPayload): Promise<void> {
    await meService.patchMe({ nickname: payload.nickname })

    await meService.patchBody({
      height_cm: payload.height_cm,
      weight_kg: payload.weight_kg,
      target_weight_kg: payload.target_weight_kg,
    })

    // preview는 결과 표시용 — 실제 저장 전 사용자가 확인
    await meService.postGoalPreview({
      height_cm: payload.height_cm,
      weight_kg: payload.weight_kg,
      target_weight_kg: payload.target_weight_kg,
    })

    await meService.putGoal({
      target_kcal: payload.target_kcal,
      macro_carb_pct: payload.macro_carb_pct,
      macro_protein_pct: payload.macro_protein_pct,
      macro_fat_pct: payload.macro_fat_pct,
    })

    const completed = await meService.postOnboardingComplete()
    me._applyMePublic(completed)
    auth.setOnboarded(true)
  }

  // App STEP1: ProfileStepPage
  async function submitProfile(body: PatchMeBody): Promise<void> {
    const data = await meService.patchMe(body)
    me._applyMePublic(data)
  }

  // App STEP2: BodyStepPage — body 저장 후 preview 반환
  async function submitBody(body: PatchBodyBody): Promise<GoalPreview> {
    const data = await meService.patchBody(body)
    me._applyMePublic(data)

    const preview = await meService.postGoalPreview({
      height_cm: body.height_cm!,
      weight_kg: body.weight_kg!,
      target_weight_kg: body.target_weight_kg!,
    })
    return preview
  }

  // App STEP3: GoalStepPage
  async function submitGoal(body: PutGoalBody): Promise<void> {
    const data = await meService.putGoal(body)
    me._applyMePublic(data)

    const completed = await meService.postOnboardingComplete()
    me._applyMePublic(completed)
    auth.setOnboarded(true)
  }

  return { submitAll, submitProfile, submitBody, submitGoal }
}
