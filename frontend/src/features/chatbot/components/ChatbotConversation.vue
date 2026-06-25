<script setup lang="ts">
/**
 * 레시피 AI 챗 대화 본체 — ChatbotPage.vue에서 추출한 상태머신+배선 컴포넌트.
 *
 * recipeId: number | null 만 받는다. null이면 not-found 안내를 렌더하고 세션 진입을
 * 건너뛴다 (비숫자 id 가드는 상위가 책임). 숫자면 마운트 시 enter()로 세션을 초기화한다.
 *
 * 레이아웃: 루트는 h-full flex flex-col — 높이를 부모(ChatbotLauncher 패널)가 소유한다.
 * ChatMessageList는 flex-1 내부 스크롤, ChatComposer는 컬럼 바닥 고정(스티키).
 */
import { computed, onMounted } from 'vue'
import { Button } from '@/shared/design-system'
import ChatMessageList from './ChatMessageList.vue'
import ChatComposer from './ChatComposer.vue'
import ChatWelcome from './ChatWelcome.vue'
import { useChatSession } from '../composables/useChatSession'

const props = defineProps<{ recipeId: number | null }>()

const {
  messages,
  loading,
  error,
  sending,
  loadingOlder,
  hasMore,
  initialized,
  enter,
  loadOlder,
  send,
  retry,
} = useChatSession(() => props.recipeId ?? 0)

onMounted(() => {
  if (props.recipeId !== null) void enter()
})

// send/retry는 실패 시 reject한다(이중 채널 — lastSendFailure·messages에 이미 반영).
// unhandled rejection 방지를 위해 swallow 한다.
function onSubmit(content: string) {
  void send(content).catch(() => {})
}

function onRetry(message: Parameters<typeof retry>[0]) {
  void retry(message).catch(() => {})
}

const showInitialLoading = computed(() => loading.value && !initialized.value)
const showEmpty = computed(
  () => initialized.value && !error.value && messages.value.length === 0,
)
</script>

<template>
  <div
    class="flex h-full flex-col bg-[var(--color-bg-subtle)]"
    aria-label="레시피 AI 챗"
  >
    <!-- null id — not-found -->
    <div
      v-if="recipeId === null"
      class="flex flex-1 flex-col items-center justify-center gap-3 px-6 text-center"
    >
      <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
        레시피를 찾을 수 없어요.
      </p>
    </div>

    <!-- 초기 로딩 -->
    <div
      v-else-if="showInitialLoading"
      class="flex flex-1 items-center justify-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
    >
      불러오는 중…
    </div>

    <!-- 오류 — enter() 재시도 -->
    <div
      v-else-if="error"
      class="flex flex-1 flex-col items-center justify-center gap-3 px-6 text-center"
      role="alert"
    >
      <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
        대화를 불러오지 못했습니다.
      </p>
      <Button variant="secondary" size="sm" @click="enter()">다시 시도</Button>
    </div>

    <!-- 로드 완료 — 환영/메시지 목록 + 컴포저 -->
    <template v-else>
      <!-- 빈 세션: 환영 화면(아바타 + 안내 + 추천칩) -->
      <ChatWelcome v-if="showEmpty" @pick="onSubmit" />

      <!-- 대화 있는 세션: 메시지 목록 -->
      <div v-else class="relative flex flex-1 flex-col overflow-hidden">
        <ChatMessageList
          :messages="messages"
          :loading-older="loadingOlder"
          :has-more="hasMore"
          :sending="sending"
          @load-older="() => loadOlder()"
          @retry="onRetry"
        />
      </div>

      <ChatComposer :disabled="sending || loading" @submit="onSubmit" />
    </template>
  </div>
</template>
