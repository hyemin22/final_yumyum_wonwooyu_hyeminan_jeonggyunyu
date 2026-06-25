<script setup lang="ts">
/**
 * STEP1 식사+사진(1장) — 프로토타입: CaptureV1 / CaptureWebV1
 * 라우트: /capture
 * 다음: 업로드(POST /meals) 성공 → /home + 전역 분석 스낵바(capture3) 폴링 시작.
 */
import { computed, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { Button, Card, Icon, Input } from '@/shared/design-system'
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

function defaultTime(): string {
  const now = new Date()
  return now.toTimeString().slice(0, 5) // "HH:MM"
}

function defaultSlot(): MealSlot {
  const h = new Date().getHours()
  if (h >= 4 && h < 11) return 'breakfast'
  if (h >= 11 && h < 16) return 'lunch'
  if (h >= 16 && h < 22) return 'dinner'
  return 'snack'
}

const slot = ref<MealSlot>(defaultSlot())
const time = ref(defaultTime())
const photo = ref<File | null>(null)
const photoObjectUrl = ref<string | null>(null)
const submitting = ref(false)
const fileError = ref<string | null>(null)
const submitError = ref<string | null>(null)
const fileInput = ref<HTMLInputElement | null>(null)
const isDragging = ref(false)

// 진행 중인 분석이 끝날 때까지 새 제출을 막아 이전 작업이 유실되지 않게 한다.
const canSubmit = computed(() => photo.value !== null && time.value.length > 0 && !analyzing.value)

function pickPhoto() {
  fileInput.value?.click()
}

/** 파일 유효성 검사 + photo 세팅 — onFileChange·onDrop 공용. */
function handleFile(file: File) {
  fileError.value = null
  submitError.value = null
  photo.value = null
  // 이전 ObjectURL 해제 (메모리 누수 방지)
  if (photoObjectUrl.value) {
    URL.revokeObjectURL(photoObjectUrl.value)
    photoObjectUrl.value = null
  }
  if (!ALLOWED_TYPES.includes(file.type)) {
    fileError.value = 'JPG 또는 PNG 사진만 올릴 수 있어요.'
    return
  }
  if (file.size > MAX_BYTES) {
    fileError.value = '10MB 이하 사진만 올릴 수 있어요.'
    return
  }
  photo.value = file
  photoObjectUrl.value = URL.createObjectURL(file)
}

onUnmounted(() => {
  if (photoObjectUrl.value) URL.revokeObjectURL(photoObjectUrl.value)
})

function onFileChange(e: Event) {
  const file = (e.target as HTMLInputElement).files?.[0]
  if (file) handleFile(file)
}

function onDragOver(e: DragEvent) {
  if (e.dataTransfer?.types.includes('Files')) isDragging.value = true
}

function onDragLeave() {
  isDragging.value = false
}

function onDrop(e: DragEvent) {
  isDragging.value = false
  const file = e.dataTransfer?.files?.[0]
  if (file) handleFile(file)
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
  <main class="mx-auto flex max-w-screen-md flex-col gap-6 bg-white px-5 py-6">
      <div class="flex flex-col gap-4">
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

        <div class="flex flex-col gap-1.5 items-start mt-2">
          <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">시각</p>
          <label class="relative inline-flex h-9 items-center gap-1.5 rounded-full border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-4 text-[13px] font-bold text-[color:var(--color-text)] hover:bg-[var(--color-bg-muted)] transition-colors">
            {{ time }}
            <span aria-hidden="true" class="text-[9px]">▾</span>
            <input
              type="time"
              v-model="time"
              class="absolute inset-0 opacity-0 w-full h-full cursor-pointer"
            />
          </label>
        </div>
      </div>

      <div class="flex flex-col gap-2">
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
          aria-label="사진 추가 또는 파일 탐색기에서 선택"
          :class="[
            'mt-1 flex aspect-square w-full flex-col items-center justify-center gap-3 rounded-[var(--radius-lg)] border-2 border-dashed transition-colors',
            photo
              ? 'border-[var(--color-brand)] bg-[var(--color-brand-tint)] text-[color:var(--color-brand-deep)]'
              : isDragging
                ? 'border-[var(--color-brand)] bg-[var(--color-accent-tint)] text-[color:var(--color-brand-deep)]'
                : 'border-[var(--color-border)] bg-[var(--color-bg-muted)] text-[color:var(--color-text-muted)] hover:border-[var(--color-brand)]',
          ]"
          @click="pickPhoto"
          @dragover.prevent="onDragOver"
          @dragleave="onDragLeave"
          @drop.prevent="onDrop"
        >
          <span
            v-if="photo && photoObjectUrl"
            class="flex w-full flex-col items-center gap-2 px-4"
          >
            <img
              :src="photoObjectUrl"
              :alt="photo.name"
              class="max-h-48 w-full rounded-[var(--radius-md)] object-contain"
            />
            <span class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-brand-deep)]">
              탭해서 변경
            </span>
          </span>
          <template v-else>
            <Icon name="camera-fill" aria-hidden="true" class="text-[36px] text-[color:var(--color-text-soft)]" />
            <span class="text-[length:var(--font-size-label)] font-semibold">
              {{ isDragging ? '여기에 놓기' : '사진을 끌어다 놓거나 클릭해서 선택' }}
            </span>
            <span class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
              JPG · PNG · 10MB 이하
            </span>
          </template>
        </button>
        <p
          v-if="fileError"
          role="alert"
          class="mt-2 text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-accent-hover)]"
        >
          {{ fileError }}
        </p>
        <p class="mt-2 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
          업로드한 사진은 AI가 식단과 영양을 분석하는 데만 사용해요.
        </p>
      </div>

      <div class="flex flex-col gap-2 mt-4">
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
        <!-- 취소/등록 버튼 행 -->
        <div class="flex gap-3">
          <Button
            size="lg"
            variant="secondary"
            class="flex-1"
            :disabled="submitting"
            @click="router.push('/home')"
          >
            취소
          </Button>
          <Button
            size="lg"
            variant="primary"
            class="flex-1"
            :disabled="!canSubmit"
            :loading="submitting"
            @click="onSubmit"
          >
            등록
          </Button>
        </div>
      </div>
  </main>
</template>
