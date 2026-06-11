import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { createRouter, createWebHistory } from 'vue-router'
import { redirectToKakaoAuthorize } from '@/features/auth/kakao'
import IntroPage from '../IntroPage.vue'

// jsdom의 location.assign은 모킹 불가 — redirect 헬퍼를 모듈 모킹으로 대체
vi.mock('@/features/auth/kakao', () => ({
  redirectToKakaoAuthorize: vi.fn<() => void>(),
}))

function makeRouter() {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/', name: 'intro', component: IntroPage },
      { path: '/auth/login', name: 'auth-login', component: { template: '<div/>' } },
      { path: '/auth/signup', name: 'auth-signup', component: { template: '<div/>' } },
    ],
  })
}

describe('IntroPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('카카오 CTA 클릭 시 kauth authorize redirect를 호출한다', async () => {
    const router = makeRouter()
    await router.push('/')
    const wrapper = mount(IntroPage, { global: { plugins: [router] } })

    const kakaoButton = wrapper.findAll('button').find((b) => b.text().includes('카카오'))
    await kakaoButton!.trigger('click')

    expect(redirectToKakaoAuthorize).toHaveBeenCalledTimes(1)
  })
})
