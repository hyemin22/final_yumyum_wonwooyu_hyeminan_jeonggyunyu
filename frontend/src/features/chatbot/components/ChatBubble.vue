<script setup lang="ts">
/**
 * ChatBubble — 단일 대화 메시지 렌더 (순수 표현 컴포넌트).
 *
 * - role 'user'  : 우측 정렬 + 브랜드 틴트
 * - role 'assistant' : 좌측 정렬 + surface
 * - status 'sending' : 흐림 처리로 전송 중임을 약하게 암시
 * - status 'failed'  : 실패 표식 + 재시도 버튼(@retry emit) — 페이지가 재전송을 소유
 *
 * 타임스탬프는 의도적으로 렌더하지 않는다. 낙관적 사용자 메시지의 created_at은 빈 문자열이라
 * 포매터에 넘기면 Invalid Date가 되므로, 메시지별 타임스탬프 자체를 두지 않는다.
 */
import type { ChatMessageVM } from '../composables/useChatSession'

const props = defineProps<{
  message: ChatMessageVM
  /** 다른 전송이 진행 중(single-flight) — 재시도는 조용한 no-op이므로 버튼을 비활성화한다. */
  sendBusy?: boolean
}>()

const emit = defineEmits<{
  /** 실패한 메시지 재시도 — 페이지가 useChatSession.retry(message)로 처리 */
  retry: [message: ChatMessageVM]
}>()
</script>

<template>
  <li
    :class="[
      'flex w-full',
      props.message.role === 'user' ? 'justify-end' : 'justify-start',
    ]"
  >
    <div
      :class="[
        'flex max-w-[78%] flex-col gap-1',
        props.message.role === 'user' ? 'items-end' : 'items-start',
      ]"
    >
      <div
        :class="[
          'rounded-[var(--radius-lg)] px-3.5 py-2 text-[length:var(--font-size-body)] whitespace-pre-wrap break-words',
          props.message.role === 'user'
            ? 'bg-[var(--color-brand-tint)] text-[color:var(--color-brand-deep)]'
            : 'bg-[var(--color-bg-surface)] text-[color:var(--color-text)] border border-[var(--color-border-soft)] shadow-[var(--shadow-sm)]',
          props.message.status === 'sending' && 'opacity-60',
        ]"
        :aria-busy="props.message.status === 'sending' || undefined"
      >
        {{ props.message.content }}
      </div>

      <div
        v-if="props.message.status === 'failed'"
        class="flex items-center gap-1.5 text-[length:var(--font-size-label)] text-[color:var(--color-accent-hover)]"
      >
        <span aria-hidden="true">⚠</span>
        <span>전송 실패</span>
        <button
          type="button"
          aria-label="메시지 재전송"
          :disabled="props.sendBusy"
          class="rounded-[var(--radius-sm)] px-1.5 py-0.5 font-semibold text-[color:var(--color-accent-hover)] underline transition-colors hover:bg-[var(--color-bg-muted)] focus-visible:outline-none focus-visible:shadow-[var(--ring-accent)] disabled:opacity-50 disabled:cursor-not-allowed disabled:no-underline"
          @click="emit('retry', props.message)"
        >
          재시도
        </button>
      </div>
    </div>
  </li>
</template>
