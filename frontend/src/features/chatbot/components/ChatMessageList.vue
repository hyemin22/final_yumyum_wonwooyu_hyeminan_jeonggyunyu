<script setup lang="ts">
/**
 * ChatMessageList — 스크롤 가능한 메시지 컨테이너 (순수 표현).
 *
 * - 메시지를 오래된→최신(top→bottom) 순으로 vm.key 기반 렌더.
 * - hasMore일 때만 상단에 "더 보기"(@loadOlder) 컨트롤 노출.
 * - sending일 때 바닥에 ChatTypingIndicator("츄츄츄가 답변 작성 중") 표시.
 * - 연속 assistant 메시지는 그룹화 — 첫 메시지에만 아바타 표시(showAvatar=true).
 * - 새 메시지 append 시 바닥으로 자동 스크롤(prepend 시 위치 유지).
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
  loadingOlder: boolean
  hasMore: boolean
  sending: boolean
}>()

const emit = defineEmits<{
  loadOlder: []
  retry: [message: ChatMessageVM]
}>()

const scrollEl = ref<HTMLElement | null>(null)

function scrollToBottom() {
  const el = scrollEl.value
  if (el) el.scrollTop = el.scrollHeight
}

// append(바닥 추가)와 prepend(상단 추가)를 구분하기 위해 직전 렌더의 첫 항목 key·길이를
// 추적한다. vm.key는 단조 증가하므로 첫 항목 key가 바뀌고 길이가 늘었다면 prepend(과거 페이지)다.
let prevFirstKey: number | undefined = props.messages[0]?.key
let prevLength = props.messages.length
let prependFromHeight: number | null = null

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

watch(
  () => [props.messages.length, props.messages[0]?.key, props.sending] as const,
  () => {
    const el = scrollEl.value
    if (prependFromHeight !== null && el) {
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
    <div class="flex min-h-full flex-col justify-end gap-2 px-4 py-4">
      <!-- 더 보기 (과거 히스토리 페이지네이션) -->
      <div v-if="hasMore" class="flex justify-center pb-1">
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

      <!-- 메시지 목록: 연속 assistant → 첫 메시지에만 아바타 표시 -->
      <ul class="flex flex-col gap-2">
        <ChatBubble
          v-for="(message, index) in messages"
          :key="message.key"
          :message="message"
          :send-busy="sending"
          :show-avatar="message.role === 'assistant' && (index === 0 || messages[index - 1].role !== 'assistant')"
          @retry="emit('retry', $event)"
        />
        <ChatTypingIndicator v-if="sending" />
      </ul>
    </div>
  </div>
</template>
