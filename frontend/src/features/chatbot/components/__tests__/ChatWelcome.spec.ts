/**
 * ChatWelcome.spec.ts — 환영 화면 단위 테스트.
 *
 * 검증:
 *   ① 필수 안내 문구("이 레시피에 대해 무엇이든 물어보세요")를 렌더한다
 *      (ChatbotPage 빈 상태 테스트가 이 텍스트에 의존).
 *   ② 추천질문 칩이 1개 이상 렌더된다.
 *   ③ 칩 클릭 시 pick emit — 비어 있지 않은 문자열.
 */
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import ChatWelcome from '../ChatWelcome.vue'

describe('ChatWelcome', () => {
  it('필수 안내 문구를 렌더한다', () => {
    const wrapper = mount(ChatWelcome)
    expect(wrapper.text()).toContain('이 레시피에 대해 무엇이든 물어보세요')
  })

  it('추천질문 칩이 1개 이상 렌더된다', () => {
    const wrapper = mount(ChatWelcome)
    const chips = wrapper.findAll('button[type="button"]')
    expect(chips.length).toBeGreaterThan(0)
  })

  it('칩 클릭 시 비어 있지 않은 문자열로 pick emit', async () => {
    const wrapper = mount(ChatWelcome)
    const chips = wrapper.findAll('button[type="button"]')
    await chips[0].trigger('click')
    const emitted = wrapper.emitted('pick')
    expect(emitted).toBeTruthy()
    const picked = emitted![0][0] as string
    expect(picked.length).toBeGreaterThan(0)
  })
})
