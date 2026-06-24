import { describe, it, expect, beforeEach } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { http as mswHttp, HttpResponse } from 'msw'
import { server } from '@/mocks/server'
import { getInsights } from '../insights'
import { isApiError } from '@/shared/services/http'

const BASE = 'http://localhost:3000'

const happyPayload = {
  daily: '오늘 단백질 섭취가 목표의 82%입니다.',
  weekly: '이번 주 지방 섭취가 다소 높습니다.',
  monthly: '이번 달 식단 균형이 꾸준히 향상되고 있습니다.',
  generated_at: '2026-06-24T09:00:00',
}

describe('getInsights', () => {
  beforeEach(() => setActivePinia(createPinia()))

  it('정상 응답 → InsightsResponse 파싱 성공', async () => {
    server.use(
      mswHttp.get(`${BASE}/insights`, () => HttpResponse.json(happyPayload)),
    )

    const result = await getInsights()

    expect(result.daily).toBe('오늘 단백질 섭취가 목표의 82%입니다.')
    expect(result.weekly).toBe('이번 주 지방 섭취가 다소 높습니다.')
    expect(result.monthly).toBe('이번 달 식단 균형이 꾸준히 향상되고 있습니다.')
    expect(result.generated_at).toBe('2026-06-24T09:00:00')
  })

  it('기록 없는 사용자 — 안내 문구(정상 문자열)도 그대로 파싱된다', async () => {
    server.use(
      mswHttp.get(`${BASE}/insights`, () =>
        HttpResponse.json({
          daily: '아직 오늘 식사 기록이 없어요. 첫 끼니를 기록해보세요!',
          weekly: '이번 주 식사 기록이 없습니다. 식사를 기록하면 분석을 시작합니다.',
          monthly: '이번 달 식사 기록이 없습니다. 식사를 기록하면 분석을 시작합니다.',
          generated_at: '2026-06-24T09:00:00',
        }),
      ),
    )

    const result = await getInsights()

    expect(result.daily).toContain('기록이 없어요')
    expect(result.weekly).toContain('기록이 없습니다')
    expect(result.monthly).toContain('기록이 없습니다')
  })

  it('스키마 불일치 응답 → ApiError(SCHEMA_MISMATCH) 발생', async () => {
    server.use(
      mswHttp.get(`${BASE}/insights`, () =>
        // daily 필드가 누락된 잘못된 응답
        HttpResponse.json({ weekly: '...', monthly: '...', generated_at: '2026-06-24' }),
      ),
    )

    const err = await getInsights().then(
      () => { throw new Error('reject가 기대됐지만 resolve됨') },
      (e: unknown) => e,
    )

    expect(isApiError(err)).toBe(true)
    expect(isApiError(err) && err.code).toBe('SCHEMA_MISMATCH')
  })

  it('502 응답 → ApiError(status=502) 발생', async () => {
    server.use(
      mswHttp.get(`${BASE}/insights`, () =>
        HttpResponse.json(
          { type: 'https://nyamnyam.app/errors/ai-response-failed', title: 'AI 응답 생성에 실패했습니다' },
          { status: 502 },
        ),
      ),
    )

    const err = await getInsights().then(
      () => { throw new Error('reject가 기대됐지만 resolve됨') },
      (e: unknown) => e,
    )

    expect(isApiError(err)).toBe(true)
    expect(isApiError(err) && err.status).toBe(502)
  })
})
