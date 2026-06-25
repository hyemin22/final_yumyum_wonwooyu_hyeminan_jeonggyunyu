/**
 * 공용 오버레이 유틸 — BottomSheet, ChatbotLauncher 등 모든 오버레이가 공유한다.
 *
 * 단일 모듈 스코프 카운터/스택으로 중첩 오버레이를 올바르게 처리한다:
 *  - scroll-lock: acquireScrollLock/releaseScrollLock 쌍을 맞춰 호출.
 *  - ESC stack: pushEsc/popEsc — top-of-stack 핸들러만 실행.
 *
 * ⚠️ 각 오버레이 인스턴스는 반드시 release/pop을 onBeforeUnmount에서도 호출해야 한다
 *    (transition 도중 언마운트 시 count 누수 방지).
 */

// Module-level singletons — 여러 파일에서 import해도 같은 인스턴스를 공유한다.
let openCount = 0
let prevBodyOverflow: string | null = null
export const escStack: Array<() => void> = []

export function acquireScrollLock(): void {
  if (typeof document === 'undefined') return
  if (openCount === 0) {
    prevBodyOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    // #app에 inert 적용 — 배경 콘텐츠 포커스/인터랙션 차단(focus trap).
    // #overlays는 형제이므로 그대로 인터랙티브 유지.
    document.getElementById('app')?.setAttribute('inert', '')
    document.getElementById('app')?.setAttribute('aria-hidden', 'true')
  }
  openCount += 1
}

export function releaseScrollLock(): void {
  if (typeof document === 'undefined') return
  if (openCount === 0) return
  openCount -= 1
  if (openCount === 0) {
    document.body.style.overflow = prevBodyOverflow ?? ''
    prevBodyOverflow = null
    document.getElementById('app')?.removeAttribute('inert')
    document.getElementById('app')?.removeAttribute('aria-hidden')
  }
}

function topEscHandler(e: KeyboardEvent): void {
  if (e.key !== 'Escape') return
  const top = escStack[escStack.length - 1]
  if (!top) return
  e.stopPropagation()
  top()
}

export function pushEsc(handler: () => void): void {
  if (typeof document === 'undefined') return
  if (escStack.length === 0) document.addEventListener('keydown', topEscHandler)
  escStack.push(handler)
}

export function popEsc(handler: () => void): void {
  if (typeof document === 'undefined') return
  const i = escStack.lastIndexOf(handler)
  if (i >= 0) escStack.splice(i, 1)
  if (escStack.length === 0) document.removeEventListener('keydown', topEscHandler)
}
