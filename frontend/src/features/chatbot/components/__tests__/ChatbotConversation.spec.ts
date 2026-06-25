import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import { http, HttpResponse } from 'msw'
import { server } from '@/mocks/server'
import { chatbotService } from '../../api'
import ChatbotConversation from '../ChatbotConversation.vue'

const BASE = 'http://localhost:3000'

/**
 * ChatbotConversation 격리 마운트 테스트 — 구 ChatbotPage.spec.ts 단언 이전.
 *
 * 상위(ChatbotLauncher)가 recipeId를 숫자로 보장하므로
 * 비숫자 문자열 파싱 테스트(foo/bar)는 불필요 — recipeId: null 분기만 검증.
 */

function settle(ms = 30) {
  return new Promise((r) => setTimeout(r, ms))
}

async function seedHistory(recipeId: number, userMessages: string[]) {
  const session = await chatbotService.getOrCreateSession(recipeId)
  for (const content of userMessages) {
    await chatbotService.sendMessage(session.id, content)
  }
}

describe('ChatbotConversation', () => {
  it('새 레시피 → enter 후 빈 상태 안내가 보이고 컴포저는 활성', async () => {
    const wrapper = mount(ChatbotConversation, { props: { recipeId: 1 } })
    await settle()

    expect(wrapper.text()).toContain('이 레시피에 대해 무엇이든 물어보세요')
    const textarea = wrapper.get('textarea[aria-label="메시지 입력"]')
    expect((textarea.element as HTMLTextAreaElement).disabled).toBe(false)
  })

  it('복원된 히스토리 → 버블이 오래된→최신 순으로 렌더', async () => {
    await seedHistory(7, ['첫 질문', '둘째 질문'])

    const wrapper = mount(ChatbotConversation, { props: { recipeId: 7 } })
    await settle()

    expect(wrapper.text()).not.toContain('이 레시피에 대해 무엇이든 물어보세요')

    const bubbles = wrapper.findAll('ul > li')
    const texts = bubbles.map((b) => b.text())
    expect(texts).toEqual([
      '첫 질문',
      '(모의 응답) 첫 질문',
      '둘째 질문',
      '(모의 응답) 둘째 질문',
    ])
  })

  it('전송 성공 → 어시스턴트 응답이 나타나고, sending 동안 컴포저 비활성→재활성', async () => {
    let release!: () => void
    const gate = new Promise<void>((resolve) => {
      release = resolve
    })
    server.use(
      http.post(`${BASE}/chat/sessions/:sid/messages`, async () => {
        await gate
        return HttpResponse.json({
          role: 'assistant',
          content: '(모의 응답) 안녕',
          created_at: '2026-06-10T13:01:00',
        })
      }),
    )

    const wrapper = mount(ChatbotConversation, { props: { recipeId: 1 } })
    await settle()

    const textarea = wrapper.get('textarea[aria-label="메시지 입력"]')
    await textarea.setValue('안녕')
    await wrapper.get('form').trigger('submit')
    await settle()

    expect((textarea.element as HTMLTextAreaElement).disabled).toBe(true)
    expect(wrapper.text()).toContain('안녕')

    release()
    await settle()

    expect((textarea.element as HTMLTextAreaElement).disabled).toBe(false)
    expect(wrapper.text()).toContain('(모의 응답) 안녕')
  })

  it('recipeId=null → not-found UI, 챗 세션 요청 없음', async () => {
    let sessionRequested = false
    server.use(
      http.post(`${BASE}/recipes/:id/chat`, () => {
        sessionRequested = true
        return HttpResponse.json({ id: 1, recipe_id: 1, created_at: '' })
      }),
    )

    const wrapper = mount(ChatbotConversation, { props: { recipeId: null } })
    await settle()

    expect(wrapper.text()).toContain('레시피를 찾을 수 없어요.')
    expect(wrapper.find('textarea[aria-label="메시지 입력"]').exists()).toBe(false)
    expect(sessionRequested).toBe(false)
  })

  it('초기 진입 실패 → 오류 UI + 재시도 컨트롤 노출', async () => {
    server.use(
      http.post(`${BASE}/recipes/:id/chat`, () => HttpResponse.error()),
    )

    const wrapper = mount(ChatbotConversation, { props: { recipeId: 1 } })
    await settle()

    expect(wrapper.text()).toContain('대화를 불러오지 못했습니다.')
    const retryBtn = wrapper.findAll('button').find((b) => b.text() === '다시 시도')
    expect(retryBtn).toBeTruthy()
    expect(wrapper.find('textarea[aria-label="메시지 입력"]').exists()).toBe(false)
  })
})
