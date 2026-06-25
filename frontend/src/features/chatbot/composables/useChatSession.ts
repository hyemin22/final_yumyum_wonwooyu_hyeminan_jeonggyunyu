import { ref, toValue, watch, type MaybeRefOrGetter } from 'vue'
import {
  chatbotService,
  CHAT_CONTENT_MAX_LENGTH,
  type ChatMessage,
  type ChatRole,
} from '../api'
import { isApiError } from '@/shared/services/http'

/** 낙관적 사용자 메시지의 전송 상태. 히스토리·어시스턴트 메시지는 항상 'sent'. */
export type ChatMessageStatus = 'sending' | 'failed' | 'sent'

/**
 * 화면 렌더용 메시지 view-model.
 * - key: 클라이언트가 부여한 단조 증가 식별자 — created_at은 충돌(같은 분)할 수 있어
 *   v-for 안정 key로 부적합하므로 별도 카운터를 쓴다.
 * - created_at: 서버 권위 타임스탬프. 낙관적 사용자 메시지는 서버 응답 전이라 빈 문자열이며,
 *   새로고침 시 서버가 채운 값으로 대체된다. 컴포저블은 Date.now()/new Date()를 호출하지
 *   않는다(런타임 비결정성·테스트 안정성 보장).
 */
export interface ChatMessageVM {
  key: number
  role: ChatRole
  content: string
  created_at: string
  status: ChatMessageStatus
}

/** send()가 클라이언트 가드(빈/길이초과)로 거절될 때 던지는 분류 가능한 오류. */
export class ChatContentError extends Error {
  readonly reason: 'empty' | 'too_long'
  constructor(reason: 'empty' | 'too_long') {
    super(reason === 'empty' ? '내용을 입력해주세요.' : `최대 ${CHAT_CONTENT_MAX_LENGTH}자까지 입력할 수 있습니다.`)
    this.name = 'ChatContentError'
    this.reason = reason
  }
}

/** 전송 실패 분류 — UI가 재시도 안내·검증 안내를 구분하기 위한 힌트. */
export type SendFailureKind = 'in_progress' | 'failed' | 'validation'

/**
 * 레시피 AI 챗 세션의 모든 데이터 로직을 캡슐화한다.
 * UI 컴포넌트는 반환된 상태·액션만 소비하고 데이터 로직을 갖지 않는다.
 *
 * 정렬 불변식: messages는 항상 오래된→최신(top→bottom). 히스토리는 prepend, 새 턴은 append.
 * 레이스 가드: enter()마다 seq를 증가시키고, 늦게 도착한 이전 recipe의 응답은 폐기한다
 *   (useCursorList의 seq 가드 아이디어 차용 — 단, append/prepend 흐름이 달라 재사용하지 않는다).
 */
