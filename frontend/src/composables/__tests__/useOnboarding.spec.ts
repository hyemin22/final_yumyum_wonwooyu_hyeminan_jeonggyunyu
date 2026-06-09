import { describe, it, expect, beforeEach, vi } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { useOnboarding } from '../useOnboarding'
import { server } from '../../mocks/server'
import { http, HttpResponse } from 'msw'

const BASE = 'http://localhost:3000'

const mockMe = {
  id: 1, nickname: '냠냠이', avatar_url: null,
  height_cm: 170, weight_kg: 70, target_weight_kg: 65,
  target_kcal: 2000, macro_carb_pct: 50, macro_protein_pct: 25, macro_fat_pct: 25,
  is_onboarded: false,
}

const previewResponse = {
  target_kcal: 1900,
  macro_carb_pct: 50,
  macro_protein_pct: 25,
  macro_fat_pct: 25,
  macro_g: { carb: 237, protein: 119, fat: 53 },
}

describe('useOnboarding — web submitAll()', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('5개 엔드포인트를 정확한 순서로 호출한다', async () => {
    const callOrder: string[] = []

    server.use(
      http.patch(`${BASE}/me`, () => {
        callOrder.push('PATCH /me')
        return HttpResponse.json(mockMe)
      }),
      http.patch(`${BASE}/me/body`, () => {
        callOrder.push('PATCH /me/body')
        return HttpResponse.json(mockMe)
      }),
      http.post(`${BASE}/me/goal/preview`, () => {
        callOrder.push('POST /me/goal/preview')
        return HttpResponse.json(previewResponse)
      }),
      http.put(`${BASE}/me/goal`, () => {
        callOrder.push('PUT /me/goal')
        return HttpResponse.json(mockMe)
      }),
      http.post(`${BASE}/me/onboarding/complete`, () => {
        callOrder.push('POST /me/onboarding/complete')
        return HttpResponse.json({ ...mockMe, is_onboarded: true })
      }),
    )

    const { submitAll } = useOnboarding()
    await submitAll({
      nickname: '냠냠이',
      height_cm: 170,
      weight_kg: 70,
      target_weight_kg: 65,
      target_kcal: 2000,
      macro_carb_pct: 50,
      macro_protein_pct: 25,
      macro_fat_pct: 25,
    })

    expect(callOrder).toEqual([
      'PATCH /me',
      'PATCH /me/body',
      'POST /me/goal/preview',
      'PUT /me/goal',
      'POST /me/onboarding/complete',
    ])
  })

  it('중간 실패 시 후속 호출이 발생하지 않는다', async () => {
    const callOrder: string[] = []

    server.use(
      http.patch(`${BASE}/me`, () => {
        callOrder.push('PATCH /me')
        return HttpResponse.json(mockMe)
      }),
      http.patch(`${BASE}/me/body`, () => {
        callOrder.push('PATCH /me/body')
        return HttpResponse.json(
          { code: 'INVALID_BODY', detail: '키는 100~230 사이여야 합니다.' },
          { status: 422 },
        )
      }),
      http.post(`${BASE}/me/goal/preview`, () => {
        callOrder.push('POST /me/goal/preview')
        return HttpResponse.json(previewResponse)
      }),
      http.put(`${BASE}/me/goal`, () => {
        callOrder.push('PUT /me/goal')
        return HttpResponse.json(mockMe)
      }),
      http.post(`${BASE}/me/onboarding/complete`, () => {
        callOrder.push('POST /me/onboarding/complete')
        return HttpResponse.json({ ...mockMe, is_onboarded: true })
      }),
    )

    const { submitAll } = useOnboarding()
    await expect(
      submitAll({
        nickname: '냠냠이',
        height_cm: 50, // invalid
        weight_kg: 70,
        target_weight_kg: 65,
        target_kcal: 2000,
        macro_carb_pct: 50,
        macro_protein_pct: 25,
        macro_fat_pct: 25,
      }),
    ).rejects.toThrow()

    expect(callOrder).toEqual(['PATCH /me', 'PATCH /me/body'])
  })
})

describe('useOnboarding — app per-step', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('submitProfile()이 PATCH /me만 호출한다', async () => {
    const calls: string[] = []
    server.use(
      http.patch(`${BASE}/me`, () => {
        calls.push('PATCH /me')
        return HttpResponse.json(mockMe)
      }),
    )

    const { submitProfile } = useOnboarding()
    await submitProfile({ nickname: '냠냠이' })

    expect(calls).toEqual(['PATCH /me'])
  })

  it('submitBody()가 PATCH /me/body + POST /me/goal/preview를 호출하고 preview를 반환한다', async () => {
    const calls: string[] = []
    server.use(
      http.patch(`${BASE}/me/body`, () => {
        calls.push('PATCH /me/body')
        return HttpResponse.json(mockMe)
      }),
      http.post(`${BASE}/me/goal/preview`, () => {
        calls.push('POST /me/goal/preview')
        return HttpResponse.json(previewResponse)
      }),
    )

    const { submitBody } = useOnboarding()
    const preview = await submitBody({ height_cm: 170, weight_kg: 70, target_weight_kg: 65 })

    expect(calls).toEqual(['PATCH /me/body', 'POST /me/goal/preview'])
    expect(preview.target_kcal).toBe(1900)
  })

  it('submitGoal()이 PUT /me/goal + POST /me/onboarding/complete를 호출한다', async () => {
    const calls: string[] = []
    server.use(
      http.put(`${BASE}/me/goal`, () => {
        calls.push('PUT /me/goal')
        return HttpResponse.json(mockMe)
      }),
      http.post(`${BASE}/me/onboarding/complete`, () => {
        calls.push('POST /me/onboarding/complete')
        return HttpResponse.json({ ...mockMe, is_onboarded: true })
      }),
    )

    const { submitGoal } = useOnboarding()
    await submitGoal({
      target_kcal: 2000,
      macro_carb_pct: 50,
      macro_protein_pct: 25,
      macro_fat_pct: 25,
    })

    expect(calls).toEqual(['PUT /me/goal', 'POST /me/onboarding/complete'])
  })
})
