import { describe, it, expect, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia, type Pinia } from 'pinia'
import { server } from '@/mocks/server'
import { http, HttpResponse } from 'msw'
import { chatbotService } from '../api'
import ChatbotLauncher from '../components/ChatbotLauncher.vue'

// Teleport를 인라인 렌더해 wrapper.find()가 동작하게 한다(bottomSheet.layer.spec.ts 패턴).
const TeleportStub = { template: '<slot />' }

/**
 * 챗봇 기능 통합 흐름 테스트 (MSW).
 *
 * 리팩토링 후 ChatbotLauncher(FAB+패널)를 직접 마운트해 검증한다:
 *   test 1: FAB 클릭 → 패널 open → 새 세션 → 메시지 송수신
 *   test 2: 기존 세션이 있는 recipeId → 패널 open → 이전 대화 복원
 *
 * router 네비게이션은 더 이상 없음 — 모달 내부 동작만 검증.
 */

const BASE = 'http://localhost:3000'

/**
 * 비동기 정착 헬퍼 — MSW node 트랜스포트가 실제 매크로태스크로 응답하므로
 * flushPromises 루프로는 부족하다. 짧은 실타이머로 정착.
 */
async function settle(ticks = 3) {
  for (let i = 0; i < ticks; i++) {
    await flushPromises()
    await new Promise((r) => setTimeout(r, 10))
  }
  await flushPromises()
}

/** 세션 생성 후 user 턴들을 전송해 히스토리를 시드한다. */
async function seedHistory(recipeId: number, userMessages: string[]) {
  const session = await chatbotService.getOrCreateSession(recipeId)
  for (const content of userMessages) {
    await chatbotService.sendMessage(session.id, content)
  }
}

describe('챗봇 통합 흐름 (ChatbotLauncher)', () => {
  let pinia: Pinia

  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('FAB 클릭 → 패널 open → 세션 생성 → 메시지 송수신', async () => {
    const wrapper = mount(ChatbotLauncher, {
      props: { recipeId: 9 },
      global: {
        plugins: [pinia],
        stubs: { Teleport: TeleportStub },
      },
    })

    // 초기: 패널 닫힌 상태 — dialog 없음
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false)

    // FAB 클릭 → 패널 열림
    const fab = wrapper.find('[aria-label="츄츄츄에게 질문하기"]')
    expect(fab.exists()).toBe(true)
    await fab.trigger('click')
    await settle()

    // 패널 dialog 렌더됨
    expect(wrapper.find('[role="dialog"]').exists()).toBe(true)

    // 새 세션 — 빈 상태 안내
    expect(wrapper.text()).toContain('이 레시피에 대해 무엇이든 물어보세요')

    // 메시지 전송
    const textarea = wrapper.find('textarea[aria-label="메시지 입력"]')
    await textarea.setValue('이 레시피 매운맛 조절 어떻게 해요?')
    await wrapper.find('form').trigger('submit')
    await settle()

    const bubbles = wrapper.findAll('ul > li').map((b) => b.text())
    expect(bubbles).toContain('이 레시피 매운맛 조절 어떻게 해요?')
    expect(bubbles).toContain('(모의 응답) 이 레시피 매운맛 조절 어떻게 해요?')
    expect(wrapper.text()).not.toContain('이 레시피에 대해 무엇이든 물어보세요')
  })

  it('기존 세션이 있는 recipeId → 패널 open 시 이전 대화 복원', async () => {
    await seedHistory(9, ['첫 질문', '둘째 질문'])

    const wrapper = mount(ChatbotLauncher, {
      props: { recipeId: 9 },
      global: {
        plugins: [pinia],
        stubs: { Teleport: TeleportStub },
      },
    })

    const fab = wrapper.find('[aria-label="츄츄츄에게 질문하기"]')
    await fab.trigger('click')
    await settle()

    expect(wrapper.text()).not.toContain('이 레시피에 대해 무엇이든 물어보세요')

    const texts = wrapper.findAll('ul > li').map((b) => b.text())
    expect(texts).toEqual([
      '첫 질문',
      '(모의 응답) 첫 질문',
      '둘째 질문',
      '(모의 응답) 둘째 질문',
    ])
  })

  it('닫기 버튼 → 패널 close', async () => {
    const wrapper = mount(ChatbotLauncher, {
      props: { recipeId: 9 },
      global: {
        plugins: [pinia],
        stubs: { Teleport: TeleportStub },
      },
    })

    await wrapper.find('[aria-label="츄츄츄에게 질문하기"]').trigger('click')
    await settle()
    expect(wrapper.find('[role="dialog"]').exists()).toBe(true)

    await wrapper.find('[aria-label="닫기"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false)
  })

  it('FAB aria-expanded 상태 반영', async () => {
    const wrapper = mount(ChatbotLauncher, {
      props: { recipeId: 9 },
      global: {
        plugins: [pinia],
        stubs: { Teleport: TeleportStub },
      },
    })

    const fab = wrapper.find('[aria-label="츄츄츄에게 질문하기"]')
    expect(fab.attributes('aria-expanded')).toBe('false')

    await fab.trigger('click')
    await flushPromises()
    expect(fab.attributes('aria-expanded')).toBe('true')
  })
})
