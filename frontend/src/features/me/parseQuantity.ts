/**
 * 재료 "수량" 단일 텍스트 ↔ { amount, unit } 변환 (영상 가져오기 #23).
 *
 * 프로토타입은 수량을 한 칸 자유 텍스트("150g"·"1/2개"·"약간")로 보여주지만,
 * 백엔드는 amount(양수 float, @Positive)·unit(문자열, max 20) 으로 분리 저장한다.
 * 표시 규약은 상세 탭(DetailRecipeTab.amountText)과 동일하게 맞춘다:
 *   amount === null → unit 만 / 그 외 → `${amount}${unit}`.
 */

export interface ParsedQuantity {
  amount: number | null
  unit: string | null
}

// 단위 최대 길이 — 백엔드 @Size(max = 20)
const UNIT_MAX = 20

/** 선행 숫자(정수·소수·a/b 분수)를 amount 로, 나머지를 unit 으로 분리한다. */
export function parseQuantity(raw: string): ParsedQuantity {
  const text = raw.trim()
  if (text === '') return { amount: null, unit: null }

  // 0) 혼합 분수 "1 1/2컵" → 정수 + 분수(amount=1.5). 단순 분수보다 먼저 시도.
  const mixed = text.match(/^(\d+)\s+(\d+)\/(\d+)\s*(.*)$/)
  if (mixed) {
    const d = Number(mixed[3])
    const amount = d === 0 ? NaN : Number(mixed[1]) + Number(mixed[2]) / d
    const unit = (mixed[4] ?? '').trim().slice(0, UNIT_MAX)
    if (!Number.isFinite(amount) || amount <= 0) return { amount: null, unit: text.slice(0, UNIT_MAX) }
    return { amount, unit: unit === '' ? null : unit }
  }

  // 1) a/b 분수  2) 정수·소수
  const match = text.match(/^(\d+\/\d+|\d+(?:\.\d+)?)\s*(.*)$/)
  if (!match) return { amount: null, unit: text.slice(0, UNIT_MAX) }

  const numToken = match[1] ?? ''
  const rest = (match[2] ?? '').trim()
  let amount: number
  if (numToken.includes('/')) {
    const [n, d] = numToken.split('/')
    amount = Number(d) === 0 ? NaN : Number(n) / Number(d)
  } else {
    amount = Number(numToken)
  }

  const unit = rest.slice(0, UNIT_MAX)
  // @Positive 위반(0·NaN) 방지 — 숫자로 못 쓰면 amount 는 비우고 원문을 단위로 둔다.
  if (!Number.isFinite(amount) || amount <= 0) {
    return { amount: null, unit: text.slice(0, UNIT_MAX) }
  }
  return { amount, unit: unit === '' ? null : unit }
}

/** { amount, unit } → 표시 텍스트. 에디터 행에 기존 재료를 채울 때 사용. */
export function formatQuantity(amount: number | null, unit: string | null): string {
  if (amount === null) return unit ?? ''
  return `${amount}${unit ?? ''}`
}
