/**
 * 응답 인터셉터(에러 정규화·401 refresh single-flight) 테스트.
 * vitest.setup.ts의 global MSW 서버를 사용하고, 시나리오별 핸들러는 server.use()로 오버라이드한다.
 * router는 실제 내비게이션 대신 push 스파이로 대체(인터셉터가 lazy import하므로 vi.mock이 가로챔).
 */
import { describe, it, expect, beforeEach, vi } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { http as mswHttp, HttpResponse, delay } from 'msw'
import { server } from '@/mocks/server'
import { http, ApiError, isApiError, beginLogout, endLogout } from '@/shared/services/http'
import { useAuthStore } from '@/features/auth/store'
import router from '@/router'

vi.mock('@/router', () => ({
  default: { push: vi.fn<(to: { name: string }) => Promise<void>>().mockResolvedValue(undefined) },
}))

const BASE = 'http://localhost:3000'

/** 유효 토큰일 때만 200을 주는 보호 엔드포인트 등록 */
function useProtectedEndpoint(path: string, validToken: string) {
  server.use(
    mswHttp.get(`${BASE}${path}`, ({ request }) => {
      if (request.headers.get('Authorization') === `Bearer ${validToken}`) {
        return HttpResponse.json({ ok: true })
      }
      return HttpResponse.json({ code: 'TOKEN_EXPIRED', detail: '토큰 만료' }, { status: 401 })
    }),
  )
}

/** refresh 핸들러를 오버라이드하고 호출 횟수 카운터를 반환 */
function useRefreshEndpoint(result: 'success' | 'failure' | 'access-only') {
  const calls = { count: 0 }
  server.use(
    mswHttp.post(`${BASE}/auth/token/refresh`, async () => {
      calls.count += 1
      await delay(50) // 동시 401이 모두 도착한 뒤 resolve되도록 — single-flight 검증 결정성 확보
      if (result === 'failure') {
        return HttpResponse.json({ code: 'INVALID_REFRESH', detail: 'refresh 만료' }, { status: 401 })
      }
      if (result === 'access-only') {
        // 회전 계약 위반 응답 — refresh 누락
        return HttpResponse.json({ access: 'new-access' })
      }
      return HttpResponse.json({ access: 'new-access', refresh: 'new-refresh' })
    }),
  )
  return calls
}

async function rejectionOf(promise: Promise<unknown>): Promise<ApiError> {
  const err: unknown = await promise.then(
    () => {
      throw new Error('reject가 기대됐지만 resolve됨')
    },
    (e: unknown) => e,
  )
  if (!isApiError(err)) throw new Error('ApiError가 아닌 값으로 reject됨')
  return err
}

describe('요청 인터셉터', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
  })

  it('store의 accessToken을 Bearer 헤더로 주입한다', async () => {
    const auth = useAuthStore()
    auth.login({ access: 'tok-x', refresh: 'ref-x', is_onboarded: true })
    server.use(
      mswHttp.get(`${BASE}/echo-auth`, ({ request }) =>
        HttpResponse.json({ auth: request.headers.get('Authorization') }),
      ),
    )

    const res = await http.get<{ auth: string | null }>('/echo-auth')

    expect(res.data.auth).toBe('Bearer tok-x')
  })

  it('공개 auth 경로에는 잔존 토큰이 있어도 Authorization을 주입하지 않는다', async () => {
    // JwtAuthFilter가 만료 Bearer를 permitAll 판정 전에 401로 끊으므로,
    // 만료 토큰이 남은 상태의 재로그인(카카오·이메일)이 막히지 않아야 한다
    const auth = useAuthStore()
    auth.login({ access: 'expired-tok', refresh: 'ref-x', is_onboarded: true })
    server.use(
      mswHttp.post(`${BASE}/auth/kakao`, ({ request }) =>
        HttpResponse.json({ auth: request.headers.get('Authorization') }),
      ),
    )

    const res = await http.post<{ auth: string | null }>('/auth/kakao', {
      code: 'c',
      redirect_uri: 'r',
    })

    expect(res.data.auth).toBeNull()
  })
})

describe('응답 인터셉터 — 에러 정규화', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
  })

  it('5xx 응답을 ProblemDetail 기반 ApiError로 정규화한다', async () => {
    server.use(
      mswHttp.get(`${BASE}/boom`, () =>
        HttpResponse.json({ code: 'INTERNAL_ERROR', detail: '서버 오류' }, { status: 500 }),
      ),
    )

    const err = await rejectionOf(http.get('/boom'))

    expect(err.status).toBe(500)
    expect(err.code).toBe('INTERNAL_ERROR')
    expect(err.detail).toBe('서버 오류')
    expect(err.isNetworkError).toBe(false)
    // 기존 화면 호환용(deprecated) response 필드 — 각 화면 전환 완료 시 제거
    expect(err.response?.status).toBe(500)
  })

  it('네트워크 에러를 status null·isNetworkError true로 정규화한다', async () => {
    server.use(mswHttp.get(`${BASE}/down`, () => HttpResponse.error()))

    const err = await rejectionOf(http.get('/down'))

    expect(err.status).toBeNull()
    expect(err.isNetworkError).toBe(true)
  })
})

