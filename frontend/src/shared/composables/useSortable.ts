import { ref, getCurrentScope, onScopeDispose, type Ref } from 'vue'

/**
 * 리스트 행 순서 변경 — 포인터 드래그(주) + ↑↓ 이동(보조) 공용 컴포저블.
 *
 * 재료·조리 단계 편집(영상 가져오기 #23)에서 공유한다. 실제 배열 변형은 소비자가
 * `move(from, to)` 로 수행하고(splice), 여기서는 드래그 히트테스트와 경계 가드만 담당한다.
 * 드래그는 pointer 이벤트라 마우스·터치 공통으로 동작한다(핸들에 touch-action:none 필요).
 * 시각 전환(transition)은 컴포넌트 CSS가 prefers-reduced-motion 으로 끈다.
 */

/** 배열 from→to 이동 헬퍼(소비자가 move 콜백에서 사용). */
export function moveItem<T>(arr: T[], from: number, to: number): void {
  if (from === to || from < 0 || to < 0 || from >= arr.length || to >= arr.length) return
  const item = arr.splice(from, 1)[0]
  if (item === undefined) return
  arr.splice(to, 0, item)
}

export interface UseSortableOptions {
  /** 행들을 담은 컨테이너. 각 행은 [data-sortable-item] 으로 표시한다. */
  container: Ref<HTMLElement | null>
  /** 현재 항목 수 */
  count: () => number
  /** from→to 로 순서를 옮긴다(소비자가 배열을 splice). */
  move: (from: number, to: number) => void
}

export function useSortable(options: UseSortableOptions) {
  const { container, count, move } = options
  const draggingIndex = ref<number | null>(null)

  function rows(): HTMLElement[] {
    const el = container.value
    if (!el) return []
    return Array.from(el.querySelectorAll<HTMLElement>('[data-sortable-item]'))
  }

  // 포인터 Y가 위치한 행 인덱스 — 각 행 세로 중점 기준.
  function indexAt(clientY: number): number {
    const rs = rows()
    for (let i = 0; i < rs.length; i++) {
      const el = rs[i]
      if (!el) continue
      const r = el.getBoundingClientRect()
      if (clientY < r.top + r.height / 2) return i
    }
    return rs.length - 1
  }

  function onPointerMove(ev: PointerEvent) {
    if (draggingIndex.value === null) return
    const target = indexAt(ev.clientY)
    if (target >= 0 && target !== draggingIndex.value) {
      move(draggingIndex.value, target)
      draggingIndex.value = target
    }
  }

  function endDrag() {
    if (draggingIndex.value === null) return
    draggingIndex.value = null
    window.removeEventListener('pointermove', onPointerMove)
    window.removeEventListener('pointerup', endDrag)
    window.removeEventListener('pointercancel', endDrag)
  }

  /** 드래그 핸들 pointerdown 에서 호출. */
  function startDrag(index: number, ev: PointerEvent) {
    if (ev.button != null && ev.button !== 0) return // 주 버튼/터치만
    ev.preventDefault()
    draggingIndex.value = index
    window.addEventListener('pointermove', onPointerMove)
    window.addEventListener('pointerup', endDrag)
    window.addEventListener('pointercancel', endDrag)
  }

  // ── ↑↓ 보조(터치·키보드 접근성·정밀 보정) ──
  const canMoveUp = (i: number) => i > 0
  const canMoveDown = (i: number) => i < count() - 1
  function moveUp(i: number) {
    if (canMoveUp(i)) move(i, i - 1)
  }
  function moveDown(i: number) {
    if (canMoveDown(i)) move(i, i + 1)
  }

  if (getCurrentScope()) onScopeDispose(endDrag)

  return { draggingIndex, startDrag, moveUp, moveDown, canMoveUp, canMoveDown }
}
