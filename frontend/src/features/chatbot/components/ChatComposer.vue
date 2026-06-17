<script setup lang="ts">
/**
 * ChatComposer — 메시지 입력 (순수 표현).
 *
 * 입력 필드는 native <textarea>를 쓴다(디자인 시스템 Input은 single-line 전용).
 * 멀티라인 질의를 지원하기 위함이며, 토큰 CSS 변수로 스타일을 맞춘다.
 *
 * 전송 컨트롤은 디자인 시스템 Button(variant primary)을 재사용한다.
 *
 * 전송 규칙: Enter = 전송, Shift+Enter = 줄바꿈(표준 챗 UX).
 * - trimmed 입력이 비었거나 / 최대 길이 초과 / disabled면 전송 버튼·Enter 전송 비활성.
 * - 전송 시 trimmed 내용으로 @submit emit 후 필드를 비운다.
 * - 컴포저는 API를 호출하지 않으며 promise 거절을 처리하지 않는다(페이지가 소유).
 *
 * disabled는 페이지가 sending/loading 동안 true로 설정한다 — 입력이 조용히
 * 버려지지 않도록(useChatSession single-flight 가드와 일관).
 */
import { computed, ref } from 'vue'
import { Button } from '@/shared/design-system'
import { CHAT_CONTENT_MAX_LENGTH } from '../api'

const props = defineProps<{
  /** 페이지가 sending 또는 loading일 때 true */
  disabled: boolean
}>()

const emit = defineEmits<{
  /** trim된 메시지 내용 — 페이지가 useChatSession.send(content)로 처리 */
  submit: [content: string]
}>()

const draft = ref('')

const trimmed = computed(() => draft.value.trim())
const length = computed(() => trimmed.value.length)
const overLimit = computed(() => length.value > CHAT_CONTENT_MAX_LENGTH)
const canSend = computed(() => !props.disabled && length.value > 0 && !overLimit.value)

function submit() {
  if (!canSend.value) return
  emit('submit', trimmed.value)
  draft.value = ''
}

function onEnter(event: KeyboardEvent) {
  // Shift+Enter / IME 조합 중(isComposing)은 줄바꿈 — 전송하지 않는다.
  if (event.shiftKey || event.isComposing) return
  event.preventDefault()
  submit()
}
</script>

<template>
  <form
    class="flex items-end gap-2 border-t border-[var(--color-border-soft)] bg-[var(--color-bg-surface)] p-3"
    @submit.prevent="submit"
  >
    <div class="flex flex-1 flex-col gap-1">
      <textarea
        v-model="draft"
        rows="1"
        aria-label="메시지 입력"
        placeholder="레시피에 대해 물어보세요"
        :disabled="props.disabled"
        :aria-invalid="overLimit ? true : undefined"
        class="max-h-32 min-h-11 w-full resize-none rounded-[var(--radius-md)] border bg-[var(--color-bg-surface)] px-3 py-2.5 text-[length:var(--font-size-body)] text-[color:var(--color-text)] transition-colors placeholder:text-[color:var(--color-text-muted)] focus:outline-none disabled:cursor-not-allowed disabled:opacity-50"
        :class="
          overLimit
            ? 'border-[var(--color-accent)] focus:shadow-[var(--ring-accent)]'
            : 'border-[var(--color-border)] focus:border-[var(--color-brand)] focus:shadow-[var(--ring-brand)]'
        "
        @keydown.enter="onEnter"
      />
      <p
        class="self-end text-[length:var(--font-size-caption)]"
        :class="
          overLimit ? 'text-[color:var(--color-accent-hover)]' : 'text-[color:var(--color-text-muted)]'
        "
        aria-live="polite"
      >
        {{ length }} / {{ CHAT_CONTENT_MAX_LENGTH }}
      </p>
    </div>

    <Button type="submit" variant="primary" :disabled="!canSend" class="shrink-0">
      전송
    </Button>
  </form>
</template>
