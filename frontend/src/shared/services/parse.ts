import { z } from 'zod'
import { ApiError } from './http'

/**
 * 경계 검증 — zod safeParse 실패를 ApiError(SCHEMA_MISMATCH)로 정규화한다.
 * 화면·가드는 ApiError만 처리한다.
 * `.parse`는 도메인 경계에서 이 함수를 통해서만 호출한다.
 */
export function parseOrThrow<S extends z.ZodTypeAny>(schema: S, raw: unknown): z.infer<S> {
  const result = schema.safeParse(raw)
  if (!result.success) {
    throw new ApiError({
      message: '서버 응답 형식이 예상과 달라요.',
      status: null,
      code: 'SCHEMA_MISMATCH',
      detail: result.error.issues.map((i) => `${i.path.join('.')}: ${i.message}`).join('; '),
      isNetworkError: false,
    })
  }
  return result.data
}
