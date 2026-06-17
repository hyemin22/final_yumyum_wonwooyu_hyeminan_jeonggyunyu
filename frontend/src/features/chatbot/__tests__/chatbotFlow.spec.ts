import { describe, it, expect, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia, type Pinia } from 'pinia'
import { createRouter, createMemoryHistory, type Router } from 'vue-router'
import { defineComponent, h } from 'vue'
import { RouterView } from 'vue-router'
import { server } from '@/mocks/server'
import { http, HttpResponse } from 'msw'
import { chatbotService } from '../api'
import RecipeDetailPage from '@/features/recipe/pages/RecipeDetailPage.vue'
import ChatbotPage from '../pages/ChatbotPage.vue'
import type { RecipeDetail } from '@/features/recipe/api'

/**
 * 챗봇 기능의 라우터 구동 E2E 통합 테스트 (MSW).
 *
 * 이슈 완료 기준 매핑 — 이 파일은 단위/격리 테스트가 "함께" 다루지 못하는 하나를 커버한다:
 * 레시피 상세 → FAB → 실제 ChatbotPage 진입 → 세션 생성 → 메시지 송수신, 그리고
 * 같은 경로를 통한 세션 복원.
 *
 *   test 1 ("상세→FAB→챗봇 진입→세션 생성→메시지 송수신")
 *     ↔ 완료 기준: "상세 화면에서 FAB로 챗봇에 진입하면 새 세션이 생성되고,
 *        질문을 보내면 사용자 메시지와 어시스턴트 응답이 화면에 표시된다."
 *   test 2 ("같은 경로로 세션 복원")
 *     ↔ 완료 기준: "기존 세션이 있는 레시피로 챗봇에 진입하면, 이전 대화가
 *        오래된→최신 순으로 복원되어 보인다."
 *
 * 이미 다른 곳에서 커버됨(중복 금지):
 *   - composables/__tests__/useChatSession.spec.ts : 세션 생성/복원, loadOlder prepend,
 *     send happy/502+retry/409/길이·공백 가드, recipeId 변경 레이스 — 컴포저블 단위.
 *   - pages/__tests__/ChatbotPage.spec.ts : 빈 상태, 히스토리 복원, send happy +
 *     sending 중 컴포저 비활성, 오류 상태 — 페이지 격리 마운트.
 *   - recipe/pages/__tests__/RecipeDetailPage.spec.ts : FAB 클릭이 recipe-chat 라우트로
 *     이동(챗 컴포넌트는 STUB).
 * 여기서는 위를 격리로 재검증하지 않고, 실제 ChatbotPage를 라우터로 연결한 통합 경로만 본다.
 */

const BASE = 'http://localhost:3000'

const DETAIL: RecipeDetail = {
  id: 9,
  title: '비빔국수 비법 공개',
  source: 'youtube',
  source_url: 'https://www.youtube.com/watch?v=JALXIHKui7U',
  thumbnail_url: 'https://i.ytimg.com/vi/JALXIHKui7U/hqdefault.jpg',
  duration_sec: 491,
  cook_minutes: 15,
  difficulty: 'easy',
  save_count: 24,
  status: 'live',
  nutrition: { kcal: 510, carb_g: 88, protein_g: 14, fat_g: 10 },
  uploader: null,
  tags: ['면', '간단'],
  ingredients: [
    { id: 1, name: '소면', amount: 150, unit: 'g', order_idx: 1 },
    { id: 2, name: '고추장', amount: 1.5, unit: '큰술', order_idx: 2 },
  ],
  steps: [
    { id: 1, order_idx: 1, text: '양념장을 만든다.' },
    { id: 2, order_idx: 2, text: '소면을 삶는다.' },
  ],
  is_saved: false,
  is_owner: false,
  created_at: '2026-06-01T00:00:00',
  updated_at: '2026-06-01T00:00:00',
}

/**
 * 실제 RouterView 호스트 — FAB 클릭이 라우트를 바꾸면 RecipeDetailPage → ChatbotPage가
 * 실제로 스왑된다(격리 마운트가 아니라 라우터 구동 경로). 두 라우트 모두 props:true 이며
 * RecipeDetailPage.spec.ts의 makeRouter 구조를 그대로 따른다.
 */
function makeRouter(): Router {
  return createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/feed', name: 'feed', component: { template: '<div/>' } },
      { path: '/recipes/:id', name: 'recipe-detail', component: RecipeDetailPage, props: true },
      { path: '/recipes/:id/chat', name: 'recipe-chat', component: ChatbotPage, props: true },
    ],
  })
}

const Host = defineComponent({
  name: 'RouterHost',
  setup() {
    return () => h(RouterView)
  },
})

/**
 * 비동기 정착 헬퍼 — http 요청 인터셉터가 auth store를 동적 import(await)하고
 * MSW node 트랜스포트가 실제 매크로태스크에 응답하므로 flushPromises 루프로는 부족하다.
 * 기존 챗봇/auth 페이지 테스트(ChatbotPage·EmailLoginPage)와 동일하게 짧은 실타이머로
 * 대기한다(가짜 타이머 미사용 — 결정적).
 *
 * 먼저 마이크로태스크(동적 import·axios 체인)를 flushPromises로 비운 뒤 짧은 실타이머를
 * 여러 번 돌려 MSW node 매크로태스크 응답을 정착시킨다. 단일 긴 sleep 대신 짧은 틱을
 * 반복해, 같은 스레드풀에서 병렬 실행되는 다른 파일의 타이밍 예산(디바운스 등)과의
 * 경합(실타이머 부하)을 줄인다 — 그래도 결정성은 flushPromises가 보장한다.
 */
