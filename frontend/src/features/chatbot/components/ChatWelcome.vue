<script setup lang="ts">
/**
 * ChatWelcome — 빈 세션 환영 화면 (순수 표현).
 *
 * 츄츄츄 아바타 + 인사 헤드라인 + 안내 문구 + 추천질문 칩 3개.
 * 칩 클릭 → @pick emit → ChatbotPage.onSubmit(content)으로 즉시 전송.
 *
 * 안내 문구("이 레시피에 대해 무엇이든 물어보세요")는 ChatbotPage 빈 상태 테스트가
 * wrapper.text().toContain()으로 검증하므로 텍스트 노드로 반드시 존재해야 한다.
 */
import ChatAssistantAvatar from './ChatAssistantAvatar.vue'

const CHIPS = [
  '이 요리 포인트가 뭐예요?',
  '재료를 바꿔도 될까요?',
  '남으면 어떻게 보관해요?',
]

const emit = defineEmits<{
  /** 추천질문 칩 클릭 — 페이지가 useChatSession.send(content)로 처리 */
  pick: [question: string]
}>()
</script>

<template>
  <div
    class="flex flex-1 flex-col items-center justify-center gap-6 px-8 py-12 text-center animate-f5-fade-in-up motion-reduce:animate-none"
  >
    <ChatAssistantAvatar size="md" />

    <div class="flex flex-col items-center gap-2">
      <p
        class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)] leading-[var(--f5-leading-tight)]"
      >
        안녕하세요,<br>요리를 도와줄 츄츄츄예요 🍳
      </p>
      <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-muted)]">
        이 레시피에 대해 무엇이든 물어보세요
      </p>
    </div>

    <div class="flex flex-wrap justify-center gap-2">
      <button
        v-for="chip in CHIPS"
        :key="chip"
        type="button"
        class="rounded-[var(--radius-pill)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-4 py-1.5 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-brand-deep)] transition-colors duration-[var(--duration-fast)] ease-[var(--ease-standard)] hover:bg-[var(--color-brand-tint)] hover:border-[var(--color-brand-soft)] focus-visible:outline-none focus-visible:shadow-[var(--ring-brand)]"
        @click="emit('pick', chip)"
      >
        {{ chip }}
      </button>
    </div>
  </div>
</template>
