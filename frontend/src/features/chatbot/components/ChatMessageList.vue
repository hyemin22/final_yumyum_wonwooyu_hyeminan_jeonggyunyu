<script setup lang="ts">
/**
 * ChatMessageList — 스크롤 가능한 메시지 컨테이너 (순수 표현).
 *
 * - 메시지를 오래된→최신(top→bottom) 순으로 vm.key 기반 렌더.
 * - hasMore일 때만 상단에 "더 보기"(@loadOlder) 컨트롤 노출, loadingOlder면 스피너.
 * - sending일 때 바닥에 ChatTypingIndicator("응답 대기중") 표시.
 * - 새 메시지 append 시 바닥으로 자동 스크롤(메시지 수 증가를 watch).
 *
 * 앱은 window 스크롤을 전역으로 쓰므로, 이 목록은 자체 overflow-y-auto +
 * 높이 제약을 가진 독립 스크롤 컨테이너여야 한다(높이는 부모가 레이아웃으로 제약).
 */
import { nextTick, ref, watch } from 'vue'
import type { ChatMessageVM } from '../composables/useChatSession'
import ChatBubble from './ChatBubble.vue'
import ChatTypingIndicator from './ChatTypingIndicator.vue'

const props = defineProps<{
  messages: ChatMessageVM[]
  /** 이전 히스토리 페이지 로딩 중 */
  loadingOlder: boolean
  /** 더 불러올 과거 히스토리 존재 여부 */
  hasMore: boolean
  /** 어시스턴트 응답 대기(타이핑 인디케이터 표시) */
  sending: boolean
}>()

const emit = defineEmits<{
  /** 상단 "더 보기" — 페이지가 useChatSession.loadOlder()로 처리 */
  loadOlder: []
  /** 자식 버블에서 올라온 실패 메시지 재시도 */
  retry: [message: ChatMessageVM]
}>()

const scrollEl = ref<HTMLElement | null>(null)

function scrollToBottom() {
  const el = scrollEl.value
  if (el) el.scrollTop = el.scrollHeight
}

// append(바닥 추가)와 prepend(상단 추가)를 구분하기 위해 직전 렌더의 첫 항목 key·길이를
// 추적한다. vm.key는 단조 증가하므로 첫 항목 key가 바뀌고 길이가 늘었다면 prepend(과거 페이지)다.
//   - append(전송/수신) 또는 sending 표식 ON → 바닥으로 스크롤(최신 메시지 노출).
//   - prepend(loadOlder) → DOM 갱신 전 scrollHeight를 스냅샷해 두고, 갱신 후
//     늘어난 만큼 scrollTop을 보정해 사용자가 보던 위치를 유지한다(바닥으로 튀지 않게).
let prevFirstKey: number | undefined = props.messages[0]?.key
let prevLength = props.messages.length
// prepend 보정용 — flush:'pre'에서 갱신 직전 scrollHeight를 담아두고 flush:'post'에서 소비한다.
let prependFromHeight: number | null = null

// flush:'pre' — DOM 패치 직전. prepend로 판정되면 현재 scrollHeight를 스냅샷한다.
watch(
  () => [props.messages.length, props.messages[0]?.key, props.sending] as const,
  () => {
    const firstKey = props.messages[0]?.key
    const isPrepend =
      props.messages.length > prevLength &&
      firstKey !== prevFirstKey &&
      prevFirstKey !== undefined
    prependFromHeight = isPrepend && scrollEl.value ? scrollEl.value.scrollHeight : null
  },
  { flush: 'pre' },
)

// flush:'post' — DOM 패치 직후. prepend면 위치 유지 보정, 그 외(append/sending)는 바닥으로.
watch(
  () => [props.messages.length, props.messages[0]?.key, props.sending] as const,
  () => {
    const el = scrollEl.value
    if (prependFromHeight !== null && el) {
      // 위에 붙은 콘텐츠 높이만큼 scrollTop을 늘려, 사용자가 보던 콘텐츠를 화면에 고정한다.
      el.scrollTop += el.scrollHeight - prependFromHeight
    } else {
      void nextTick(scrollToBottom)
    }
    prependFromHeight = null
    prevFirstKey = props.messages[0]?.key
    prevLength = props.messages.length
  },
  { flush: 'post' },
)
</script>

<template>
  <div
    ref="scrollEl"
    class="flex-1 overflow-y-auto overscroll-contain"
    role="log"
    aria-live="polite"
    aria-label="대화 메시지"
  >
    <div class="flex min-h-full flex-col justify-end gap-3 p-4">
      <div v-if="hasMore" class="flex justify-center">
        <button
          type="button"
          :disabled="loadingOlder"
          class="inline-flex items-center gap-1.5 rounded-[var(--radius-pill)] bg-[var(--color-bg-muted)] px-3 py-1 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)] transition-colors hover:bg-[var(--color-border)] disabled:opacity-50 disabled:cursor-not-allowed focus-visible:outline-none focus-visible:shadow-[var(--ring-brand)]"
          @click="emit('loadOlder')"
        >
          <span
            v-if="loadingOlder"
            aria-hidden="true"
            class="inline-block size-3.5 animate-spin rounded-full border-2 border-current border-t-transparent"
          />
          {{ loadingOlder ? '불러오는 중' : '더 보기' }}
        </button>
      </div>

      <ul class="flex flex-col gap-3">
        <ChatBubble
          v-for="message in messages"
          :key="message.key"
          :message="message"
          :send-busy="sending"
          @retry="emit('retry', $event)"
        />
        <ChatTypingIndicator v-if="sending" />
      </ul>
    </div>
  </div>
</template>
