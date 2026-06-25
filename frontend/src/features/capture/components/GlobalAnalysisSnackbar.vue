<script setup lang="ts">
/**
 * capture3 — 전역 상단 분석 스낵바.
 * App.vue에 상주 마운트되어 라우트 전환을 가로질러 분석 진행을 보여준다(제품 요구: "진행 중 가시화").
 * STEP1이 POST /meals를 끝내고 store.enqueue({id,status})하면 폴링만 이어받는다(useAsyncJob.resume).
 *
 * E3: 상단(헤더 아래)으로 이동, 수동 X 닫기, done 3초 후 자동 페이드 아웃.
 */
import { computed, onUnmounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { useCaptureStore } from '../store'
import { captureApi } from '../api'
import { useAsyncJob } from '@/shared/composables/useAsyncJob'

const props = withDefaults(defineProps<{ intervalMs?: number }>(), { intervalMs: 1500 })

const router = useRouter()
const store = useCaptureStore()
const { pending } = storeToRefs(store)

// capture는 페이지에서 POST를 끝내고 폴링만 이어받으므로 resume만 사용한다(postFn은 계약상 전달).
const { state, id, reason, resume, stop, reset } = useAsyncJob(
  captureApi.postMeal,
  captureApi.getMealStatus,
  { intervalMs: props.intervalMs, backoffMs: 2000, backoffAfter: 8, maxAttempts: 40 },
)

watch(pending, (p) => {
  if (!p) return
  const { id: mealId, status } = p
  store.clear()
  // 새 제출이 들어오면 이전 폴링은 교체(stop 후 resume) — POST는 페이지에서 끝났으므로 고아 업로드 없음.
  stop()
  resume(mealId, status)
})

// done 자동 닫기 타이머
const doneTimer = ref<ReturnType<typeof setTimeout> | null>(null)

function clearDoneTimer() {
  if (doneTimer.value != null) {
    clearTimeout(doneTimer.value)
    doneTimer.value = null
  }
}

// 진행 중(posting/polling)일 때만 analyzing=true — STEP1의 중복 제출 차단 신호.
// done 전이 시 analysisDoneTick을 올려 홈 기록 목록이 자동 갱신되게 한다(이슈 #29 버그 #2).
watch(state, (s) => {
  store.setAnalyzing(s === 'posting' || s === 'polling')
  if (s === 'done') {
    store.markAnalysisDone()
    // 완료 3초 후 자동으로 스낵바 숨김 (확인 버튼은 유지)
    clearDoneTimer()
    doneTimer.value = setTimeout(() => reset(), 3000)
  } else {
    clearDoneTimer()
  }
}, { immediate: true })

onUnmounted(() => clearDoneTimer())

const failureText: Record<string, string> = {
  server: '분석에 실패했어요. 다시 시도해 주세요.',
  timeout: '분석이 오래 걸려요. 잠시 후 다시 확인해 주세요.',
  error: '분석 상태를 불러오지 못했어요.',
}

function openResult() {
  if (id.value == null) return
  clearDoneTimer()
  router.push(`/meals/${id.value}`)
  reset()
}

function dismiss() {
  clearDoneTimer()
  reset()
}

// 헤더 높이: 모바일 h-14(3.5rem) / 데스크톱 h-16(4rem)
const topClass = computed(() => 'top-14 md:top-16')
</script>

<template>
  <Transition name="snackbar-fade">
    <div
      v-if="state !== 'idle'"
      class="fixed inset-x-0 z-[var(--z-snackbar)] px-4 pt-2"
      :class="topClass"
    >
      <div
        class="mx-auto flex max-w-screen-md items-center gap-3 rounded-[var(--radius-lg)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-4 py-3 shadow-[var(--shadow-brand)]"
      >
        <!-- 완료 — 확인 CTA -->
        <button
          v-if="state === 'done'"
          type="button"
          class="flex flex-1 items-center justify-between gap-3 text-left"
          @click="openResult"
        >
          <span
            class="flex items-center gap-2 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)]"
          >
            <span aria-hidden="true">✓</span>
            분석 완료
          </span>
          <span
            class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-brand-deep)]"
          >
            확인 →
          </span>
        </button>

        <!-- 실패 -->
        <template v-else-if="state === 'failed'">
          <span
            class="flex-1 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]"
          >
            {{ failureText[reason ?? 'error'] }}
          </span>
        </template>

        <!-- 진행 중(posting/polling) -->
        <template v-else>
          <span
            aria-hidden="true"
            class="h-4 w-4 shrink-0 animate-spin rounded-full border-2 border-[var(--color-border)] border-t-[var(--color-brand)]"
          />
          <span
            class="flex-1 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)]"
          >
            사진을 분석하고 있어요…
          </span>
        </template>

        <!-- X 닫기 (모든 상태 공통) -->
        <button
          type="button"
          aria-label="닫기"
          class="ml-1 shrink-0 rounded-full p-1 text-[color:var(--color-text-muted)] transition-colors hover:bg-[var(--color-bg-muted)] hover:text-[color:var(--color-text)]"
          @click="dismiss"
        >
          <svg
            xmlns="http://www.w3.org/2000/svg"
            viewBox="0 0 24 24"
            aria-hidden="true"
            class="size-4 fill-none stroke-current stroke-2"
          >
            <path stroke-linecap="round" stroke-linejoin="round" d="M6 18L18 6M6 6l12 12" />
          </svg>
        </button>
      </div>
    </div>
  </Transition>
</template>

<style scoped>
.snackbar-fade-enter-active,
.snackbar-fade-leave-active {
  transition:
    opacity 0.25s ease,
    transform 0.25s ease;
}
.snackbar-fade-enter-from,
.snackbar-fade-leave-to {
  opacity: 0;
  transform: translateY(-0.5rem);
}
</style>
