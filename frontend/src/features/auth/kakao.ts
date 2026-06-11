const KAKAO_AUTHORIZE_URL = 'https://kauth.kakao.com/oauth/authorize'
const KAKAO_STATE_KEY = 'kakao_oauth_state'

// 카카오는 authorize 시점과 토큰 교환 시점의 redirect_uri가 일치해야 한다(KOE 에러) —
// 두 호출 모두 이 함수를 단일 출처로 사용한다.
export function getKakaoRedirectUri(): string {
  return `${window.location.origin}/auth/kakao/callback`
}

export function buildKakaoAuthorizeUrl(): string {
  const clientId = import.meta.env.VITE_KAKAO_CLIENT_ID
  if (!clientId) throw new Error('VITE_KAKAO_CLIENT_ID가 비어 있다 — .env 설정을 확인할 것')
  // state: 이 브라우저(탭)에서 시작한 authorize 응답인지 콜백에서 대조 — login CSRF 방어
  const state = crypto.randomUUID()
  sessionStorage.setItem(KAKAO_STATE_KEY, state)
  const params = new URLSearchParams({
    client_id: clientId,
    redirect_uri: getKakaoRedirectUri(),
    response_type: 'code',
    state,
  })
  return `${KAKAO_AUTHORIZE_URL}?${params}`
}

/** 콜백 1회 대조 후 즉시 폐기 — 같은 state의 재사용을 막는다 */
export function consumeKakaoState(): string | null {
  const state = sessionStorage.getItem(KAKAO_STATE_KEY)
  sessionStorage.removeItem(KAKAO_STATE_KEY)
  return state
}

// jsdom의 location은 모킹 불가 — 페이지 spec은 이 함수를 모듈 모킹으로 대체한다
export function redirectToKakaoAuthorize(): void {
  window.location.assign(buildKakaoAuthorizeUrl())
}
