<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Button } from '@/shared/design-system'
import { useAsyncJob } from '@/shared/composables/useAsyncJob'
import { meService } from '../../api'

const props = defineProps<{ id: string }>()
const router = useRouter()

const numericId = computed(() => (/^\d+$/.test(props.id) ? Number(props.id) : null))
const stage = ref<string | null>(null)

const job = useAsyncJob<void>(
  () => Promise.reject(new Error('Import progress page only resumes an existing job.')),
  async (recipeId) => {
    const res = await meService.getImportStatus(recipeId)
    stage.value = res.stage ?? null
    return { status: res.status }
  },
  {
    intervalMs: 1800,
    backoffMs: 3000,
    backoffAfter: 12,
    maxAttempts: 80,
    doneWhen: (s) => s === 'review' || s === 'live',
    failWhen: (s) => s === 'failed',
  },
)

watch(
  numericId,
  (id) => {
    if (id === null) return
    stage.value = null
    job.reset()
    job.resume(id, 'processing')
  },
  { immediate: true },
)

watch(job.state, (s) => {
  if (s === 'done' && job.id.value !== null) {
    router.replace(`/me/videos/${job.id.value}/edit`)
  }
})

const steps = [
  { label: '영상 다운로드' },
  { label: '자막 추출' },
  { label: 'AI 레시피 분석' },
  { label: '영양 정보 계산' },
  { label: '게시 준비' },
] as const

const currentStep = computed<number | null>(() => {
  if (job.state.value === 'failed') return null
  if (job.status.value === 'review' || job.status.value === 'live') return 4
  if (stage.value === 'ai') return 2
  if (stage.value === 'transcript') return 1
  return 0
})

function stepState(index: number): 'done' | 'active' | 'pending' {
  const cur = currentStep.value
  if (cur === null) return 'pending'
  if (index < cur) return 'done'
  if (index === cur) return 'active'
  return 'pending'
}

const stepPct = [20, 40, 65, 85, 97]
const percent = computed(() => {
  if (job.state.value === 'failed') return 0
  const cur = currentStep.value
  return cur === null ? 0 : (stepPct[Math.min(cur, 4)] ?? 0)
})

const radius = 52
const circ = 2 * Math.PI * radius
const dashOffset = computed(() => circ * (1 - percent.value / 100))

const failed = computed(() => job.state.value === 'failed')
const failMessage = computed(() => {
  if (job.reason.value === 'timeout') return '분석이 예상보다 오래 걸리고 있어요. 잠시 후 내 영상에서 다시 확인해 주세요.'
  if (job.reason.value === 'error') return '상태를 확인하지 못했어요. 잠시 후 다시 시도해 주세요.'
  return '레시피로 분석할 수 없는 영상이에요. 요리 과정을 확인할 수 있는 영상을 등록해 주세요.'
})

const goList = () => router.push('/me/recipes')
const retry = () => router.replace('/me/videos/import')
</script>

