import { z } from 'zod'
import { http } from '@/shared/services/http'
import { parseOrThrow } from '@/shared/services/parse'

/**
 * GET /insights 응답 스키마.
 * daily/weekly/monthly 모두 문자열 — 기록이 없어도 안내 문구(정상 문자열)가 내려온다.
 * GMS 실패 시 502(ApiError) → 호출부에서 에러 상태로 처리한다.
 */
const InsightsResponseSchema = z.object({
  daily: z.string(),
  weekly: z.string(),
  monthly: z.string(),
  generated_at: z.string(),
})

export type InsightsResponse = z.infer<typeof InsightsResponseSchema>

/**
 * 일·주·월 AI 영양 인사이트 조회.
 *
 * - 파라미터 없음 — BE가 항상 현재 기간(오늘/이번 주/이번 달)을 반환한다.
 * - BE는 Seoul-날짜 기준 하루 1회 캐싱(캐시 히트 시 빠름); 타임아웃 시 재시도 UI로 커버한다.
 * - 스키마 불일치 시 parseOrThrow가 ApiError(SCHEMA_MISMATCH)를 던진다.
 */
export async function getInsights(): Promise<InsightsResponse> {
  const res = await http.get('/insights')
  return parseOrThrow(InsightsResponseSchema, res.data)
}
