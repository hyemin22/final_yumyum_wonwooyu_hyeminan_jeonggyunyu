import axios, { type InternalAxiosRequestConfig } from 'axios'
import type { ProblemDetail } from '@/shared/types/api'

const baseURL = import.meta.env.VITE_API_BASE_URL
if (!baseURL) throw new Error('VITE_API_BASE_URL이 비어 있다 — .env 설정을 확인할 것')

/**
 * 정규화된 API 에러 — 화면·가드는 axios 내부 구조(err.response.status) 대신 이 타입만 본다.
 * status가 null이면 응답 자체를 받지 못한 경우(네트워크 오류·타임아웃).
 */
export class ApiError extends Error {
  readonly status: number | null
  /** 백엔드 ProblemDetail.code */
  readonly code: string | null
  /** 백엔드 ProblemDetail.detail */
  readonly detail: string | null
  /** 응답을 받지 못한 네트워크 계열 오류 여부 */
  readonly isNetworkError: boolean
  /**
   * @deprecated 기존 화면의 axios 구조 파싱(`e.response.status`·`e.response.data.detail`) 호환용.
   * 각 화면이 status·code·detail 직접 참조로 전환하면 제거한다(B6-3).
   */
  readonly response?: { status: number; data: unknown }

  constructor(args: {
    message: string
    status: number | null
    code: string | null
    detail: string | null
    isNetworkError: boolean
    response?: { status: number; data: unknown }
  }) {
    super(args.message)
    this.name = 'ApiError'
    this.status = args.status
    this.code = args.code
    this.detail = args.detail
    this.isNetworkError = args.isNetworkError
    this.response = args.response
  }
}

export function isApiError(err: unknown): err is ApiError {
  return err instanceof ApiError
}

function toApiError(err: unknown): ApiError {
  if (isApiError(err)) return err
  if (axios.isAxiosError(err)) {
    const res = err.response
    const body = res?.data as Partial<ProblemDetail> | null | undefined
    const code = typeof body?.code === 'string' ? body.code : null
    const detail = typeof body?.detail === 'string' ? body.detail : null
    return new ApiError({
      message: detail ?? err.message,
      status: res?.status ?? null,
      code,
      detail,
      isNetworkError: !res,
      response: res ? { status: res.status, data: res.data } : undefined,
    })
  }
  return new ApiError({
    message: err instanceof Error ? err.message : String(err),
    status: null,
    code: null,
    detail: null,
    isNetworkError: false,
  })
}

export const http = axios.create({
  baseURL,
  timeout: 10_000,
})

// refresh 전용 인스턴스 — Bearer·401 인터셉터를 타지 않으므로 refresh 401이 재귀(무한루프)하지 않는다
const refreshHttp = axios.create({
  baseURL,
  timeout: 10_000,
})

async function getAccessToken(): Promise<string | null> {
  try {
    // lazy import — 순환 import 차단 + pinia 미활성 시점(부트스트랩 이전) 호출 방어
    const { useAuthStore } = await import('@/features/auth/store')
    return useAuthStore().accessToken
  } catch {
    return null
  }
}

