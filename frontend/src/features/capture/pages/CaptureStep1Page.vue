<script setup lang="ts">
/**
 * STEP1 식사+사진(1장) — 프로토타입: CaptureV1 / CaptureWebV1
 * 라우트: /capture
 * 다음: STEP3 스낵바 (미구현, [등록]시 mock 토스트 후 /home)
 */
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Button, Card, Input } from '@/shared/design-system'

const router = useRouter()

type Slot = 'breakfast' | 'lunch' | 'dinner' | 'snack'
const slotOptions: { key: Slot; label: string }[] = [
  { key: 'breakfast', label: '아침' },
  { key: 'lunch', label: '점심' },
  { key: 'dinner', label: '저녁' },
  { key: 'snack', label: '간식' },
]
const slot = ref<Slot>('dinner')
const time = ref('19:00')
const photoSelected = ref(false)
const submitting = ref(false)

const canSubmit = computed(() => photoSelected.value && time.value.length > 0)

function pickPhoto() {
  // TODO(capture): 시스템 갤러리 / 파일 선택 트리거.
  photoSelected.value = true
}

async function onSubmit() {
  if (!canSubmit.value || submitting.value) return
  submitting.value = true
  try {
    // TODO(capture): POST /meals (multipart), ASYNC 패턴 — {id, status} 반환 후 분석 폴링.
    await new Promise((r) => setTimeout(r, 400))
    router.push('/home')
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="min-h-dvh bg-[var(--color-bg)]">
    <header class="flex items-center gap-3 border-b border-[var(--color-border)] bg-[var(--color-bg-surface)] px-5 py-4">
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
          <legend class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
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
        <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
          사진
        </p>
        <button
          type="button"
          aria-label="사진 추가"
          :class="[
            'mt-3 flex aspect-square w-full items-center justify-center rounded-[var(--radius-lg)] border-2 border-dashed transition-colors',
            photoSelected
              ? 'border-[var(--color-brand)] bg-[var(--color-brand-tint)] text-[color:var(--color-brand-deep)]'
              : 'border-[var(--color-border)] bg-[var(--color-bg-muted)] text-[color:var(--color-text-muted)] hover:border-[var(--color-brand)]',
          ]"
          @click="pickPhoto"
        >
          <span v-if="photoSelected" class="flex flex-col items-center gap-1 text-[length:var(--font-size-label)] font-semibold">
            <span aria-hidden="true" class="text-[30px]">✓</span>
            사진이 선택됐어요
          </span>
          <span v-else class="flex flex-col items-center gap-1 text-[length:var(--font-size-label)] font-semibold">
            <span aria-hidden="true" class="text-[30px]">＋</span>
            사진 추가
          </span>
        </button>
        <p class="mt-2 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
          업로드한 사진은 AI가 영양 분석에 사용해요. 원본은 S3에만 저장됩니다.
        </p>
      </Card>

      <Button
        size="lg"
        variant="primary"
        :disabled="!canSubmit"
        :loading="submitting"
        @click="onSubmit"
      >
        등록
      </Button>
    </main>
  </div>
</template>
