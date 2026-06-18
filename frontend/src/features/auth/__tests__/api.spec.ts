import { describe, it, expect, beforeEach } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { http as mswHttp, HttpResponse } from 'msw'
import { server } from '@/mocks/server'
import { authService } from '../api'

const BASE = 'http://localhost:3000'

describe('authService.postLogout', () => {
  beforeEach(() => setActivePinia(createPinia()))

  it('POST /auth/logout으로 request body { refresh }를 보낸다', async () => {
    let captured: unknown = null
    server.use(
      mswHttp.post(`${BASE}/auth/logout`, async ({ request }) => {
        captured = await request.json()
        return new HttpResponse(null, { status: 204 })
      }),
    )

    await authService.postLogout('some-refresh')

    expect(captured).toEqual({ refresh: 'some-refresh' })
  })

  it('백엔드 204(본문 없음) 응답 시 void로 정상 resolve된다', async () => {
    server.use(
      mswHttp.post(`${BASE}/auth/logout`, () => new HttpResponse(null, { status: 204 })),
    )

    await expect(authService.postLogout('some-refresh')).resolves.toBeUndefined()
  })
})
