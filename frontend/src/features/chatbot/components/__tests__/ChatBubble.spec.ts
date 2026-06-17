/**
 * ChatBubble.spec.ts — 단일 메시지 버블 단위 테스트.
 *
 * 검증:
 *   ① 실패 메시지는 "재시도" 버튼을 노출한다.
 *   ② sendBusy=true(다른 전송 진행 중)면 재시도 버튼이 비활성이다 — single-flight 상태에서
 *      클릭이 조용한 no-op이 되는 것을 UI에서 막는다.
 */
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import ChatBubble from '../ChatBubble.vue'
import type { ChatMessageVM } from '../../composables/useChatSession'

function failedMessage(): ChatMessageVM {
  return { key: 1, role: 'user', content: '실패한 메시지', created_at: '', status: 'failed' }
}

function retryButton(wrapper: ReturnType<typeof mount>) {
  return wrapper.findAll('button').find((b) => b.text() === '재시도')
}

describe('ChatBubble — 재시도 버튼', () => {
  it('실패 메시지면 재시도 버튼을 노출한다(기본: 활성)', () => {
    const wrapper = mount(ChatBubble, { props: { message: failedMessage() } })
    const btn = retryButton(wrapper)
    expect(btn).toBeTruthy()
    expect(btn!.attributes('disabled')).toBeUndefined()
  })

  it('sendBusy=true면 재시도 버튼이 비활성이다', () => {
    const wrapper = mount(ChatBubble, { props: { message: failedMessage(), sendBusy: true } })
    expect(retryButton(wrapper)!.attributes('disabled')).toBeDefined()
  })
})