async function settle(ticks = 3) {
  for (let i = 0; i < ticks; i++) {
    await flushPromises()
    await new Promise((r) => setTimeout(r, 10))
  }
  await flushPromises()
}

/** 라우트(/recipes/:id)에서 호스트를 마운트하고 상세 데이터가 정착할 때까지 대기. */
async function mountAt(router: Router, pinia: Pinia, path: string) {
  await router.push(path)
  await router.isReady()
  const wrapper = mount(Host, { global: { plugins: [router, pinia] } })
  await settle()
  return wrapper
}

/** 세션 생성 후 user 턴들을 전송해 히스토리를 시드한다(handler가 user+assistant 쌍을 append). */
async function seedHistory(recipeId: number, userMessages: string[]) {
  const session = await chatbotService.getOrCreateSession(recipeId)
  for (const content of userMessages) {
    await chatbotService.sendMessage(session.id, content)
  }
}

describe('챗봇 라우터 구동 통합 흐름', () => {
  let pinia: Pinia

  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('상세→FAB→실제 ChatbotPage 진입→세션 생성→메시지 송수신', async () => {
    // 상세 GET은 전역 핸들러가 아니므로 테스트에서 등록(챗봇 핸들러는 전역 handlers.ts).
    server.use(http.get(`${BASE}/recipes/9`, () => HttpResponse.json(DETAIL)))

    const router = makeRouter()
    const wrapper = await mountAt(router, pinia, '/recipes/9')

    // 상세가 로드되어 FAB가 렌더됨(FAB는 detail 로드 분기에서만 나온다).
    expect(wrapper.text()).toContain('비빔국수 비법 공개')

    // FAB 클릭 → recipe-chat 라우트로 이동 → RouterView가 실제 ChatbotPage로 스왑.
    const fab = wrapper.findAll('button').find((b) => b.attributes('aria-label') === '레시피 챗봇 열기')
    expect(fab).toBeTruthy()
    await fab!.trigger('click')
    await settle() // 네비게이션 + ChatbotPage 마운트 + enter()(세션 생성·히스토리 GET) 정착

    expect(router.currentRoute.value.name).toBe('recipe-chat')
    expect(router.currentRoute.value.params.id).toBe('9')

    // 새 세션 — 빈 상태 안내가 보인다.
    expect(wrapper.text()).toContain('이 레시피에 대해 무엇이든 물어보세요')

    // 컴포저 textarea에 입력하고 form submit으로 전송.
    const textarea = wrapper.get('textarea[aria-label="메시지 입력"]')
    await textarea.setValue('이 레시피 매운맛 조절 어떻게 해요?')
    await wrapper.get('form').trigger('submit')
    await settle() // 낙관적 push + POST(어시스턴트 응답) 정착

    // 사용자 버블 + 어시스턴트 응답 버블이 모두 렌더됐는지 확인.
    const texts = wrapper.findAll('ul > li').map((b) => b.text())
    expect(texts).toContain('이 레시피 매운맛 조절 어떻게 해요?')
    expect(texts).toContain('(모의 응답) 이 레시피 매운맛 조절 어떻게 해요?')

    // 빈 상태 안내는 사라진다.
    expect(wrapper.text()).not.toContain('이 레시피에 대해 무엇이든 물어보세요')
  })

  it('기존 세션이 있는 레시피로 진입 시 이전 대화가 오래된→최신 순으로 복원된다', async () => {
    // 마운트 전에 실제 chatbotService로 세션+히스토리를 시드 — stateful mock이 보존한다.
    await seedHistory(9, ['첫 질문', '둘째 질문'])

    server.use(http.get(`${BASE}/recipes/9`, () => HttpResponse.json(DETAIL)))

    const router = makeRouter()
    const wrapper = await mountAt(router, pinia, '/recipes/9')
    expect(wrapper.text()).toContain('비빔국수 비법 공개')

    // FAB로 같은 경로(상세→챗봇)를 통해 진입.
    const fab = wrapper.findAll('button').find((b) => b.attributes('aria-label') === '레시피 챗봇 열기')
    await fab!.trigger('click')
    await settle() // 네비게이션 + ChatbotPage enter()(기존 세션 재사용 + 히스토리 복원)

    expect(router.currentRoute.value.name).toBe('recipe-chat')

    // 새 세션이 아니므로 빈 상태 안내가 없고, 시드한 2쌍(메시지 4개)이 복원된다.
    expect(wrapper.text()).not.toContain('이 레시피에 대해 무엇이든 물어보세요')

    const texts = wrapper.findAll('ul > li').map((b) => b.text())
    expect(texts).toEqual([
      '첫 질문',
      '(모의 응답) 첫 질문',
      '둘째 질문',
      '(모의 응답) 둘째 질문',
    ])
  })
})
