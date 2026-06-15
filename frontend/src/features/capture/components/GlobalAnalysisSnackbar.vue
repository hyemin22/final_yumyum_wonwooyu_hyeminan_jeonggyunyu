<script setup lang="ts">
/**
 * capture3 — 전역 하단 분석 스낵바.
 * App.vue에 상주 마운트되어 라우트 전환을 가로질러 분석 진행을 보여준다(제품 요구: "진행 중 가시화").
 * STEP1이 POST /meals를 끝내고 store.enqueue({id,status})하면 폴링만 이어받는다(useAsyncJob.resume).
 */
import { watch } from 'vue'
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
  // (STEP1이 진행 중 제출을 막으므로 in-flight 작업 교체는 발생하지 않는다.)
  stop()
  resume(mealId, status)
})

// 진행 중(posting/polling)일 때만 analyzing=true — STEP1의 중복 제출 차단 신호.
watch(state, (s) => store.setAnalyzing(s === 'posting' || s === 'polling'), { immediate: true })

const failureText: Record<string, string> = {
  server: '분석에 실패했어요. 다시 시도해 주세요.',
  timeout: '분석이 오래 걸려요. 잠시 후 다시 확인해 주세요.',
  error: '분석 상태를 불러오지 못했어요.',
}

function openResult() {
  if (id.value == null) return
  router.push(`/meals/${id.value}`)
}
</script>

<template>
  <Transition name="snackbar-fade">
    <div
      v-if="state !== 'idle'"
      class="fixed inset-x-0 bottom-0 z-50 px-4 pb-[max(1rem,env(safe-area-inset-bottom))] pt-2"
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
          <button
            type="button"
            class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-muted)]"
            @click="reset"
          >
            닫기
          </button>
        </template>

        <!-- 진행 중(posting/polling) -->
        <template v-else>
          <span
            aria-hidden="true"
            class="h-4 w-4 animate-spin rounded-full border-2 border-[var(--color-border)] border-t-[var(--color-brand)]"
          />
          <span
            class="flex-1 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)]"
          >
            사진을 분석하고 있어요…
          </span>
        </template>
      </div>
    </div>
  </Transition>
</template>

<style scoped>
.snackbar-fade-enter-active,
.snackbar-fade-leave-active {
  transition:
    opacity 0.2s ease,
    transform 0.2s ease;
}
.snackbar-fade-enter-from,
.snackbar-fade-leave-to {
  opacity: 0;
  transform: translateY(0.5rem);
}
</style>