http.interceptors.request.use(async (config) => {
  // 공개 auth 경로는 Authorization 미주입 — 백엔드 JwtAuthFilter가 만료/위조 Bearer를
  // permitAll 판정 전에 401로 끊으므로, 잔존 만료 토큰이 로그인·가입 자체를 막는 것을 방지
  if (PUBLIC_AUTH_PATHS.has(config.url?.split('?')[0] ?? '')) return config
  const token = await getAccessToken()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

// ── 401 → refresh single-flight ──────────────────────────────────────────────
// 순환 import(http → stores/auth → services/me → http) 차단을 위해
// store·router는 모듈 톱레벨이 아닌 콜백 시점에 lazy import 한다.

interface RetriableConfig extends InternalAxiosRequestConfig {
  _retried?: boolean
}

/**
 * 백엔드 SecurityConfig의 permitAll 목록과 동기 — 이 경로들의 401은 자격 증명 실패이지
 * 세션 만료가 아니므로 refresh 대상에서 제외하고, 요청 시 Authorization도 주입하지 않는다.
 */
const PUBLIC_AUTH_PATHS = new Set([
  '/auth/email/signup',
  '/auth/email/login',
  '/auth/token/refresh',
  '/auth/kakao',
  '/auth/password/forgot',
  '/auth/password/reset',
  // bearer 불요(refresh 기반 permitAll, MR !68) — 만료 access를 주입하면 JwtAuthFilter가
  // permitAll 전에 401을 던져 refresh 회전(옛 refresh 소비)이 일어나고, 재시도 body의 옛
  // refresh로는 폐기가 no-op이 돼 새 refresh가 서버에 잔존한다. 공개 경로로 두어 그 경로를 차단.
  '/auth/logout',
])

/** 동시 401 N건이 refresh를 1회만 발생시키도록 모듈 레벨에서 공유하는 promise */
let refreshInFlight: Promise<string> | null = null

/**
 * 사용자-주도 로그아웃 진행 여부. 로그아웃 동안엔 보호 엔드포인트 401이 새 refresh 회전을
 * 일으키지 못하게 막아(세션 재생 차단), onLogout이 폐기할 refresh가 그 사이 회전돼 stale해지는
 * 레이스를 닫는다. beginLogout/endLogout으로만 토글한다.
 */
let loggingOut = false

async function doRefresh(): Promise<string> {
  const { useAuthStore } = await import('@/features/auth/store')
  const auth = useAuthStore()
  const refresh = auth.refreshToken
  if (!refresh) throw new Error('refresh token 없음')

  // 백엔드는 기존 refresh를 소비하고 새 토큰 쌍을 발급한다(회전 — AuthService.tokenRefresh).
  // 둘 중 하나라도 없으면 기존 refresh는 이미 소비됐으므로 유지 불가 → 실패(세션 종료)로 간주한다.
  const { data } = await refreshHttp.post<{ access?: string; refresh?: string }>(
    '/auth/token/refresh',
    { refresh },
  )
  if (typeof data?.access !== 'string' || typeof data?.refresh !== 'string') {
    throw new Error('refresh 응답이 회전 계약(access·refresh 필수)을 충족하지 않음')
  }
  auth.setTokens(data.access, data.refresh)
  return data.access
}

function refreshAccessToken(): Promise<string> {
  if (!refreshInFlight) {
    refreshInFlight = doRefresh()
      .catch(async (err: unknown) => {
        // 실패 정리(logout·intro 라우팅)를 공유 promise 안에서 끝낸 뒤 in-flight를 해제한다 —
        // 정리 전에 도착한 401이 잔존 refreshToken으로 같은 실패 refresh를 재시작(스톰)하지 못하게
        // 막고, logout·intro 라우팅이 실패 1회당 1번만 일어나도록 보장한다.
        await logoutToIntro()
        throw err
      })
      .finally(() => {
        refreshInFlight = null
      })
  }
  return refreshInFlight
}

// 자동(401) 로그아웃은 서버 refresh가 이미 무효/소비 상태이므로 postLogout을 호출하지 않는다 —
// 서버 폐기는 사용자-주도 로그아웃(SettingsHubPage.onLogout)에서만 수행한다.
async function logoutToIntro(): Promise<void> {
  try {
    const [{ useAuthStore }, { default: router }] = await Promise.all([
      import('@/features/auth/store'),
      import('@/router'),
    ])
    useAuthStore().logout()
    await router.push({ name: 'intro' })
  } catch {
    // pinia/router 미가동 시점 — 세션 정리는 못 해도 원 에러 reject는 보장
  }
}

/**
 * 사용자-주도 로그아웃을 refresh single-flight와 직렬화한다.
 * 1) loggingOut을 동기적으로 세워, 이 시점 이후의 보호 엔드포인트 401이 새 회전을 시작하지 못하게 한다.
 * 2) 이미 in-flight인 회전이 있으면 끝까지 기다려, store가 회전 결과(최신 refresh)를 반영하게 한다.
 *    회전 실패는 무시한다 — 그 경우 세션은 이미 종료되고 store도 비워진다(logoutToIntro).
 * 호출 측은 이 promise를 await한 뒤 auth.refreshToken을 읽어 폐기에 쓰고, 끝나면 endLogout을 부른다.
 */
export function beginLogout(): Promise<void> {
  loggingOut = true
  return (refreshInFlight ?? Promise.resolve()).then(
    () => undefined,
    () => undefined,
  )
}

/** 로그아웃 종료 — SPA 내 재로그인 시 refresh 회전이 정상 동작하도록 플래그를 되돌린다. */
export function endLogout(): void {
  loggingOut = false
}

http.interceptors.response.use(
  (res) => res,
  async (error: unknown) => {
    const apiError = toApiError(error)
    const config = axios.isAxiosError(error)
      ? (error.config as RetriableConfig | undefined)
      : undefined

    const requestPath = config?.url?.split('?')[0] ?? ''
    const isPublicAuthEndpoint = PUBLIC_AUTH_PATHS.has(requestPath)

    if (apiError.status === 401 && config && !config._retried && !isPublicAuthEndpoint && !loggingOut) {
      try {
        await refreshAccessToken()
      } catch {
        // 세션 정리(logout·intro 라우팅)는 refreshAccessToken 공유 promise 내부에서 1회 수행됨
        throw apiError
      }
      config._retried = true
      return http(config) // 새 토큰은 요청 인터셉터가 재주입
    }

    throw apiError
  },
)
