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
    expect(completeRes.status).toBe(204)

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

// ── 끼니 items CRUD — 총량 재산출 ─────────────────────────────────────────────

/** POST /meals로 끼니를 생성하고 mealId를 반환한다.
 *  slot·eaten_at을 명시해 파서 예외 발생 여부와 무관하게 핸들러가 정상 경로로
 *  끼니를 생성하게 한다(undici/jsdom 버전 의존성 제거). */
async function createMealId(): Promise<number> {
  const form = new FormData()
  form.append('photo', new File(['x'], 'test.jpg', { type: 'image/jpeg' }))
  form.append('slot', 'lunch')
  form.append('eaten_at', '2026-06-10T12:30:00')
  const res = await fetch(`${BASE}/meals`, { method: 'POST', body: form })
  const data = await res.json()
  return data.meal_id as number
}

describe('POST /meals/:mealId/items — 항목 추가 + 총량 갱신', () => {
  beforeEach(() => resetDb())

  it('food_id 있는 항목 추가 시 영양 계산 후 끼니 총량이 갱신된다', async () => {
    const mealId = await createMealId()

    // 닭가슴살 200g (food_id:1, 100g 기준 110kcal) 추가
    const addRes = await req('POST', `/meals/${mealId}/items`, {
      food_id: 1,
      name: '닭가슴살',
      grams: 200,
    })
    expect(addRes.status).toBe(201)
    const item = await addRes.json()
    expect(item.kcal).toBe(220) // 110 * 2

    // 끼니 총량이 갱신됐는지 확인
    const mealRes = await req('GET', `/meals/${mealId}`)
    const meal = await mealRes.json()
    // 초기 현미밥(310kcal) + 닭가슴살 200g(220kcal) = 530
    expect(meal.kcal).toBe(530)
    expect(meal.items).toHaveLength(2)
  })

  it('존재하지 않는 끼니에 항목 추가 시 404를 반환한다', async () => {
    const res = await req('POST', '/meals/9999/items', { name: '테스트', grams: 100 })
    expect(res.status).toBe(404)
  })
})

describe('PATCH /meals/:mealId/items/:itemId — grams 수정 + 총량 갱신', () => {
  beforeEach(() => resetDb())

  it('food_id 항목 grams 수정 시 영양 재계산 + 총량 갱신된다', async () => {
    const mealId = await createMealId()
    // food_id:2(현미밥, 100g=148kcal) 항목 추가 후 grams 수정
    await req('POST', `/meals/${mealId}/items`, { food_id: 2, name: '현미밥', grams: 100 })

    // id:2가 방금 추가된 food 항목 (itemSeq 2)
    const patchRes = await req('PATCH', `/meals/${mealId}/items/2`, { grams: 200 })
    expect(patchRes.status).toBe(200)
    const updated = await patchRes.json()
    expect(updated.grams).toBe(200)
    expect(updated.kcal).toBe(296) // 148 * 2

    const mealRes = await req('GET', `/meals/${mealId}`)
    const meal = await mealRes.json()
    // 현미밥(초기, AI, 310) + 현미밥(food, 200g=296) = 606
    expect(meal.kcal).toBe(606)
  })

  it('AI 항목(food_id null) grams 수정 시 영양 스냅샷이 유지된다', async () => {
    const mealId = await createMealId()
    // 초기 항목(id:1, AI 현미밥 210g, kcal:310) grams만 수정
    const patchRes = await req('PATCH', `/meals/${mealId}/items/1`, { grams: 300 })
    expect(patchRes.status).toBe(200)
    const updated = await patchRes.json()
    expect(updated.grams).toBe(300)
    expect(updated.kcal).toBe(310) // 스냅샷 유지
  })
})

describe('DELETE /meals/:mealId/items/:itemId — 항목 삭제 + 총량 갱신', () => {
  beforeEach(() => resetDb())

  it('항목 삭제 후 끼니 총량이 감소한다', async () => {
    const mealId = await createMealId()
    // 초기 항목(id:1) 삭제
    const delRes = await req('DELETE', `/meals/${mealId}/items/1`)
    expect(delRes.status).toBe(204)

    const mealRes = await req('GET', `/meals/${mealId}`)
    const meal = await mealRes.json()
    expect(meal.items).toHaveLength(0)
    // 항목 없으면 영양 total은 null (실 DB는 비어있으므로 undefined/null)
    expect(meal.kcal).toBeNull()
  })

  it('존재하지 않는 항목 삭제 시 404를 반환한다', async () => {
    const mealId = await createMealId()
    const res = await req('DELETE', `/meals/${mealId}/items/9999`)
    expect(res.status).toBe(404)
  })
})

describe('GET /foods/search — 음식 DB 검색', () => {
  it('q로 부분일치 검색 결과를 반환한다', async () => {
    const res = await req('GET', '/foods/search?q=닭가슴살')
    expect(res.status).toBe(200)
    const data = await res.json()
    expect(data.items.length).toBeGreaterThan(0)
    expect(data.items.every((f: { name: string }) => f.name.includes('닭가슴살'))).toBe(true)
    expect(typeof data.next_cursor === 'string' || data.next_cursor === null).toBe(true)
  })

  it('q가 빈 문자열이면 400을 반환한다', async () => {
    const res = await req('GET', '/foods/search?q=')
    expect(res.status).toBe(400)
  })

  it('cursor로 다음 페이지를 조회한다', async () => {
    // 닭을 검색하면 "닭가슴살"과 "닭가슴살 슬라이스" 2건 → limit=1이면 cursor 생성
    const first = await req('GET', '/foods/search?q=닭&limit=1')
    const data1 = await first.json()
    expect(data1.items).toHaveLength(1)
    expect(data1.next_cursor).not.toBeNull()

    const second = await req('GET', `/foods/search?q=닭&limit=1&cursor=${data1.next_cursor}`)
    const data2 = await second.json()
    expect(data2.items).toHaveLength(1)
    expect(data2.items[0].id).not.toBe(data1.items[0].id)
    expect(data2.next_cursor).toBeNull()
  })
})