<template>
  <main class="w-full bg-[var(--color-bg)] px-5 py-8 md:mx-auto md:max-w-screen-sm" aria-live="polite">
    <div v-if="numericId === null" class="mt-16 flex flex-col items-center gap-3">
      <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">잘못된 접근이에요.</p>
      <Button variant="secondary" size="sm" @click="goList">내 영상 목록으로</Button>
    </div>

    <template v-else>
      <div class="flex flex-col items-center gap-4 rounded-[var(--radius-lg)] bg-[var(--color-accent-tint)] px-6 py-8">
        <div class="relative grid size-32 place-items-center">
          <svg class="size-32 -rotate-90" viewBox="0 0 120 120" aria-hidden="true">
            <circle cx="60" cy="60" :r="radius" fill="none" stroke="var(--color-bg-surface)" stroke-width="10" />
            <circle
              v-if="!failed"
              cx="60"
              cy="60"
              :r="radius"
              fill="none"
              stroke="var(--color-accent)"
              stroke-width="10"
              stroke-linecap="round"
              :stroke-dasharray="circ"
              :stroke-dashoffset="dashOffset"
              class="motion-safe:transition-[stroke-dashoffset] motion-safe:duration-500"
            />
          </svg>
          <span class="absolute text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-accent)]">
            {{ failed ? '!' : `${percent}%` }}
          </span>
        </div>

        <div class="text-center">
          <h1 class="text-[length:var(--font-size-h2)] font-extrabold text-[color:var(--color-text)]">
            {{ failed ? '등록에 실패했어요' : '등록 중입니다' }}
          </h1>
          <p class="mt-1 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
            {{ failed ? failMessage : '영상에서 레시피와 영양 정보를 분석하고 있어요. 잠시 다른 화면을 보셔도 괜찮아요.' }}
          </p>
        </div>
      </div>

      <section v-if="!failed" class="mt-6">
        <h2 class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">진행 단계</h2>
        <ul class="mt-2 flex flex-col">
          <li
            v-for="(step, i) in steps"
            :key="step.label"
            class="flex items-center gap-3 py-2.5"
            :class="{ 'border-t border-[var(--color-border-soft)]': i > 0 }"
          >
            <span
              aria-hidden="true"
              class="grid size-6 shrink-0 place-items-center rounded-full text-[length:var(--font-size-caption)] font-bold"
              :class="{
                'bg-[var(--color-accent)] text-[color:var(--color-text-on-accent)]': stepState(i) === 'done',
                'border-2 border-[var(--color-accent)] text-[color:var(--color-accent)]': stepState(i) === 'active',
                'border border-[var(--color-border)] text-[color:var(--color-text-muted)]': stepState(i) === 'pending',
              }"
            >
              {{ stepState(i) === 'done' ? '✓' : '' }}
            </span>
            <span
              class="flex-1 text-[length:var(--font-size-body)]"
              :class="stepState(i) === 'pending' ? 'text-[color:var(--color-text-muted)]' : 'font-semibold text-[color:var(--color-text)]'"
            >
              {{ step.label }}
            </span>
            <span class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
              <template v-if="stepState(i) === 'done'">완료</template>
              <span v-else-if="stepState(i) === 'active'" class="text-[color:var(--color-accent)]">진행중</span>
              <template v-else>대기</template>
            </span>
          </li>
        </ul>
      </section>

      <div class="mt-8 flex gap-2">
        <template v-if="failed">
          <Button variant="secondary" size="lg" class="flex-1" @click="goList">목록으로</Button>
          <Button variant="primary" size="lg" class="flex-1" @click="retry">다시 시도</Button>
        </template>
        <template v-else>
          <Button variant="secondary" size="lg" class="flex-1" @click="goList">취소</Button>
          <Button variant="primary" size="lg" class="flex-1" @click="goList">내 영상 목록으로</Button>
        </template>
      </div>
      <p v-if="!failed" class="mt-2 text-center text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
        완료되면 내 영상에서 이어서 수정할 수 있어요.
      </p>
    </template>

    <Teleport to="#overlays">
      <Transition
        enter-active-class="transition-opacity duration-[var(--duration-base)]"
        leave-active-class="transition-opacity duration-[var(--duration-fast)]"
        enter-from-class="opacity-0"
        leave-to-class="opacity-0"
      >
        <div
          v-if="failed"
          class="fixed inset-0 z-[var(--z-modal)] flex items-center justify-center bg-[var(--color-bg-overlay)] px-5"
        >
          <div
            role="alertdialog"
            aria-modal="true"
            aria-labelledby="video-import-progress-failure-title"
            class="w-full max-w-sm rounded-[var(--radius-lg)] border border-red-200 bg-red-50 px-5 py-5 shadow-[var(--shadow-brand)]"
          >
            <div class="flex items-start gap-3">
              <span
                aria-hidden="true"
                class="mt-0.5 grid size-8 shrink-0 place-items-center rounded-full bg-red-100 text-sm font-extrabold text-red-600"
              >
                !
              </span>
              <div class="min-w-0 flex-1">
                <h2
                  id="video-import-progress-failure-title"
                  class="text-[length:var(--font-size-body)] font-bold text-red-700"
                >
                  등록에 실패했어요
                </h2>
                <p class="mt-1 text-[length:var(--font-size-label)] text-red-700">
                  {{ failMessage }}
                </p>
              </div>
            </div>
            <Button type="button" variant="secondary" size="lg" class="mt-5 w-full" @click="goList">
              확인
            </Button>
          </div>
        </div>
      </Transition>
    </Teleport>
  </main>
</template>
