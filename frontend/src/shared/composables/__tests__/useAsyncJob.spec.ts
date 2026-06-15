import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { effectScope } from 'vue'
import { useAsyncJob } from '../useAsyncJob'
import { ApiError } from '@/shared/services/http'

type StatusFn = (id: number) => Promise<{ status: string }>
type PostFn = () => Promise<{ id: number; status: string }>

const noopPost = vi.fn<PostFn>()

describe('useAsyncJob — resume(폴링)', () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => vi.useRealTimers())

  it('done이 될 때까지 폴링하고 state를 done으로 만든다', async () => {
    const statusFn = vi.fn<StatusFn>()
    statusFn.mockResolvedValueOnce({ status: 'analyzing' })
    statusFn.mockResolvedValueOnce({ status: 'done' })
    const job = useAsyncJob(noopPost, statusFn, { intervalMs: 1000, maxAttempts: 10 })

    job.resume(7, 'analyzing')
    expect(job.state.value).toBe('polling')
    expect(job.id.value).toBe(7)

    await vi.advanceTimersByTimeAsync(1000)
    expect(statusFn).toHaveBeenCalledTimes(1)
    expect(job.state.value).toBe('polling')

    await vi.advanceTimersByTimeAsync(1000)
    expect(statusFn).toHaveBeenCalledTimes(2)
    expect(job.state.value).toBe('done')
    expect(job.status.value).toBe('done')
  })

  it('서버 status가 failed면 reason=server, error=null', async () => {
    const statusFn = vi.fn<StatusFn>().mockResolvedValue({ status: 'failed' })
    const job = useAsyncJob(noopPost, statusFn, { intervalMs: 1000 })

    job.resume(1, 'analyzing')
    await vi.advanceTimersByTimeAsync(1000)

    expect(job.state.value).toBe('failed')
    expect(job.reason.value).toBe('server')
    expect(job.error.value).toBeNull()
  })

  it('statusFn 예외는 reason=error, error=ApiError', async () => {
    const apiErr = new ApiError({
      message: 'boom',
      status: 500,
      code: 'X',
      detail: null,
      isNetworkError: false,
    })
    const statusFn = vi.fn<StatusFn>().mockRejectedValue(apiErr)
    const job = useAsyncJob(noopPost, statusFn, { intervalMs: 1000, maxConsecutiveErrors: 1 })

    job.resume(1, 'analyzing')
    await vi.advanceTimersByTimeAsync(1000)

    expect(job.state.value).toBe('failed')
    expect(job.reason.value).toBe('error')
    expect(job.error.value).toBe(apiErr)
  })

  it('일시 오류는 재시도하고 이후 done이면 성공한다', async () => {
    const statusFn = vi.fn<StatusFn>()
    statusFn.mockRejectedValueOnce(new Error('blip'))
    statusFn.mockRejectedValueOnce(new Error('blip2'))
    statusFn.mockResolvedValueOnce({ status: 'done' })
    const job = useAsyncJob(noopPost, statusFn, { intervalMs: 1000, maxConsecutiveErrors: 3 })

    job.resume(1, 'analyzing')
    await vi.advanceTimersByTimeAsync(1000) // error 1 → 재시도
    expect(job.state.value).toBe('polling')
    await vi.advanceTimersByTimeAsync(1000) // error 2 → 재시도
    expect(job.state.value).toBe('polling')
    await vi.advanceTimersByTimeAsync(1000) // done
    expect(job.state.value).toBe('done')
  })

  it('연속 오류가 maxConsecutiveErrors를 넘으면 failed(error)', async () => {
    const statusFn = vi.fn<StatusFn>().mockRejectedValue(new Error('down'))
    const job = useAsyncJob(noopPost, statusFn, { intervalMs: 1000, maxConsecutiveErrors: 2 })

    job.resume(1, 'analyzing')
    await vi.advanceTimersByTimeAsync(1000) // error 1 → 재시도(연속 1)
    expect(job.state.value).toBe('polling')
    await vi.advanceTimersByTimeAsync(1000) // error 2 → 연속 2 ≥ 2 → failed
    expect(job.state.value).toBe('failed')
    expect(job.reason.value).toBe('error')
  })

  it('성공 사이에 낀 단발 오류는 연속 카운트를 리셋한다', async () => {
    const statusFn = vi.fn<StatusFn>()
    statusFn.mockRejectedValueOnce(new Error('blip'))
    statusFn.mockResolvedValueOnce({ status: 'analyzing' })
    statusFn.mockRejectedValueOnce(new Error('blip'))
    statusFn.mockResolvedValueOnce({ status: 'done' })
    const job = useAsyncJob(noopPost, statusFn, { intervalMs: 1000, maxConsecutiveErrors: 2 })

    job.resume(1, 'analyzing')
    await vi.advanceTimersByTimeAsync(1000) // error(연속1)
    await vi.advanceTimersByTimeAsync(1000) // analyzing → 연속0 리셋
    await vi.advanceTimersByTimeAsync(1000) // error(연속1) — 임계 미달
    expect(job.state.value).toBe('polling')
    await vi.advanceTimersByTimeAsync(1000) // done
    expect(job.state.value).toBe('done')
  })

  it('maxAttempts를 넘으면 reason=timeout (POLL_TIMEOUT)', async () => {
    const statusFn = vi.fn<StatusFn>().mockResolvedValue({ status: 'analyzing' })
    const job = useAsyncJob(noopPost, statusFn, { intervalMs: 1000, maxAttempts: 3 })

    job.resume(1, 'analyzing')
    await vi.advanceTimersByTimeAsync(1000) // attempt 1
    await vi.advanceTimersByTimeAsync(1000) // attempt 2
    await vi.advanceTimersByTimeAsync(1000) // attempt 3
    await vi.advanceTimersByTimeAsync(1000) // 4번째 tick → timeout

    expect(statusFn).toHaveBeenCalledTimes(3)
    expect(job.state.value).toBe('failed')
    expect(job.reason.value).toBe('timeout')
    expect(job.error.value?.code).toBe('POLL_TIMEOUT')
  })

  it('초기 status가 이미 done이면 폴링 없이 done', () => {
    const statusFn = vi.fn<StatusFn>().mockResolvedValue({ status: 'done' })
    const job = useAsyncJob(noopPost, statusFn, { intervalMs: 1000 })

    job.resume(1, 'done')

    expect(job.state.value).toBe('done')
    expect(statusFn).not.toHaveBeenCalled()
  })
})

