<script setup lang="ts">
/**
 * 영상 가져오기 — 진행 중 (importVideo2, UploadV2/WebImportV2) — 라우트: /me/videos/import/:id
 *
 * 명세(my.md#importVideo2): 원형 진행률 + 단계 체크리스트. ASYNC 폴링
 * GET /my-recipes/{id}/status → { status, stage? }. status=review 도달 시 수정 허브로,
 * failed 시 실패 UI. recipeId 주소화 → 이탈 후 재진입 시 resume.
 *
 * stage 매핑(델타): BE는 transcript→ai 2단계만 emit → 프로토타입 5단계 체크리스트에 근사 매핑.
 */
import { ref, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Button } from '@/shared/design-system'
import { useAsyncJob } from '@/shared/composables/useAsyncJob'
import { meService } from '../../api'

const props = defineProps<{ id: string }>()
const router = useRouter()

const numericId = computed(() => (/^\d+$/.test(props.id) ? Number(props.id) : null))

// 진행 단계(휘발성) — statusFn 부수효과로 갱신해 체크리스트에 노출(useAsyncJob 은 status만 반환).
const stage = ref<string | null>(null)

const job = useAsyncJob<void>(
  () => Promise.reject(new Error('import POST는 링크 입력 화면에서 수행 — resume만 사용')),
  async (recipeId) => {
    const res = await meService.getImportStatus(recipeId)
    stage.value = res.stage ?? null
    return { status: res.status }
  },
  {
    intervalMs: 1800,
    backoffMs: 3000,
    backoffAfter: 12,
    maxAttempts: 80, // import 파이프라인은 길 수 있어 상한을 넉넉히
    doneWhen: (s) => s === 'review' || s === 'live',
    failWhen: (s) => s === 'failed',
  },
)

// id 변경마다 폴링을 재시작한다 — vue-router 가 /me/videos/import/:id 사이에서 같은 컴포넌트
// 인스턴스를 재사용해도(param-reused-route-stale) 이전 id job 이 새 화면에 누수되지 않게 reset 후 resume.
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

// review/live 도달 → 등록 후 수정 허브로 교체(뒤로가기 시 진행 화면으로 안 돌아오게 replace).
// 현재 라우트 param 이 아닌 **완료된 job 의 recipeId**(`job.id`)로 이동 — 이전 job 완료가
// 새 id 의 편집 화면으로 잘못 보내지 않게 한다.
watch(job.state, (s) => {
  if (s === 'done' && job.id.value !== null) {
    router.replace(`/me/videos/${job.id.value}/edit`)
  }
})

// ── 단계 체크리스트(프로토타입 5단계) ──
const STEPS = [
  { label: '영상 다운로드' },
  { label: '오디오·자막 추출' },
  { label: 'AI 레시피 분석' },
  { label: '영양정보 계산' },
  { label: '게시' },
] as const

// 현재 진행 인덱스 — (status, stage) → 0..4. failed면 null.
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

const STEP_PCT = [20, 40, 65, 85, 97]
const percent = computed(() => {
  if (job.state.value === 'failed') return 0
  const cur = currentStep.value
  return cur === null ? 0 : (STEP_PCT[Math.min(cur, 4)] ?? 0)
})

// SVG 링 — r=52, 둘레≈326.7. offset 으로 진행 표시.
const RADIUS = 52
const CIRC = 2 * Math.PI * RADIUS
const dashOffset = computed(() => CIRC * (1 - percent.value / 100))

const failed = computed(() => job.state.value === 'failed')
const failMessage = computed(() => {
  if (job.reason.value === 'timeout') return '분석이 예상보다 오래 걸려요. 잠시 후 내 영상에서 다시 확인해 주세요.'
  if (job.reason.value === 'error') return '네트워크 문제로 상태를 확인하지 못했어요. 잠시 후 다시 시도해 주세요.'
  return '영상을 분석하지 못했어요. 자막이 없거나 요리 영상이 아닐 수 있어요.'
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
      <!-- 진행 카드 -->
      <div class="flex flex-col items-center gap-4 rounded-[var(--radius-lg)] bg-[var(--color-accent-tint)] px-6 py-8">
        <div class="relative grid size-32 place-items-center">
          <svg class="size-32 -rotate-90" viewBox="0 0 120 120" aria-hidden="true">
            <circle cx="60" cy="60" :r="RADIUS" fill="none" stroke="var(--color-bg-surface)" stroke-width="10" />
            <circle
              v-if="!failed"
              cx="60"
              cy="60"
              :r="RADIUS"
              fill="none"
              stroke="var(--color-accent)"
              stroke-width="10"
              stroke-linecap="round"
              :stroke-dasharray="CIRC"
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
            {{ failed ? failMessage : '영상에서 레시피와 영양정보를 분석하고 있어요. 잠시 다른 일 보셔도 돼요.' }}
          </p>
        </div>
      </div>

      <!-- 단계 체크리스트 -->
      <section v-if="!failed" class="mt-6">
        <h2 class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">진행 단계</h2>
        <ul class="mt-2 flex flex-col">
          <li
            v-for="(step, i) in STEPS"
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
              <span v-else-if="stepState(i) === 'active'" class="text-[color:var(--color-accent)]">진행중…</span>
              <template v-else>대기</template>
            </span>
          </li>
        </ul>
      </section>

      <!-- 액션 -->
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
        완료되면 알림으로 알려드려요
      </p>
    </template>
  </main>
</template>
