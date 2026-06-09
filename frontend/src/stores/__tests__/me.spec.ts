import { describe, it, expect, beforeEach } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { useMeStore } from '../me'
import { server } from '../../mocks/server'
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
      http.post(`${BASE}/me/onboarding/complete`, () =>
        HttpResponse.json({ ...mockMe, is_onboarded: true }),
      ),
    )

    const store = useMeStore()
    await store.completeOnboarding()

    expect(store.isOnboarded).toBe(true)
  })
})
