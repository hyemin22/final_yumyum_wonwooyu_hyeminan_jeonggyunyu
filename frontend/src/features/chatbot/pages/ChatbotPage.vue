<script setup lang="ts">
/**
 * 레시피 AI 챗 페이지 (라우트: /recipes/:id/chat).
 *
 * 데이터 로직은 useChatSession 컴포저블이 전부 소유한다 — 이 페이지는 조립·상태머신·이벤트 배선만 한다.
 *
 * recipeId는 라우트 param(props.id)에서 파생해 GETTER로 컴포저블에 넘긴다 — 같은 라우트
 * 내 레시피 전환(/recipes/9/chat → /recipes/10/chat) 시 컴포넌트가 재마운트되지 않아도
 * 컴포저블의 watch(recipeId)가 재진입(enter)하도록.
 *
 * 레이아웃: 셸은 window 스크롤(min-h-dvh)이므로 이 페이지가 자체 컬럼 높이를 가진다.
 * 헤더(sticky h-14/md:h-16) 아래 남은 뷰포트를 채우는 flex 컬럼 — 목록은 flex-1로
 * 자체 스크롤하고, 컴포저는 컬럼 바닥에 고정된다.
 *
 * 제목은 라우트 meta.title(='츄츄츄')에 위임 — 동적 setTitle 로직을 두지 않아
 * AppHeader teleport 타이밍 함정을 피하고 격리 테스트를 단순하게 유지한다.
 */
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Button } from '@/shared/design-system'
import ChatMessageList from '../components/ChatMessageList.vue'
import ChatComposer from '../components/ChatComposer.vue'
import { useChatSession } from '../composables/useChatSession'

const props = defineProps<{ id: string }>()

const router = useRouter()

// 비숫자/비양수 id는 not-found 처리 — 상세 페이지(RecipeDetailPage)와 동일하게
// API 호출 없이 차단한다. 직접 방문(/recipes/foo/chat)이 NaN 요청을 쏘지 않게.
const numericId = computed(() => (/^\d+$/.test(props.id) ? Number(props.id) : null))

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
} = useChatSession(() => numericId.value ?? 0)

// 컴포저블은 enter()를 자동 호출하지 않고 watch(recipeId)는 변경 시에만 발화 →
// 초기 로드는 마운트에서 직접 enter() 한다. 단, 비숫자 id면 not-found만 렌더하고
// 세션 진입(API 호출)을 건너뛴다.
onMounted(() => {
  if (numericId.value !== null) void enter()
})

// send/retry는 실패 시 reject한다(이중 채널 — lastSendFailure·messages에 이미 반영).
// 페이지는 unhandled rejection을 막기 위해 swallow 한다(실패는 UI에 이미 표시됨).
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
  <main
    class="mx-auto flex h-[calc(100dvh-3.5rem)] w-full max-w-screen-md flex-col bg-[var(--color-bg)] md:h-[calc(100dvh-4rem)]"
    aria-label="레시피 AI 챗"
  >
    <!-- 비숫자 id — not-found(상세 페이지와 동일 문구·UX). API 호출 없음. -->
    <div
      v-if="numericId === null"
      class="flex flex-1 flex-col items-center justify-center gap-3 px-6 text-center"
    >
      <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
        레시피를 찾을 수 없어요.
      </p>
      <Button variant="secondary" size="sm" @click="router.push('/feed')">피드로 돌아가기</Button>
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
      <button
        type="button"
        class="rounded-[var(--radius-pill)] bg-[var(--color-bg-muted)] px-4 py-1.5 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)] transition-colors hover:bg-[var(--color-border)] focus-visible:outline-none focus-visible:shadow-[var(--ring-brand)]"
        @click="enter()"
      >
        다시 시도
      </button>
    </div>

    <!-- 로드 완료 — 목록 + 컴포저 -->
    <template v-else>
      <div class="relative flex flex-1 flex-col overflow-hidden">
        <ChatMessageList
          :messages="messages"
          :loading-older="loadingOlder"
          :has-more="hasMore"
          :sending="sending"
          @load-older="() => loadOlder()"
          @retry="onRetry"
        />

        <!-- 빈 상태 — 목록 영역 위에 안내 오버레이 -->
        <div
          v-if="showEmpty"
          class="pointer-events-none absolute inset-0 flex items-center justify-center px-8 text-center"
        >
          <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-muted)]">
            이 레시피에 대해 무엇이든 물어보세요
          </p>
        </div>
      </div>

      <ChatComposer :disabled="sending || loading" @submit="onSubmit" />
    </template>
  </main>
</template>
