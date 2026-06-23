import { defineStore } from 'pinia'
import { ref } from 'vue'
import { meService } from '@/features/me/api'
import type { PatchMeBody, PatchBodyBody, PutGoalBody } from '@/shared/types/api'

export const useMeStore = defineStore('me', () => {
  const id = ref<number | null>(null)
  const nickname = ref<string | null>(null)
  const avatarUrl = ref<string | null>(null)
  const heightCm = ref<number | null>(null)
  const weightKg = ref<number | null>(null)
  const targetWeightKg = ref<number | null>(null)
  const targetKcal = ref<number | null>(null)
  const macroCarbPct = ref<number | null>(null)
  const macroProteinPct = ref<number | null>(null)
  const macroFatPct = ref<number | null>(null)
  const isOnboarded = ref<boolean | null>(null)

  // hydrated 여부 — guard에서 GET /me 중복 호출 방지
  const hydrated = ref(false)

  function _applyMe(data: {
    id: number
    nickname: string | null
    avatar_url: string | null
    height_cm: number | null
    weight_kg: number | null
    target_weight_kg: number | null
    target_kcal: number | null
    macro_carb_pct: number | null
    macro_protein_pct: number | null
    macro_fat_pct: number | null
    is_onboarded: boolean
  }) {
    id.value = data.id
    nickname.value = data.nickname
    avatarUrl.value = data.avatar_url
    heightCm.value = data.height_cm
    weightKg.value = data.weight_kg
    targetWeightKg.value = data.target_weight_kg
    targetKcal.value = data.target_kcal
    macroCarbPct.value = data.macro_carb_pct
    macroProteinPct.value = data.macro_protein_pct
    macroFatPct.value = data.macro_fat_pct
    isOnboarded.value = data.is_onboarded
    hydrated.value = true
  }

  async function hydrate() {
    const data = await meService.getMe()
    _applyMe(data)
  }

  async function updateProfile(body: PatchMeBody) {
    const data = await meService.patchMe(body)
    _applyMe(data)
  }

  // POST /me/avatar 응답(presigned url)을 그대로 store에 반영 — 별도 GET /me 재수화 불필요.
  async function uploadAvatar(file: File) {
    const res = await meService.postAvatar(file)
    avatarUrl.value = res.url
  }

  async function updateBody(body: PatchBodyBody) {
    const data = await meService.patchBody(body)
    _applyMe(data)
  }

  async function updateGoal(body: PutGoalBody) {
    const data = await meService.putGoal(body)
    _applyMe(data)
  }

  async function completeOnboarding() {
    await meService.postOnboardingComplete()
    isOnboarded.value = true
  }

  async function deleteAccount() {
    await meService.deleteMe()
    $reset()
  }

  function $reset() {
    id.value = null
    nickname.value = null
    avatarUrl.value = null
    heightCm.value = null
    weightKg.value = null
    targetWeightKg.value = null
    targetKcal.value = null
    macroCarbPct.value = null
    macroProteinPct.value = null
    macroFatPct.value = null
    isOnboarded.value = null
    hydrated.value = false
  }

  return {
    id,
    nickname,
    avatarUrl,
    heightCm,
    weightKg,
    targetWeightKg,
    targetKcal,
    macroCarbPct,
    macroProteinPct,
    macroFatPct,
    isOnboarded,
    hydrated,
    hydrate,
    updateProfile,
    uploadAvatar,
    updateBody,
    updateGoal,
    completeOnboarding,
    deleteAccount,
    $reset,
    _applyMePublic: _applyMe,
  }
})
