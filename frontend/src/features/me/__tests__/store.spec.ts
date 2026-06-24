import { describe, it, expect, beforeEach, vi } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { useMeStore } from '../store'
import { meService } from '../api'
import { server } from '@/mocks/server'
import { http, HttpResponse } from 'msw'

const BASE = 'http://localhost:3000'

const mockMe = {
  id: 1,
  nickname: '냠냠이',
  avatar_url: null,
  height_cm: null,
  weight_kg: null,
  target_weight_kg: null,
  target_kcal: null,
  macro_carb_pct: null,
  macro_protein_pct: null,
  macro_fat_pct: null,
  is_onboarded: false,
}

describe('meStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('hydrate()가 GET /me를 호출하고 state를 채운다', async () => {
    server.use(http.get(`${BASE}/me`, () => HttpResponse.json(mockMe)))

    const store = useMeStore()
    await store.hydrate()

    expect(store.nickname).toBe('냠냠이')
    expect(store.isOnboarded).toBe(false)
  })

  it('updateProfile()이 PATCH /me를 호출하고 state를 머지한다', async () => {
    let captured: unknown
    server.use(
      http.patch(`${BASE}/me`, async ({ request }) => {
        captured = await request.json()
        return HttpResponse.json({ ...mockMe, nickname: '새닉' })
      }),
    )

    const store = useMeStore()
    await store.updateProfile({ nickname: '새닉' })

    expect(captured).toEqual({ nickname: '새닉' })
    expect(store.nickname).toBe('새닉')
  })

  it('uploadAvatar()가 postAvatar(file)을 호출하고 응답 url을 avatarUrl에 설정한다', async () => {
    // multipart 본문은 jsdom/undici에서 request.formData() 파싱이 불안정 → 서비스 레이어를 mock.
    const spy = vi
      .spyOn(meService, 'postAvatar')
      .mockResolvedValue({ url: 'https://s3.example/avatar.jpg?presigned' })

    const store = useMeStore()
    const file = new File(['x'], 'avatar.jpg', { type: 'image/jpeg' })
    await store.uploadAvatar(file)

    expect(spy).toHaveBeenCalledWith(file)
    expect(store.avatarUrl).toBe('https://s3.example/avatar.jpg?presigned')
    spy.mockRestore()
  })

  it('updateBody()가 PATCH /me/body를 호출하고 state를 머지한다', async () => {
    let captured: unknown
    server.use(
      http.patch(`${BASE}/me/body`, async ({ request }) => {
        captured = await request.json()
        return HttpResponse.json({ ...mockMe, height_cm: 175, weight_kg: 70, target_weight_kg: 65 })
      }),
    )

    const store = useMeStore()
    await store.updateBody({ height_cm: 175, weight_kg: 70, target_weight_kg: 65 })

    expect(captured).toEqual({ height_cm: 175, weight_kg: 70, target_weight_kg: 65 })
    expect(store.heightCm).toBe(175)
  })

  it('updateGoal()이 PUT /me/goal을 호출하고 state를 머지한다', async () => {
    let captured: unknown
    server.use(
      http.put(`${BASE}/me/goal`, async ({ request }) => {
        captured = await request.json()
        return HttpResponse.json({
          ...mockMe,
          target_kcal: 2000,
          macro_carb_pct: 50,
          macro_protein_pct: 25,
          macro_fat_pct: 25,
        })
      }),
    )

    const store = useMeStore()
    await store.updateGoal({
      target_kcal: 2000,
      macro_carb_pct: 50,
      macro_protein_pct: 25,
      macro_fat_pct: 25,
    })

    expect(captured).toEqual({
      target_kcal: 2000,
      macro_carb_pct: 50,
      macro_protein_pct: 25,
      macro_fat_pct: 25,
    })
    expect(store.targetKcal).toBe(2000)
  })

  it('completeOnboarding()이 POST /me/onboarding/complete를 호출하고 isOnboarded를 true로 설정한다', async () => {
    server.use(
      http.post(`${BASE}/me/onboarding/complete`, () => new HttpResponse(null, { status: 204 })),
    )

    const store = useMeStore()
    await store.completeOnboarding()

    expect(store.isOnboarded).toBe(true)
  })

  describe('loadSummary / sidebarStats', () => {
    it('로드 전에는 summary가 null이고 sidebarStats.counts가 빈 객체다', () => {
      const store = useMeStore()
      expect(store.summary).toBeNull()
      expect(store.sidebarStats.streak).toBe(0)
      expect(store.sidebarStats.counts).toEqual({})
    })

    it('loadSummary()가 GET /me/summary를 호출하고 summary와 sidebarStats를 채운다', async () => {
      server.use(
        http.get(`${BASE}/me/summary`, () =>
          HttpResponse.json({
            streak_days: 7,
            photo_count: 42,
            video_count: 3,
            saved_count: 15,
            story_count: 8,
          }),
        ),
      )

      const store = useMeStore()
      await store.loadSummary()

      expect(store.summary?.streak_days).toBe(7)
      expect(store.sidebarStats.streak).toBe(7)
      expect(store.sidebarStats.counts).toEqual({
        photos: 42,
        saved: 15,
        videos: 3,
        story: 8,
      })
    })

    it('loadSummary() 실패 시 summary가 null을 유지한다', async () => {
      server.use(
        http.get(`${BASE}/me/summary`, () =>
          HttpResponse.json({ code: 'INTERNAL_ERROR' }, { status: 500 }),
        ),
      )

      const store = useMeStore()
      await store.loadSummary()

      expect(store.summary).toBeNull()
      expect(store.sidebarStats.counts).toEqual({})
    })

    it('$reset() 후 summary가 null로 돌아간다', async () => {
      server.use(
        http.get(`${BASE}/me/summary`, () =>
          HttpResponse.json({
            streak_days: 5,
            photo_count: 10,
            video_count: 2,
            saved_count: 20,
            story_count: 4,
          }),
        ),
      )

      const store = useMeStore()
      await store.loadSummary()
      expect(store.summary?.streak_days).toBe(5)

      store.$reset()
      expect(store.summary).toBeNull()
    })
  })
})