export function useChatSession(recipeId: MaybeRefOrGetter<number>) {
  const messages = ref<ChatMessageVM[]>([])
  const loading = ref(false)
  const error = ref(false)
  const sending = ref(false)
  const loadingOlder = ref(false)
  const hasMore = ref(false)
  const initialized = ref(false)
  // 마지막 send/retry 결과 힌트 — UI가 재시도·검증 안내를 구분하기 위한 분류 결과.
  // null = 오류 없음, 'content' = 클라이언트 가드(빈/길이), 그 외는 서버/네트워크 분류.
  const lastSendFailure = ref<'content' | SendFailureKind | null>(null)

  // 세션·커서는 enter()마다 새로 캡처된다. loadOlder/send는 현재 세션을 사용한다.
  let sessionId: number | null = null
  let nextCursor: string | null = null
  // enter() 레이스 가드 — recipeId 변경 시 이전 응답 폐기
  let enterSeq = 0
  // v-for 안정 key 생성용 단조 카운터
  let keySeq = 0

  function nextKey(): number {
    return ++keySeq
  }

  function toVM(msg: ChatMessage): ChatMessageVM {
    return {
      key: nextKey(),
      role: msg.role,
      content: msg.content,
      created_at: msg.created_at,
      status: 'sent',
    }
  }

  /**
   * 세션 get-or-create 후 첫 히스토리 페이지(최신)를 로드한다.
   * recipeId 변경 시 재호출되며, 늦게 도착한 이전 응답은 seq로 폐기한다.
   */
  async function enter(): Promise<void> {
    const mySeq = ++enterSeq
    const id = toValue(recipeId)
    // 세대 토큰 교체 즉시(첫 await 이전) 세션 스코프 상태를 동기 리셋한다.
    // recipeId 전환 시 이전 챗과 진행 중 op의 플래그를 곧바로 비워, 늦게 도착한
    // 이전 세션의 응답이 새 세션 목록을 오염시키지 못하게 한다.
    sessionId = null
    nextCursor = null
    hasMore.value = false
    messages.value = []
    sending.value = false
    loadingOlder.value = false
    lastSendFailure.value = null
    loading.value = true
    error.value = false
    // recipeId 전환으로 재진입할 때 initialized를 false로 되돌려, 새 히스토리가 도착하기 전
    // 페이지의 `loading && !initialized` 초기 로딩이 다시 보이게 한다(빈 상태 깜빡임 방지).
    // finally에서 같은 세대일 때 다시 true로 정착한다.
    initialized.value = false
    try {
      const session = await chatbotService.getOrCreateSession(id)
      if (mySeq !== enterSeq) return
      const page = await chatbotService.getMessages(session.id)
      if (mySeq !== enterSeq) return
      sessionId = session.id
      nextCursor = page.next_cursor
      hasMore.value = page.next_cursor !== null
      // 페이지 내부는 오래된→최신 순이므로 그대로 표시 순서가 된다.
      messages.value = page.items.map(toVM)
    } catch {
      if (mySeq !== enterSeq) return
      error.value = true
      sessionId = null
      nextCursor = null
      hasMore.value = false
      messages.value = []
    } finally {
      if (mySeq === enterSeq) {
        loading.value = false
        initialized.value = true
      }
    }
  }

  /**
   * 더 오래된 메시지 페이지를 로드해 기존 messages 위에 prepend 한다(single-flight).
   * 반환 페이지는 오래된→최신이므로 통째로 현재 목록 앞에 붙인다.
   */
  async function loadOlder(): Promise<void> {
    if (loadingOlder.value || !hasMore.value || sessionId === null || nextCursor === null) return
    const mySeq = enterSeq
    const sid = sessionId
    const cursor = nextCursor
    loadingOlder.value = true
    try {
      const page = await chatbotService.getMessages(sid, { cursor })
      // recipeId가 바뀌어 enter가 다시 돌았다면 이 응답은 폐기한다.
      if (mySeq !== enterSeq) return
      messages.value = [...page.items.map(toVM), ...messages.value]
      nextCursor = page.next_cursor
      hasMore.value = page.next_cursor !== null
    } catch {
      // 페이지 로드 실패는 조용히 무시 — 기존 목록·커서를 보존해 재시도 가능하게 둔다.
    } finally {
      if (mySeq === enterSeq) loadingOlder.value = false
    }
  }

  /**
   * 사용자 메시지를 전송하고 어시스턴트 응답을 받는 핵심 흐름.
   * @param vmKey 재시도 시 교체할 기존 실패 메시지의 key(있으면 그 자리에 낙관적 메시지를 둔다).
   */
  async function sendInternal(rawContent: string, vmKey?: number): Promise<void> {
    const content = rawContent.trim()
    // 1. 클라이언트 가드 — API 호출 없이 거절, 아무것도 push하지 않는다.
    if (content.length === 0) {
      lastSendFailure.value = 'content'
      throw new ChatContentError('empty')
    }
    if (content.length > CHAT_CONTENT_MAX_LENGTH) {
      lastSendFailure.value = 'content'
      throw new ChatContentError('too_long')
    }
    // 2. single-flight — 진행 중이면 무시(백엔드 409 CHAT_IN_PROGRESS를 구조적으로 차단).
    // 컴포저는 sending/loading 동안 전송 컨트롤을 반드시 비활성화해야 한다 — 그래야
    // 사용자 입력이 조용히 버려지지 않는다.
    if (sending.value) return
    // 세션 미준비 — single-flight 가드와 동일하게 조용한 no-op(유효 입력을 오분류하지 않음).
    if (sessionId === null) return
    lastSendFailure.value = null

    const sid = sessionId
    const mySeq = enterSeq
    // 3. 낙관적 사용자 메시지 — 재시도면 기존 실패 항목을 교체, 아니면 바닥에 push.
    const optimistic: ChatMessageVM = {
      key: nextKey(),
      role: 'user',
      content,
      created_at: '',
      status: 'sending',
    }
    if (vmKey !== undefined) {
      const idx = messages.value.findIndex((m) => m.key === vmKey)
      if (idx !== -1) messages.value.splice(idx, 1, optimistic)
      else messages.value.push(optimistic)
    } else {
      messages.value.push(optimistic)
    }
    sending.value = true

    try {
      const assistant = await chatbotService.sendMessage(sid, content)
      // 재진입이 일어났다면(recipeId 변경) enter()가 낙관적 메시지까지 이미 비웠으므로
      // 어시스턴트를 push하거나 messages를 건드리면 안 된다 — 응답을 폐기한다.
      if (mySeq !== enterSeq) return
      // 4. 성공 — 낙관적 메시지를 sent로, 어시스턴트 응답을 바닥에 append.
      const idx = messages.value.findIndex((m) => m.key === optimistic.key)
      if (idx !== -1) messages.value[idx] = { ...optimistic, status: 'sent' }
      messages.value.push(toVM(assistant))
    } catch (err) {
      // 5. 실패 — 낙관적 메시지를 failed로 유지(UI 재시도용). 분류 결과를 노출한다.
      // 단, 재진입으로 폐기된 세션은 되살리지 않는다(상태 변이는 같은 세대일 때만).
      if (mySeq === enterSeq) {
        lastSendFailure.value = classifySendError(err)
        const idx = messages.value.findIndex((m) => m.key === optimistic.key)
        if (idx !== -1) messages.value[idx] = { ...optimistic, status: 'failed' }
      }
      // 호출자의 await가 정착하도록 세대와 무관하게 항상 재throw.
      throw err
    } finally {
      // 재진입 시 enter()가 이미 sending을 리셋했으므로 같은 세대일 때만 해제한다.
      if (mySeq === enterSeq) sending.value = false
    }
  }

  function send(content: string): Promise<void> {
    return sendInternal(content)
  }

  /**
   * 실패한 사용자 메시지를 재전송한다. 백엔드는 실패 시 아무것도 저장하지 않으므로(API §9)
   * 재전송이 안전하고 중복되지 않는다. 기존 실패 항목은 새 낙관적 항목으로 교체된다.
   */
  function retry(message: ChatMessageVM): Promise<void> {
    return sendInternal(message.content, message.key)
  }

  /** 백엔드가 저장하지 않은 실패만 재시도 안전 — 분류는 UI 안내 힌트로 노출한다. */
  function classifySendError(err: unknown): SendFailureKind {
    if (isApiError(err)) {
      if (err.status === 409) return 'in_progress'
      if (err.status === 400) return 'validation'
      // 502 / 네트워크: 서버 미저장 → 재시도 안전
    }
    return 'failed'
  }

  // recipeId 변경 시 재진입 — 같은 컴포넌트 인스턴스 재사용(라우트 param 변경 등) 대비.
  // 0은 null 대체 sentinel(ChatbotConversation getter: recipeId ?? 0) — enter() 건너뜀.
  watch(
    () => toValue(recipeId),
    (id) => {
      if (id > 0) void enter()
    },
  )

  return {
    // state
    messages,
    loading,
    error,
    sending,
    loadingOlder,
    hasMore,
    initialized,
    lastSendFailure,
    // actions
    enter,
    loadOlder,
    send,
    retry,
  }
}
