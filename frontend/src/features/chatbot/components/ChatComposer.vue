<script setup lang="ts">
/**
 * ChatComposer — 메시지 입력 (순수 표현).
 *
 * pill 컨테이너(rounded-[var(--radius-lg)] surface) 안에 auto-grow textarea +
 * 원형 전송 버튼(Icon arrow-up). 디자인시스템 Button 대신 커스텀 원형 버튼.
 *
 * 전송 규칙: Enter = 전송, Shift+Enter / IME-composing = 줄바꿈.
 * 카운터는 80% 임계 초과 시에만 노출(clutterFree).
 *
 * ⚠ 테스트 계약 (변경 불가):
 *   - textarea[aria-label="메시지 입력"] 존재
 *   - button[type="submit"] 존재 + disabled 상태 정확
 *   - form submit → trim된 content로 @submit emit + 필드 초기화
 *   - Enter 전송 / Shift+Enter 비전송
 */
import { computed, ref } from 'vue'
import { Icon } from '@/shared/design-system'
import { CHAT_CONTENT_MAX_LENGTH } from '../api'

const props = defineProps<{
  /** 페이지가 sending 또는 loading일 때 true */
  disabled: boolean
}>()

const emit = defineEmits<{
  submit: [content: string]
}>()

const draft = ref('')
const textareaEl = ref<HTMLTextAreaElement | null>(null)

const trimmed = computed(() => draft.value.trim())
const length = computed(() => trimmed.value.length)
const overLimit = computed(() => length.value > CHAT_CONTENT_MAX_LENGTH)
const canSend = computed(() => !props.disabled && length.value > 0 && !overLimit.value)
// 80% 초과 또는 한도 초과 시에만 카운터 노출
const showCounter = computed(
  () => length.value > CHAT_CONTENT_MAX_LENGTH * 0.8 || overLimit.value,
)

function autoResize() {
  const el = textareaEl.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = `${el.scrollHeight}px`
}

function submit() {
  if (!canSend.value) return
  emit('submit', trimmed.value)
  draft.value = ''
  if (textareaEl.value) textareaEl.value.style.height = 'auto'
}

function onEnter(event: KeyboardEvent) {
  if (event.shiftKey || event.isComposing) return
  event.preventDefault()
  submit()
}
</script>

<template>
  <div class="border-t border-[var(--color-border-soft)] bg-[var(--color-bg-subtle)] p-3">
    <form
      class="flex items-end gap-3 rounded-[var(--radius-lg)] border bg-[var(--color-bg-surface)] px-4 py-3 shadow-[var(--shadow-sm)] transition-colors duration-[var(--duration-fast)]"
      :class="overLimit ? 'border-[var(--color-accent)]' : 'border-[var(--color-border-soft)]'"
      @submit.prevent="submit"
    >
      <!-- 입력 영역 -->
      <div class="flex flex-1 flex-col gap-1">
        <textarea
          ref="textareaEl"
          v-model="draft"
          rows="1"
          aria-label="메시지 입력"
          placeholder="레시피에 대해 물어보세요"
          :disabled="props.disabled"
          :aria-invalid="overLimit ? true : undefined"
          class="max-h-32 w-full resize-none bg-transparent text-[length:var(--font-size-body)] text-[color:var(--color-text)] placeholder:text-[color:var(--color-text-muted)] focus:outline-none disabled:cursor-not-allowed disabled:opacity-50"
          @keydown.enter="onEnter"
          @input="autoResize"
        />
        <p
          v-if="showCounter"
          class="self-end text-[length:var(--font-size-caption)]"
          :class="overLimit ? 'text-[color:var(--color-accent-hover)]' : 'text-[color:var(--color-text-muted)]'"
          aria-live="polite"
        >
          {{ length }} / {{ CHAT_CONTENT_MAX_LENGTH }}
        </p>
      </div>

      <!-- 원형 전송 버튼 -->
      <button
        type="submit"
        aria-label="전송"
        :disabled="!canSend"
        :class="[
          'flex size-9 shrink-0 items-center justify-center rounded-full text-[18px]',
          'transition duration-[var(--duration-fast)] ease-[var(--ease-standard)]',
          'active:scale-90 motion-reduce:transition-none motion-reduce:active:scale-100',
          'focus-visible:outline-none focus-visible:shadow-[var(--ring-brand)]',
          'disabled:cursor-not-allowed',
          canSend
            ? 'bg-[var(--color-brand)] text-[color:var(--color-text-on-brand)] shadow-[var(--shadow-brand)]'
            : 'bg-[var(--color-bg-muted)] text-[color:var(--color-text-muted)]',
        ]"
      >
        <Icon name="arrow-up" />
      </button>
    </form>
  </div>
</template>
