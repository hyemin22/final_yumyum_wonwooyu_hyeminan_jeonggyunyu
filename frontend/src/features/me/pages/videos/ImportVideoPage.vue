<script setup lang="ts">
/**
 * 영상 가져오기 - 링크 입력.
 */
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Button, Card, Icon } from '@/shared/design-system'
import { isApiError } from '@/shared/services/http'
import { extractYoutubeId } from '@/features/recipe/youtube'
import { meService } from '../../api'

const router = useRouter()

const url = ref('')
const submitting = ref(false)
const inputError = ref<string | null>(null)
const failureReason = ref<string | null>(null)

const isValid = computed(() => extractYoutubeId(url.value.trim()) !== null)

async function pasteFromClipboard() {
  try {
    const text = await navigator.clipboard.readText()
    if (text) {
      url.value = text.trim()
      inputError.value = null
      failureReason.value = null
    }
  } catch {
    // Clipboard access can fail in some browsers; keep manual entry available.
  }
}

async function submit() {
  if (submitting.value) return
  inputError.value = null
  failureReason.value = null

  if (!isValid.value) {
    inputError.value = '유튜브 영상 링크를 확인해 주세요.'
    return
  }

  submitting.value = true
  try {
    const res = await meService.startImport({ source: 'youtube', source_url: url.value.trim() })
    router.replace(`/me/videos/import/${res.recipe_id}`)
  } catch (e: unknown) {
    if (isApiError(e) && (e.status === 409 || e.code === 'RECIPE_URL_DUPLICATE')) {
      failureReason.value = '이미 등록한 영상이에요.'
    } else if (isApiError(e) && (e.status === 400 || e.code === 'INVALID_INPUT')) {
      failureReason.value = '링크를 읽지 못했어요. 유튜브 영상 링크를 다시 확인해 주세요.'
    } else {
      failureReason.value = '등록에 실패했어요. 잠시 후 다시 시도해 주세요.'
    }
    submitting.value = false
  }
}
</script>

<template>
  <main class="w-full bg-[var(--color-bg)] px-5 py-6 md:mx-auto md:max-w-screen-sm">
    <form class="flex flex-col gap-6" @submit.prevent="submit">
      <fieldset class="flex flex-col gap-2">
        <legend class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
          어디에서 레시피 영상을 가져올까요?
        </legend>
        <div class="grid grid-cols-2 gap-3">
          <Card variant="accent-tint" radius="lg" class="flex flex-col gap-0.5 border-2 border-[var(--color-accent)] p-4">
            <span class="text-[length:var(--font-size-body)] font-bold text-[color:var(--color-accent)]">YouTube</span>
            <span class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">영상 / 쇼츠</span>
          </Card>
          <Card
            variant="muted"
            radius="lg"
            class="cursor-not-allowed flex flex-col gap-0.5 p-4 opacity-50"
            aria-disabled="true"
            title="준비중"
          >
            <span class="text-[length:var(--font-size-body)] font-bold text-[color:var(--color-text-muted)]">Instagram</span>
            <span class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">릴스 · 준비중</span>
          </Card>
        </div>
      </fieldset>

      <div class="flex flex-col gap-1.5">
        <label for="import-url" class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
          영상 링크
        </label>
        <div class="flex gap-2">
          <input
            id="import-url"
            v-model="url"
            type="url"
            inputmode="url"
            placeholder="https://youtu.be/..."
            :aria-invalid="inputError ? true : undefined"
            class="h-12 min-w-0 flex-1 rounded-[var(--radius-md)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-3 text-[length:var(--font-size-body)] text-[color:var(--color-text)] placeholder:text-[color:var(--color-text-muted)] focus:border-[var(--color-brand)] focus:outline-none focus:shadow-[var(--ring-brand)]"
            @input="
              inputError = null
              failureReason = null
            "
          />
          <Button type="button" variant="secondary" size="lg" @click="pasteFromClipboard">
            <Icon name="clipboard" aria-hidden="true" class="mr-0.5" /> 붙여넣기
          </Button>
        </div>
        <p
          v-if="inputError"
          aria-live="polite"
          class="text-[length:var(--font-size-label)] text-[color:var(--color-accent-hover)]"
        >
          {{ inputError }}
        </p>
        <p v-else class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
          유튜브 영상 링크(자막 있는 영상)만 지원해요.
        </p>
      </div>

      <Card variant="accent-tint" radius="lg" class="flex flex-col gap-1 p-4">
        <p class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-accent)]">비동기로 등록돼요</p>
        <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
          등록 버튼을 누르면 바로 마이 &gt; 내 영상에 추가되고, 분석·추출은 백그라운드에서 진행돼요.
        </p>
        <p class="mt-0.5 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
          업로드하면 AI가 레시피를 자동 추출하고, 검토 후 공개해요.
        </p>
      </Card>

      <Button type="submit" variant="primary" size="lg" class="w-full" :loading="submitting" :disabled="!isValid">
        등록하기
      </Button>
    </form>

    <Teleport to="#overlays">
      <Transition
        enter-active-class="transition-opacity duration-[var(--duration-base)]"
        leave-active-class="transition-opacity duration-[var(--duration-fast)]"
        enter-from-class="opacity-0"
        leave-to-class="opacity-0"
      >
        <div
          v-if="failureReason"
          class="fixed inset-0 z-[var(--z-modal)] flex items-center justify-center bg-[var(--color-bg-overlay)] px-5"
        >
          <div
            role="alertdialog"
            aria-modal="true"
            aria-labelledby="video-import-failure-title"
            class="w-full max-w-sm rounded-[var(--radius-lg)] border border-red-200 bg-red-50 px-5 py-5 shadow-[var(--shadow-brand)]"
          >
            <div class="flex items-start gap-3">
              <span
                aria-hidden="true"
                class="mt-0.5 grid size-8 shrink-0 place-items-center rounded-full bg-red-100 text-[length:var(--font-size-label)] font-extrabold text-red-600"
              >
                !
              </span>
              <div class="min-w-0 flex-1">
                <h2
                  id="video-import-failure-title"
                  class="text-[length:var(--font-size-body)] font-bold text-red-700"
                >
                  등록에 실패했어요
                </h2>
                <p class="mt-1 text-[length:var(--font-size-label)] text-red-700">
                  {{ failureReason }}
                </p>
              </div>
            </div>
            <Button type="button" variant="secondary" size="lg" class="mt-5 w-full" @click="failureReason = null">
              확인
            </Button>
          </div>
        </div>
      </Transition>
    </Teleport>
  </main>
</template>
