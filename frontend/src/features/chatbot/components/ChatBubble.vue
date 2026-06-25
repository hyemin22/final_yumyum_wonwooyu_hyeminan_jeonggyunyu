<script setup lang="ts">
/**
 * ChatBubble — 단일 대화 메시지 렌더 (순수 표현).
 *
 * - role 'user'    : 우측 정렬 + 브랜드 틴트, 우하단 코너 평평(꼬리)
 * - role 'assistant': 좌측 정렬 + surface 카드, 좌하단 코너 평평(꼬리) + 아바타
 * - showAvatar=true : 연속 assistant 그룹 첫 메시지에만 아바타 노출(ChatMessageList 계산)
 * - status 'sending': 흐림 처리
 * - status 'failed' : 실패 표식 + 재시도 버튼(@retry emit)
 *
 * ⚠ 테스트 계약:
 *   - `<li>` 텍스트 = 메시지 본문만 (아바타는 아이콘 SVG → textContent 무기여).
 *   - 재시도 버튼: text() === '재시도', sendBusy=true → disabled.
 */
import type { ChatMessageVM } from '../composables/useChatSession'
import { Icon } from '@/shared/design-system'
import ChatAssistantAvatar from './ChatAssistantAvatar.vue'

const props = defineProps<{
  message: ChatMessageVM
  /** 다른 전송이 진행 중(single-flight) — 재시도 버튼을 비활성화한다. */
  sendBusy?: boolean
  /** assistant 연속 그룹의 첫 메시지일 때만 true — 아바타 표시 */
  showAvatar?: boolean
}>()

const emit = defineEmits<{
  retry: [message: ChatMessageVM]
}>()
</script>

<template>
  <li
    :class="[
      'flex w-full animate-f5-fade-in-up motion-reduce:animate-none',
      props.message.role === 'user' ? 'justify-end' : 'justify-start',
    ]"
  >
    <!-- assistant 좌측 아바타 거터: showAvatar면 아이콘, 아니면 동일 폭 스페이서(정렬 유지) -->
    <template v-if="props.message.role === 'assistant'">
      <ChatAssistantAvatar
        v-if="props.showAvatar"
        size="sm"
        class="mt-0.5 mr-2"
      />
      <div v-else class="mr-2 size-7 shrink-0" aria-hidden="true" />
    </template>

    <div
      :class="[
        'flex max-w-[78%] flex-col gap-1',
        props.message.role === 'user' ? 'items-end' : 'items-start',
      ]"
    >
      <!-- 메시지 버블 본문 — 이 div 텍스트가 li.text()의 전부 -->
      <div
        :class="[
          'px-3.5 py-2.5 text-[length:var(--font-size-body)] leading-[var(--f5-leading-relaxed)] whitespace-pre-wrap break-words',
          props.message.role === 'user'
            ? 'rounded-[var(--radius-lg)] rounded-br-[var(--radius-xs)] bg-[var(--color-brand-tint)] text-[color:var(--color-brand-deep)]'
            : 'rounded-[var(--radius-lg)] rounded-bl-[var(--radius-xs)] bg-[var(--color-bg-surface)] text-[color:var(--color-text)] border border-[var(--color-border-soft)] shadow-[var(--shadow-sm)]',
          props.message.status === 'sending' && 'opacity-60',
        ]"
        :aria-busy="props.message.status === 'sending' || undefined"
      >
        {{ props.message.content }}
      </div>

      <!-- 실패 상태 표식 + 재시도 버튼 -->
      <div
        v-if="props.message.status === 'failed'"
        class="flex items-center gap-1.5 text-[length:var(--font-size-label)] text-[color:var(--color-accent-hover)]"
      >
        <Icon name="warning-fill" aria-hidden="true" />
        <span>전송 실패</span>
        <button
          type="button"
          aria-label="메시지 재전송"
          :disabled="props.sendBusy"
          class="rounded-[var(--radius-sm)] px-1.5 py-0.5 font-semibold text-[color:var(--color-accent-hover)] underline transition-colors hover:bg-[var(--color-bg-muted)] focus-visible:outline-none focus-visible:shadow-[var(--ring-accent)] disabled:opacity-50 disabled:cursor-not-allowed disabled:no-underline"
          @click="emit('retry', props.message)"
        >재시도</button>
      </div>
    </div>
  </li>
</template>
