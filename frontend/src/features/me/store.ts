import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { getMeSummary, meService, type MeSummary } from '@/features/me/api'
import type { MySidebarStats } from '@/features/me/components/mySidebarStats'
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

  // GET /me/summary — 연속 기록 + 마이 메뉴 카운트. 실패 시 이전 값 유지.
  const summary = ref<MeSummary | null>(null)

  // 모든 /me/* 사이드바가 소비하는 단일 출처. 로드 전엔 counts:{} → 숫자 미표시.
  const sidebarStats = computed<MySidebarStats>(() => ({
    streak: summary.value?.streak_days ?? 0,
    counts: summary.value
      ? {
          photos: summary.value.photo_count,
          saved: summary.value.saved_count,
          videos: summary.value.video_count,
          story: summary.value.story_count,
        }
      : {},
    showProfileEdit: true,
    showSettings: true,
  }))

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

  async function loadSummary() {
    try {
      summary.value = await getMeSummary()
    } catch {
      // 실패 시 이전 값 유지 — 로드 전까지 카운트/연속 미표시
    }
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
    summary.value = null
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
    summary,
    sidebarStats,
    hydrate,
    loadSummary,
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