describe('useAsyncJob — 정리·레이스', () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => vi.useRealTimers())

  it('effect scope 종료 시 타이머를 정리해 더는 폴링하지 않는다', async () => {
    const statusFn = vi.fn<StatusFn>().mockResolvedValue({ status: 'analyzing' })
    const scope = effectScope()
    let job!: ReturnType<typeof useAsyncJob>
    scope.run(() => {
      job = useAsyncJob(noopPost, statusFn, { intervalMs: 1000 })
    })

    job.resume(1, 'analyzing')
    await vi.advanceTimersByTimeAsync(1000)
    expect(statusFn).toHaveBeenCalledTimes(1)

    scope.stop() // onScopeDispose → stop → clearTimeout

    await vi.advanceTimersByTimeAsync(5000)
    expect(statusFn).toHaveBeenCalledTimes(1) // 추가 폴링 없음
  })

  it('stop 후 도착한 stale 응답은 상태를 바꾸지 않는다', async () => {
    let resolveStatus!: (v: { status: string }) => void
    const statusFn = vi.fn<StatusFn>(
      () =>
        new Promise<{ status: string }>((res) => {
          resolveStatus = res
        }),
    )
    const job = useAsyncJob(noopPost, statusFn, { intervalMs: 1000 })

    job.resume(1, 'analyzing')
    await vi.advanceTimersByTimeAsync(1000) // poll 진입 후 statusFn await 상태
    expect(statusFn).toHaveBeenCalledTimes(1)

    job.stop() // runId 무효화
    resolveStatus({ status: 'done' })
    await Promise.resolve()
    await Promise.resolve()

    expect(job.state.value).toBe('polling') // done으로 바뀌지 않음
  })
})
