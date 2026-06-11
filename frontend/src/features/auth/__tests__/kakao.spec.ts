import { describe, it, expect, beforeEach } from 'vitest'
import { buildKakaoAuthorizeUrl, consumeKakaoState, getKakaoRedirectUri } from '../kakao'

describe('kakao authorize URL', () => {
  beforeEach(() => {
    sessionStorage.clear()
  })

  it('redirect_uri는 현재 origin + 콜백 경로다', () => {
    expect(getKakaoRedirectUri()).toBe('http://localhost:3000/auth/kakao/callback')
  })

  it('authorize URL에 client_id·redirect_uri·response_type=code·state를 담는다', () => {
    const url = new URL(buildKakaoAuthorizeUrl())
    expect(url.origin).toBe('https://kauth.kakao.com')
    expect(url.pathname).toBe('/oauth/authorize')
    expect(url.searchParams.get('client_id')).toBe('test-kakao-client-id')
    expect(url.searchParams.get('redirect_uri')).toBe(
      'http://localhost:3000/auth/kakao/callback',
    )
    expect(url.searchParams.get('response_type')).toBe('code')
    // state는 콜백 대조용으로 sessionStorage에 같은 값이 저장된다
    const state = url.searchParams.get('state')
    expect(state).toBeTruthy()
    expect(consumeKakaoState()).toBe(state)
  })

  it('consumeKakaoState는 1회 대조 후 폐기한다', () => {
    buildKakaoAuthorizeUrl()
    expect(consumeKakaoState()).not.toBeNull()
    expect(consumeKakaoState()).toBeNull()
  })
})
