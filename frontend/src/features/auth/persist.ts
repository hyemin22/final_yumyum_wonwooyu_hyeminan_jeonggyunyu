/**
 * auth 영속 어댑터 — 로그인 상태 유지 옵션 B (#42)
 *
 * 로그인 시 remember=true → localStorage 영속 (브라우저 닫아도 유지)
 * 로그인 시 remember=false → sessionStorage (브라우저 종료 시 만료)
 *
 * 플래그 키: localStorage 'nyam_remember'
 * pinia-persist storage 옵션에 rememberStorage를 전달한다.
 */

const REMEMBER_KEY = 'nyam_remember'

function getTarget(): Storage {
  return localStorage.getItem(REMEMBER_KEY) === '1' ? localStorage : sessionStorage
}

/** pinia-plugin-persistedstate StorageLike 인터페이스 구현 */
export const rememberStorage = {
  getItem: (key: string): string | null => {
    // 기존 localStorage에 저장된 값도 fallback으로 확인
    const local = localStorage.getItem(key)
    const session = sessionStorage.getItem(key)
    // 현재 플래그 기준으로 우선 조회, 없으면 반대쪽에서 마이그레이션
    return getTarget().getItem(key) ?? local ?? session
  },
  setItem: (key: string, value: string): void => {
    const target = getTarget()
    // 스토리지 전환 시 반대쪽 잔류 선제 제거 (remember 변경 → 이전 스토리지 복원 방지)
    const other = target === localStorage ? sessionStorage : localStorage
    other.removeItem(key)
    target.setItem(key, value)
  },
  removeItem: (key: string): void => {
    // 양쪽 모두 제거 (스토리지 전환 시 잔류 방지)
    localStorage.removeItem(key)
    sessionStorage.removeItem(key)
  },
}

/** 로그인 시 호출 — remember 플래그 설정 */
export function setRemember(remember: boolean): void {
  if (remember) {
    localStorage.setItem(REMEMBER_KEY, '1')
  } else {
    localStorage.removeItem(REMEMBER_KEY)
  }
}

/** 로그아웃 시 호출 — 플래그 초기화 */
export function clearRemember(): void {
  localStorage.removeItem(REMEMBER_KEY)
}