describe('응답 인터셉터 — 401 refresh', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
    endLogout() // 모듈 레벨 loggingOut 플래그가 테스트 간 누수되지 않도록 초기화
  })

  it('401 → refresh 성공 → 원요청 재시도가 정상 응답을 반환한다', async () => {
    const auth = useAuthStore()
    auth.login({ access: 'old-access', refresh: 'ref-1', is_onboarded: true })
    useProtectedEndpoint('/protected', 'new-access')
    const refreshCalls = useRefreshEndpoint('success')

    const res = await http.get<{ ok: boolean }>('/protected')

    expect(res.data).toEqual({ ok: true })
    expect(auth.accessToken).toBe('new-access')
    expect(auth.refreshToken).toBe('new-refresh') // 회전 — 새 refresh로 교체
    expect(refreshCalls.count).toBe(1)
    expect(vi.mocked(router.push)).not.toHaveBeenCalled()
  })

  it('refresh 응답에 refresh가 누락되면 실패로 간주해 logout 후 intro로 이동한다', async () => {
    const auth = useAuthStore()
    auth.login({ access: 'old-access', refresh: 'ref-1', is_onboarded: true })
    useProtectedEndpoint('/protected', 'new-access')
    useRefreshEndpoint('access-only')

    const err = await rejectionOf(http.get('/protected'))

    expect(err.status).toBe(401)
    expect(auth.accessToken).toBeNull()
    expect(auth.refreshToken).toBeNull()
    expect(vi.mocked(router.push)).toHaveBeenCalledWith({ name: 'intro' })
  })

  it('401 → refresh 실패 → logout 후 intro 이동·정규화 에러 reject', async () => {
    const auth = useAuthStore()
    auth.login({ access: 'old-access', refresh: 'ref-dead', is_onboarded: true })
    useProtectedEndpoint('/protected', 'never-issued')
    useRefreshEndpoint('failure')

    const err = await rejectionOf(http.get('/protected'))

    expect(err.status).toBe(401)
    expect(auth.accessToken).toBeNull()
    expect(auth.refreshToken).toBeNull()
    expect(vi.mocked(router.push)).toHaveBeenCalledWith({ name: 'intro' })
  })

  it('refreshToken이 없으면 refresh 시도 없이 logout 후 intro로 이동한다', async () => {
    const auth = useAuthStore()
    auth.setTokens('old-access') // refresh 없음
    useProtectedEndpoint('/protected', 'never-issued')
    const refreshCalls = useRefreshEndpoint('success')

    const err = await rejectionOf(http.get('/protected'))

    expect(err.status).toBe(401)
    expect(refreshCalls.count).toBe(0)
    expect(auth.accessToken).toBeNull()
    expect(vi.mocked(router.push)).toHaveBeenCalledWith({ name: 'intro' })
  })

  it('동시 401 2건에 refresh 요청은 정확히 1회만 발생한다 (single-flight)', async () => {
    const auth = useAuthStore()
    auth.login({ access: 'old-access', refresh: 'ref-1', is_onboarded: true })
    useProtectedEndpoint('/p1', 'new-access')
    useProtectedEndpoint('/p2', 'new-access')
    const refreshCalls = useRefreshEndpoint('success')

    const [r1, r2] = await Promise.all([
      http.get<{ ok: boolean }>('/p1'),
      http.get<{ ok: boolean }>('/p2'),
    ])

    expect(r1.data).toEqual({ ok: true })
    expect(r2.data).toEqual({ ok: true })
    expect(refreshCalls.count).toBe(1)
  })

  it('refresh 실패 정리가 끝나기 전 도착한 401은 추가 refresh 없이 실패를 공유하고 logout·라우팅은 1회만 발생한다', async () => {
    const auth = useAuthStore()
    const logoutSpy = vi.spyOn(auth, 'logout')
    auth.login({ access: 'old-access', refresh: 'ref-dead', is_onboarded: true })
    useProtectedEndpoint('/p1', 'never-issued')
    const p2Hits = { count: 0 }
    server.use(
      mswHttp.get(`${BASE}/p2`, () => {
        p2Hits.count += 1
        return HttpResponse.json({ code: 'TOKEN_EXPIRED', detail: '토큰 만료' }, { status: 401 })
      }),
    )
    const refreshCalls = useRefreshEndpoint('failure')

    // intro 라우팅을 보류시켜 "refresh 실패 후 정리(logout·라우팅) 미완" 구간을 결정적으로 연다
    let releasePush!: () => void
    vi.mocked(router.push).mockImplementationOnce(
      () =>
        new Promise<void>((resolve) => {
          releasePush = resolve
        }),
    )

    const p1 = rejectionOf(http.get('/p1'))
    // push 호출 = refresh는 이미 실패했고 정리가 진행 중(미완)인 시점
    await vi.waitFor(() => expect(vi.mocked(router.push)).toHaveBeenCalledTimes(1))

    const p2 = rejectionOf(http.get('/p2'))
    await vi.waitFor(() => expect(p2Hits.count).toBe(1))
    await new Promise((resolve) => setTimeout(resolve, 20)) // p2 401이 인터셉터에 합류할 시간
    releasePush()

    const [e1, e2] = await Promise.all([p1, p2])
    expect(e1.status).toBe(401)
    expect(e2.status).toBe(401)
    expect(refreshCalls.count).toBe(1) // 실패한 refresh를 재시작하지 않음
    expect(logoutSpy).toHaveBeenCalledTimes(1)
    expect(vi.mocked(router.push)).toHaveBeenCalledTimes(1)
    expect(vi.mocked(router.push)).toHaveBeenCalledWith({ name: 'intro' })
  })

  it('공개 auth 엔드포인트(/auth/logout)는 Authorization 미주입·401에 refresh를 타지 않는다', async () => {
    // MR !68 후속: logout은 refresh 기반 permitAll이라 bearer를 싣지 않는다. 만료 access가
    // 남아 있어도 (a) Authorization 미주입, (b) 401이어도 refresh 회전 없음 — 옛 refresh를 소비해
    // 새 refresh가 서버에 잔존하는(로그아웃이 안 끝나는) 버그를 차단한다.
    const auth = useAuthStore()
    auth.login({ access: 'expired-access', refresh: 'ref-1', is_onboarded: true })
    let sentAuth: string | null | undefined
    server.use(
      mswHttp.post(`${BASE}/auth/logout`, ({ request }) => {
        sentAuth = request.headers.get('Authorization')
        return HttpResponse.json({ code: 'UNAUTHORIZED', detail: '토큰 만료' }, { status: 401 })
      }),
    )
    const refreshCalls = useRefreshEndpoint('success')

    const err = await rejectionOf(http.post('/auth/logout'))

    expect(err.status).toBe(401) // 핸들러가 실행됐음을 보장(401 출처는 이 핸들러뿐)
    expect(sentAuth).toBeNull() // 만료 토큰이 있어도 Authorization 미주입
    expect(refreshCalls.count).toBe(0) // 401이어도 refresh 회전 없음
    expect(auth.accessToken).toBe('expired-access') // logout·세션 정리 미발생
    expect(vi.mocked(router.push)).not.toHaveBeenCalled()
  })

  it('진행 중 refresh 회전과 로그아웃이 겹쳐도 stale가 아닌 최신 refresh가 폐기된다 (레이스 회귀)', async () => {
    // 보호 API 401이 R0→R1 회전을 일으키는 도중 사용자가 로그아웃하면, onLogout이 클릭 시점의
    // 스냅샷(stale R0)을 보내 백엔드 폐기가 no-op이 되고 새 R1이 서버에 잔존하던 레이스를 막는다.
    const auth = useAuthStore()
    auth.login({ access: 'old-access', refresh: 'R0', is_onboarded: true })
    useProtectedEndpoint('/protected', 'new-access')
    const refreshCalls = useRefreshEndpoint('success') // R0 소비 → new-refresh(R1), delay 50
    let revokedRefresh: string | null = null
    server.use(
      mswHttp.post(`${BASE}/auth/logout`, async ({ request }) => {
        revokedRefresh = ((await request.json()) as { refresh?: string }).refresh ?? null
        return new HttpResponse(null, { status: 204 })
      }),
    )

    // 회전 시작(미완) 확인 → 그 사이 로그아웃: onLogout의 시퀀스(beginLogout→최신 스냅샷→폐기) 재현
    const protectedCall = http.get('/protected')
    await vi.waitFor(() => expect(refreshCalls.count).toBe(1))

    await beginLogout() // in-flight 회전 완료까지 대기 → store가 R1 반영, 이후 회전 차단
    const refresh = auth.refreshToken // 최신(R1) 스냅샷
    const res = await http.post('/auth/logout', { refresh })
    endLogout()
    await protectedCall // 회전 후 재시도 마무리(누수 방지)

    expect(res.status).toBe(204)
    expect(refreshCalls.count).toBe(1) // 단일 회전
    expect(revokedRefresh).toBe('new-refresh') // stale R0가 아니라 최신 R1을 폐기
  })

  it('진행 중 refresh 회전이 네트워크/5xx로 실패해도 fallback(기존 refresh)으로 폐기를 시도한다 (실패-경로 회귀)', async () => {
    // 회전이 401이 아닌 네트워크 오류/timeout/5xx로 실패하면 기존 refresh(R0)는 서버에 살아 있는데,
    // 실패 정리가 store를 비워 onLogout이 null을 읽고 폐기를 건너뛰던 회귀를 막는다(beginLogout 전 스냅샷).
    const auth = useAuthStore()
    auth.login({ access: 'old-access', refresh: 'R0', is_onboarded: true })
    useProtectedEndpoint('/protected', 'never-issued')
    const refreshCalls = { count: 0 }
    server.use(
      mswHttp.post(`${BASE}/auth/token/refresh`, async () => {
        refreshCalls.count += 1
        await delay(50) // 회전이 in-flight인 동안 로그아웃이 끼어들도록
        return HttpResponse.json({ code: 'INTERNAL_ERROR', detail: '서버 오류' }, { status: 500 })
      }),
    )
    let revokedRefresh: string | null = null
    server.use(
      mswHttp.post(`${BASE}/auth/logout`, async ({ request }) => {
        revokedRefresh = ((await request.json()) as { refresh?: string }).refresh ?? null
        return new HttpResponse(null, { status: 204 })
      }),
    )

    // 회전 시작(미완) 확인 → onLogout 시퀀스(fallback 스냅샷 → beginLogout → 최신 ?? fallback) 재현
    const protectedCall = rejectionOf(http.get('/protected'))
    await vi.waitFor(() => expect(refreshCalls.count).toBe(1))
    const fallbackRefresh = auth.refreshToken // R0 (아직 store 안 비워짐)
    await beginLogout() // 실패하는 회전 완료까지 대기 → 실패 정리가 store를 비움
    const refresh = auth.refreshToken ?? fallbackRefresh // null ?? R0 = R0
    if (refresh) await http.post('/auth/logout', { refresh })
    endLogout()
    await protectedCall

    expect(refreshCalls.count).toBe(1)
    expect(auth.refreshToken).toBeNull() // 회전 실패 → store 비워짐
    expect(revokedRefresh).toBe('R0') // fallback(R0)으로 서버 폐기 시도 — 잔존 방지
  })

  it('로그아웃 진행 중(loggingOut)에는 보호 엔드포인트 401이 refresh를 트리거하지 않는다', async () => {
    const auth = useAuthStore()
    auth.login({ access: 'old-access', refresh: 'R0', is_onboarded: true })
    useProtectedEndpoint('/protected', 'never-issued')
    const refreshCalls = useRefreshEndpoint('success')

    await beginLogout() // 진행 중 회전 없음 → 즉시 resolve, loggingOut=true
    const err = await rejectionOf(http.get('/protected'))
    endLogout()

    expect(err.status).toBe(401)
    expect(refreshCalls.count).toBe(0) // 로그아웃 중엔 새 회전 차단 — 세션 재생 방지
    expect(auth.refreshToken).toBe('R0')
  })

  it('공개 auth 엔드포인트(/auth/email/login) 401은 refresh를 타지 않는다', async () => {
    const auth = useAuthStore()
    // 만료 세션의 토큰이 남아 있어도 로그인 실패 401은 refresh·세션 종료 대상이 아니다
    auth.login({ access: 'old-access', refresh: 'ref-1', is_onboarded: true })
    server.use(
      mswHttp.post(`${BASE}/auth/email/login`, () =>
        HttpResponse.json(
          { code: 'INVALID_CREDENTIALS', detail: '이메일 또는 비밀번호가 올바르지 않습니다.' },
          { status: 401 },
        ),
      ),
    )
    const refreshCalls = useRefreshEndpoint('success')

    const err = await rejectionOf(http.post('/auth/email/login', { email: 'a@b.c', password: 'x' }))

    expect(err.status).toBe(401)
    expect(err.code).toBe('INVALID_CREDENTIALS')
    expect(refreshCalls.count).toBe(0)
    expect(auth.accessToken).toBe('old-access') // logout 미발생
    expect(vi.mocked(router.push)).not.toHaveBeenCalled()
  })

  it('재시도 후에도 401이면 추가 refresh 없이 정규화 에러로 종료한다', async () => {
    const auth = useAuthStore()
    auth.login({ access: 'old-access', refresh: 'ref-1', is_onboarded: true })
    useProtectedEndpoint('/always-401', 'never-issued')
    const refreshCalls = useRefreshEndpoint('success')

    const err = await rejectionOf(http.get('/always-401'))

    expect(err.status).toBe(401)
    expect(refreshCalls.count).toBe(1)
    // refresh 자체는 성공했으므로 세션은 유지 — logout/리다이렉트 없음
    expect(auth.accessToken).toBe('new-access')
    expect(vi.mocked(router.push)).not.toHaveBeenCalled()
  })
})
