import { ref } from 'vue'

export interface CursorListResponse<T> {
  items: T[]
  next_cursor: string | null
}

type Fetcher<T> = (cursor?: string) => Promise<CursorListResponse<T>>

/**
 * 도메인 무관 cursor 페이지네이션 상태기계.
 * - reload(): 필터 변경·초기 진입 시 1페이지부터 다시. 진행 중이던 요청은 seq로 폐기
 *   (필터 변경 직후 늦게 도착한 이전 응답이 새 목록에 append되는 race 차단).
 * - loadMore(): next_cursor 있을 때만, single-flight(로딩 중 중복 차단).
 * - fetcher는 호출 시점의 필터·검색어를 닫아둔(closure) 함수.
 */
export function useCursorList<T>(fetcher: Fetcher<T>) {
  const items = ref<T[]>([])
  const nextCursor = ref<string | null>(null)
  const loading = ref(false)
  const error = ref(false)
  /** 첫 응답(성공/실패 무관)이 끝났는지 — 빈 상태와 로딩 상태 구분용 */
  const initialized = ref(false)

  let seq = 0

  async function run(reset: boolean) {
    const mySeq = ++seq
    loading.value = true
    try {
      const res = await fetcher(reset ? undefined : (nextCursor.value ?? undefined))
      if (mySeq !== seq) return
      items.value = (reset ? res.items : [...items.value, ...res.items]) as typeof items.value
      nextCursor.value = res.next_cursor
      error.value = false
    } catch {
      if (mySeq !== seq) return
      error.value = true
      // reload 실패 시 이전 필터의 stale 목록을 남기지 않는다 —
      // 새 필터 칩이 켜진 채 옛 결과가 보이는 오해를 막고 에러 상태를 드러낸다
      if (reset) {
        items.value = []
        nextCursor.value = null
      }
    } finally {
      if (mySeq === seq) {
        loading.value = false
        initialized.value = true
      }
    }
  }

  function reload() {
    return run(true)
  }

  function loadMore() {
    if (loading.value || !nextCursor.value) return Promise.resolve()
    return run(false)
  }

  /** API 호출 없이 목록 상태를 즉시 비운다. 진행 중인 요청은 seq 증가로 폐기된다. */
  function clearList() {
    ++seq
    items.value = []
    nextCursor.value = null
    loading.value = false
    error.value = false
    initialized.value = false
  }

  return { items, nextCursor, loading, error, initialized, reload, loadMore, clearList }
}
