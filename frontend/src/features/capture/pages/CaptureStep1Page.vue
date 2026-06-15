<script setup lang="ts">
/**
 * STEP1 식사+사진(1장) — 프로토타입: CaptureV1 / CaptureWebV1
 * 라우트: /capture
 * 다음: 업로드(POST /meals) 성공 → /home + 전역 분석 스낵바(capture3) 폴링 시작.
 */
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { Button, Card, Input } from '@/shared/design-system'
import { captureApi } from '../api'
import { useCaptureStore } from '../store'
import type { MealSlot } from '../types'
import { isApiError } from '@/shared/services/http'

const router = useRouter()
const captureStore = useCaptureStore()
const { analyzing } = storeToRefs(captureStore)

// 클라에서 동기로 거를 수 있는 기준만 검사 — JPEG/PNG, ≤10MB.
// 해상도(≤30MP)는 디코딩이 필요해 서버 PhotoValidator가 권위 있게 검증(초과 시 422→안전 문구).
const ALLOWED_TYPES = ['image/jpeg', 'image/png']
const MAX_BYTES = 10 * 1024 * 1024

const slotOptions: { key: MealSlot; label: string }[] = [
  { key: 'breakfast', label: '아침' },
  { key: 'lunch', label: '점심' },
  { key: 'dinner', label: '저녁' },
  { key: 'snack', label: '간식' },
]
const slot = ref<MealSlot>('dinner')
const time = ref('19:00')
const photo = ref<File | null>(null)
const submitting = ref(false)
const fileError = ref<string | null>(null)
const submitError = ref<string | null>(null)
const fileInput = ref<HTMLInputElement | null>(null)

// 진행 중인 분석이 끝날 때까지 새 제출을 막아 이전 작업이 유실되지 않게 한다.
const canSubmit = computed(() => photo.value !== null && time.value.length > 0 && !analyzing.value)

function pickPhoto() {
  fileInput.value?.click()
}

function onFileChange(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  fileError.value = null
  submitError.value = null
  photo.value = null
  if (!ALLOWED_TYPES.includes(file.type)) {
    fileError.value = 'JPG 또는 PNG 사진만 올릴 수 있어요.'
    return
  }
  if (file.size > MAX_BYTES) {
    fileError.value = '10MB 이하 사진만 올릴 수 있어요.'
    return
  }
  photo.value = file
}

/** 서버 detail·스키마 진단을 그대로 노출하지 않고 code별 안전 문구로 매핑한다. */
function submitErrorMessage(e: unknown): string {
  if (isApiError(e)) {
    if (e.code === 'INVALID_INPUT') {
      return '사진을 등록할 수 없어요. JPG·PNG, 10MB 이하의 다른 사진으로 다시 시도해 주세요.'
    }
    if (e.isNetworkError) return '네트워크 연결을 확인하고 다시 시도해 주세요.'
  }
  return '등록 중 문제가 생겼어요. 잠시 후 다시 시도해 주세요.'
}

async function onSubmit() {
  if (!canSubmit.value || submitting.value || !photo.value) return
  submitting.value = true
  submitError.value = null
  try {
    // eaten_at은 "오늘 날짜 + 입력 시각"으로 합성된다(STEP1엔 날짜 입력이 없음 — 오늘 기록 전제).
    const { id, status } = await captureApi.postMeal({
      photo: photo.value,
      slot: slot.value,
      time: time.value,
    })
    captureStore.enqueue({ id, status })
    router.push('/home')
  } catch (e: unknown) {
    submitError.value = submitErrorMessage(e)
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="min-h-dvh bg-[var(--color-bg)]">
    <header
      class="flex items-center gap-3 border-b border-[var(--color-border)] bg-[var(--color-bg-surface)] px-5 py-4"
    >
      <button
        type="button"
        :aria-label="'뒤로'"
        class="text-[length:var(--font-size-h2)] font-bold text-[color:var(--color-text)]"
        @click="router.back()"
      >
        ←
      </button>
      <h1 class="text-[length:var(--font-size-h2)] font-extrabold text-[color:var(--color-text)]">
        끼니 기록
      </h1>
    </header>

    <main class="mx-auto flex max-w-screen-md flex-col gap-6 px-5 py-6">
      <Card variant="surface" radius="lg" class="flex flex-col gap-4 p-5">
        <fieldset class="flex flex-col gap-2">
          <legend
            class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]"
          >
            끼니 선택
          </legend>
          <div class="flex flex-wrap gap-2">
            <button
              v-for="opt in slotOptions"
              :key="opt.key"
              type="button"
              :aria-pressed="slot === opt.key"
              :class="[
                'rounded-[var(--radius-pill)] px-4 py-2 text-[length:var(--font-size-label)] font-semibold transition-colors',
                slot === opt.key
                  ? 'bg-[var(--color-brand)] text-[color:var(--color-text-on-brand)] shadow-[var(--shadow-brand)]'
                  : 'border border-[var(--color-border)] text-[color:var(--color-text-soft)] hover:bg-[var(--color-bg-muted)]',
              ]"
              @click="slot = opt.key"
            >
              {{ opt.label }}
            </button>
          </div>
        </fieldset>

        <Input
          v-model="time"
          label="시각"
          type="time"
          size="lg"
          helper="잘못 기록한 시간은 나중에 수정할 수 있어요."
        />
      </Card>

      <Card variant="surface" radius="lg" class="p-5">
        <p
          class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]"
        >
          사진
        </p>
        <input
          ref="fileInput"
          type="file"
          accept="image/jpeg,image/png"
          class="hidden"
          @change="onFileChange"
        />
        <button
          type="button"
          aria-label="사진 추가"
          :class="[
            'mt-3 flex aspect-square w-full items-center justify-center rounded-[var(--radius-lg)] border-2 border-dashed transition-colors',
            photo
              ? 'border-[var(--color-brand)] bg-[var(--color-brand-tint)] text-[color:var(--color-brand-deep)]'
              : 'border-[var(--color-border)] bg-[var(--color-bg-muted)] text-[color:var(--color-text-muted)] hover:border-[var(--color-brand)]',
          ]"
          @click="pickPhoto"
        >
          <span
            v-if="photo"
            class="flex flex-col items-center gap-1 text-[length:var(--font-size-label)] font-semibold"
          >
            <span aria-hidden="true" class="text-[30px]">✓</span>
            {{ photo.name }}
          </span>
          <span
            v-else
            class="flex flex-col items-center gap-1 text-[length:var(--font-size-label)] font-semibold"
          >
            <span aria-hidden="true" class="text-[30px]">＋</span>
            사진 추가
          </span>
        </button>
        <p
          v-if="fileError"
          role="alert"
          class="mt-2 text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-accent-hover)]"
        >
          {{ fileError }}
        </p>
        <p class="mt-2 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
          업로드한 사진은 AI가 영양 분석에 사용해요. 원본은 S3에만 저장됩니다.
        </p>
      </Card>

      <div class="flex flex-col gap-2">
        <p
          v-if="submitError"
          role="alert"
          class="text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-accent-hover)]"
        >
          {{ submitError }}
        </p>
        <p
          v-else-if="analyzing"
          class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
        >
          이전 끼니를 분석하고 있어요. 끝나면 등록할 수 있어요.
        </p>
        <Button
          size="lg"
          variant="primary"
          :disabled="!canSubmit"
          :loading="submitting"
          @click="onSubmit"
        >
          등록
        </Button>
      </div>
    </main>
  </div>
</template>
