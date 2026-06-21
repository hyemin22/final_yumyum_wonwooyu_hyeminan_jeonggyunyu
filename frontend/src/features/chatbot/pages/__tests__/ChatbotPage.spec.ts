import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import { http, HttpResponse } from 'msw'
import { server } from '@/mocks/server'
import { chatbotService } from '../../api'
import ChatbotPage from '../ChatbotPage.vue'

const BASE = 'http://localhost:3000'

/**
 * 페이지는 router/pinia를 쓰지 않으므로(제목은 라우트 meta에 위임, 네비게이션 없음)
 * props만으로 마운트한다. http 인터셉터는 pinia 미활성 시 토큰 주입을 조용히 건너뛰고,
 * MSW 챗봇 핸들러는 인증을 검사하지 않으므로 토큰 없이 요청이 성공한다.
 */
function mountPage(id: string) {
  return mount(ChatbotPage, { props: { id } })
}

/**
 * 비동기 흐름(enter의 getOrCreateSession→getMessages, send의 POST)을 정착시킨다.
 * http 요청 인터셉터가 auth store를 동적 import(await)하고 MSW node 트랜스포트가
 * 실제 매크로태스크에 응답하므로, flushPromises 루프로는 부족하다 — 코드베이스의
 * 기존 페이지 테스트(EmailLoginPage·GoalStepPage)와 동일하게 짧은 실타이머로 대기한다.
 * (가짜 타이머는 쓰지 않으며 — 결정적이다.)
 */
function settle(ms = 30) {
  return new Promise((r) => setTimeout(r, ms))
}

/** 세션 생성 후 user 턴들을 전송해 히스토리를 시드한다(handler가 user+assistant 쌍을 append). */
async function seedHistory(recipeId: number, userMessages: string[]) {
  const session = await chatbotService.getOrCreateSession(recipeId)
  for (const content of userMessages) {
    await chatbotService.sendMessage(session.id, content)
  }
}

describe('ChatbotPage', () => {
  it('새 레시피 → enter 후 빈 상태 안내가 보이고 컴포저는 활성', async () => {
    const wrapper = mountPage('1')
    await settle()

    expect(wrapper.text()).toContain('이 레시피에 대해 무엇이든 물어보세요')
    // 컴포저 textarea는 sending/loading이 아니므로 활성
    const textarea = wrapper.get('textarea[aria-label="메시지 입력"]')
    expect((textarea.element as HTMLTextAreaElement).disabled).toBe(false)
  })

  it('복원된 히스토리 → 버블이 오래된→최신 순으로 렌더', async () => {
    await seedHistory(7, ['첫 질문', '둘째 질문'])

    const wrapper = mountPage('7')
    await settle()

    // user→assistant 쌍 2개 = 메시지 4개. 안내 문구는 사라진다.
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
    // sending 동안 disabled를 관찰하기 위해 POST 응답을 수동 해제(deferred)한다.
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

    const wrapper = mountPage('1')
    await settle() // enter 완료

    const textarea = wrapper.get('textarea[aria-label="메시지 입력"]')
    await textarea.setValue('안녕')
    await wrapper.get('form').trigger('submit')
    await settle() // 낙관적 push + sending=true 반영(POST는 gate에서 대기)

    expect((textarea.element as HTMLTextAreaElement).disabled).toBe(true)
    // 사용자 낙관적 메시지가 즉시 표시
    expect(wrapper.text()).toContain('안녕')

    release()
    await settle() // 어시스턴트 응답 정착

    expect((textarea.element as HTMLTextAreaElement).disabled).toBe(false)
    expect(wrapper.text()).toContain('(모의 응답) 안녕')
  })

  it('비숫자 id → not-found UI가 보이고 챗 세션 요청을 보내지 않는다', async () => {
    // 세션 get-or-create 엔드포인트가 호출되는지 스파이한다. 비숫자 id는 NaN 요청을
    // 쏘면 안 되므로(상세 페이지와 동일 가드), 핸들러는 호출되지 않아야 한다.
    let sessionRequested = false
    server.use(
      http.post(`${BASE}/recipes/:id/chat`, () => {
        sessionRequested = true
        return HttpResponse.json({ id: 1, recipe_id: 1, created_at: '' })
      }),
    )

    const wrapper = mountPage('foo')
    await settle()

    // not-found 문구가 보이고, 챗 UI(컴포저)는 렌더되지 않는다.
    expect(wrapper.text()).toContain('레시피를 찾을 수 없어요.')
    expect(wrapper.find('textarea[aria-label="메시지 입력"]').exists()).toBe(false)
    // 세션 엔드포인트로 어떤 요청도 가지 않았다.
    expect(sessionRequested).toBe(false)
  })

  it('초기 진입 실패 → 오류 UI + 재시도 컨트롤 노출', async () => {
    server.use(
      http.post(`${BASE}/recipes/:id/chat`, () => HttpResponse.error()),
    )

    const wrapper = mountPage('1')
    await settle()

    expect(wrapper.text()).toContain('대화를 불러오지 못했습니다.')
    const retryBtn = wrapper
      .findAll('button')
      .find((b) => b.text() === '다시 시도')
    expect(retryBtn).toBeTruthy()
    // 오류 상태에선 컴포저가 렌더되지 않는다(목록·컴포저는 로드 완료 분기에서만).
    expect(wrapper.find('textarea[aria-label="메시지 입력"]').exists()).toBe(false)
  })
})
