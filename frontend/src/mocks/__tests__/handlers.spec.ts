/**
 * handlers.spec.ts는 vitest.setup.ts에서 기동한 global MSW 서버(real handlers)를 대상으로
 * 각 엔드포인트의 계약을 검증한다. 별도 서버 인스턴스 없음.
 */
import { describe, it, expect, beforeEach } from 'vitest'
import { resetDb } from '../db'

const BASE = 'http://localhost:3000'

async function req(method: string, path: string, body?: unknown) {
  return fetch(`${BASE}${path}`, {
    method,
    headers: body ? { 'Content-Type': 'application/json' } : {},
    body: body ? JSON.stringify(body) : undefined,
  })
}

describe('GET /me', () => {
  beforeEach(() => resetDb())

  it('초기 상태에서 is_onboarded:false를 반환한다', async () => {
    const res = await req('GET', '/me')
    const data = await res.json()
    expect(res.status).toBe(200)
    expect(data.is_onboarded).toBe(false)
  })
})

describe('POST /me/goal/preview', () => {
  it('target_kcal·macro_*_pct·macro_g 5개 키를 반환하고 pct 합이 100이다', async () => {
    const res = await req('POST', '/me/goal/preview', {
      height_cm: 170,
      weight_kg: 70,
      target_weight_kg: 65,
    })
    const data = await res.json()
    expect(res.status).toBe(200)
    expect(typeof data.target_kcal).toBe('number')
    expect(typeof data.macro_carb_pct).toBe('number')
    expect(typeof data.macro_protein_pct).toBe('number')
    expect(typeof data.macro_fat_pct).toBe('number')
    expect(data.macro_g).toBeDefined()
    const pctSum = data.macro_carb_pct + data.macro_protein_pct + data.macro_fat_pct
    expect(pctSum).toBe(100)
  })
})

describe('PATCH /me/body → GET /me', () => {
  beforeEach(() => resetDb())

  it('body 저장 후 GET /me에 반영된다', async () => {
    await req('PATCH', '/me/body', { height_cm: 175, weight_kg: 72, target_weight_kg: 68 })
    const res = await req('GET', '/me')
    const data = await res.json()
    expect(data.height_cm).toBe(175)
  })
})

describe('POST /me/onboarding/complete', () => {
  beforeEach(() => resetDb())

  it('complete 호출 후 GET /me의 is_onboarded가 true가 된다', async () => {
    const completeRes = await req('POST', '/me/onboarding/complete')
    expect(completeRes.status).toBe(200)

    const meRes = await req('GET', '/me')
    const data = await meRes.json()
    expect(data.is_onboarded).toBe(true)
  })
})

describe('유효성 위반', () => {
  it('nickname이 너무 짧으면 422 ProblemDetail을 반환한다', async () => {
    const res = await req('PATCH', '/me', { nickname: 'a' })
    const data = await res.json()
    expect(res.status).toBe(422)
    expect(typeof data.code).toBe('string')
    expect(typeof data.detail).toBe('string')
  })
})
