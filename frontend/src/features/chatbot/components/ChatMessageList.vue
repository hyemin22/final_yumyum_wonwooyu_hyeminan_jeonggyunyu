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

// 새 메시지가 append되거나 응답 대기 표식이 켜지면 바닥으로 스크롤.
// loadOlder의 prepend는 length를 늘리지만 그 흐름에서도 바닥 고정이 단순/안전해
// 별도 분기 없이 둔다(초기 로드·전송 흐름이 주 사용처).
watch(
  () => [props.messages.length, props.sending] as const,
  () => {
    void nextTick(scrollToBottom)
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
          @retry="emit('retry', $event)"
        />
        <ChatTypingIndicator v-if="sending" />
      </ul>
    </div>
  </div>
</template>
