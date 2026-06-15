import { ref, getCurrentScope, onScopeDispose } from 'vue'
import { ApiError } from '@/shared/services/http'

/**
 * 재사용 비동기 작업 폴링 컴포저블 (capture·레시피 import·스토리 등 ASYNC 패턴 공통).
 *
 * `POST`가 `{id, status}`를 즉시 반환하고 클라가 `.../status`를 폴링하는 흐름을 추상화한다.
 * - `start(payload)`  : postFn → 폴링 (post+poll을 한 곳에서 — 영상 import 등)
 * - `resume(id, status?)` : 이미 생성된 작업의 폴링만 (capture는 페이지에서 POST 후 이 경로 사용)
 *
 * 타이머는 직전 응답 resolve 후 setTimeout으로 예약(요청 겹침 방지)하고,
 * effect scope 종료(onScopeDispose) 시 정리한다. runId로 stale 콜백을 무효화한다.
 */
export type AsyncJobState = 'idle' | 'posting' | 'polling' | 'done' | 'failed'
export type AsyncJobFailureReason = 'server' | 'error' | 'timeout'

export interface AsyncJobOptions {
  /** 폴링 간격(ms) */
  intervalMs?: number
  /** 진행이 길어질 때 상향할 간격(ms) — 미지정 시 backoff 없음 */
  backoffMs?: number
  /** backoff를 적용하기 시작하는 시도 횟수 */
  backoffAfter?: number
  /** 안전 상한 — 초과 시 timeout 실패 */
  maxAttempts?: number
  /** 연속 폴링 오류 허용 횟수 — 일시 장애(네트워크·5xx·일시 SCHEMA_MISMATCH)는 재시도하고, 초과 시에만 failed */
  maxConsecutiveErrors?: number
  doneWhen?: (status: string) => boolean
  failWhen?: (status: string) => boolean
}

interface PostResult {
  id: number
  status: string
}
interface StatusResult {
  status: string
}

function toApiError(e: unknown): ApiError {
  if (e instanceof ApiError) return e
  return new ApiError({
    message: e instanceof Error ? e.message : String(e),
    status: null,
    code: null,
    detail: null,
    isNetworkError: false,
  })
}

export function useAsyncJob<P = void>(
  postFn: (payload: P) => Promise<PostResult>,
  statusFn: (id: number) => Promise<StatusResult>,
  options: AsyncJobOptions = {},
) {
  const {
    intervalMs = 1500,
    backoffMs,
    backoffAfter = 10,
    maxAttempts = 40,
    maxConsecutiveErrors = 3,
    doneWhen = (s) => s === 'done',
    failWhen = (s) => s === 'failed',
  } = options

  const state = ref<AsyncJobState>('idle')
  const status = ref<string | null>(null)
  const id = ref<number | null>(null)
  const error = ref<ApiError | null>(null)
  const reason = ref<AsyncJobFailureReason | null>(null)
  const attempts = ref(0)

  let timer: ReturnType<typeof setTimeout> | null = null
  // start/resume/stop마다 증가 — 자신의 runId가 최신일 때만 상태를 변경(stale 콜백 차단)
  let runId = 0
  // 연속 폴링 오류 누적 — 성공 시 0으로 리셋
  let consecutiveErrors = 0

  function clearTimer() {
    if (timer !== null) {
      clearTimeout(timer)
      timer = null
    }
  }

  function stop() {
    runId++
    clearTimer()
  }

  function reset() {
    stop()
    state.value = 'idle'
    status.value = null
    id.value = null
    error.value = null
    reason.value = null
    attempts.value = 0
  }

  function fail(r: AsyncJobFailureReason, e: ApiError | null) {
    clearTimer()
    reason.value = r
    error.value = e
    state.value = 'failed'
  }

  function scheduleNext(mySeq: number, jobId: number) {
    const delay = backoffMs !== undefined && attempts.value >= backoffAfter ? backoffMs : intervalMs
    timer = setTimeout(() => void poll(mySeq, jobId), delay)
  }

  async function poll(mySeq: number, jobId: number) {
    if (mySeq !== runId) return
    if (attempts.value >= maxAttempts) {
      fail(
        'timeout',
        new ApiError({
          message: '분석이 예상보다 오래 걸려요. 잠시 후 다시 확인해 주세요.',
          status: null,
          code: 'POLL_TIMEOUT',
          detail: null,
          isNetworkError: false,
        }),
      )
      return
    }
    attempts.value++
    try {
      const res = await statusFn(jobId)
      if (mySeq !== runId) return
      consecutiveErrors = 0
      status.value = res.status
      if (doneWhen(res.status)) {
        clearTimer()
        state.value = 'done'
        return
      }
      if (failWhen(res.status)) {
        fail('server', null)
        return
      }
      scheduleNext(mySeq, jobId)
    } catch (e) {
      if (mySeq !== runId) return
      // 일시 장애는 재시도 — 연속 임계 초과 시에만 실패 확정(서버 분석은 나중에 done이 될 수 있다)
      consecutiveErrors += 1
      if (consecutiveErrors >= maxConsecutiveErrors) {
        fail('error', toApiError(e))
        return
      }
      scheduleNext(mySeq, jobId)
    }
  }

  function beginPolling(jobId: number, initialStatus: string | null) {
    const mySeq = ++runId
    clearTimer()
    consecutiveErrors = 0
    id.value = jobId
    status.value = initialStatus
    error.value = null
    reason.value = null
    attempts.value = 0
    if (initialStatus !== null && doneWhen(initialStatus)) {
      state.value = 'done'
      return
    }
    if (initialStatus !== null && failWhen(initialStatus)) {
      fail('server', null)
      return
    }
    state.value = 'polling'
    scheduleNext(mySeq, jobId)
  }

  async function start(payload: P) {
    const mySeq = ++runId
    clearTimer()
    consecutiveErrors = 0
    state.value = 'posting'
    status.value = null
    id.value = null
    error.value = null
    reason.value = null
    attempts.value = 0
    try {
      const res = await postFn(payload)
      if (mySeq !== runId) return
      beginPolling(res.id, res.status)
    } catch (e) {
      if (mySeq !== runId) return
      fail('error', toApiError(e))
    }
  }

  function resume(jobId: number, initialStatus?: string) {
    beginPolling(jobId, initialStatus ?? null)
  }

  // effect scope(컴포넌트·effectScope) 종료 시 타이머 정리 — 컴포넌트 밖 재사용도 안전
  if (getCurrentScope()) {
    onScopeDispose(stop)
  }

  return { state, status, id, error, reason, attempts, start, resume, stop, reset }
}
