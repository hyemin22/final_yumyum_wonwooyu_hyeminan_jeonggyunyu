<script setup lang="ts">
/**
 * 영상 가져오기 — 링크 입력 (importVideo, UploadV1/WebImportV1) — 라우트: /me/videos/import
 *
 * 명세(my.md#importVideo): 플랫폼 탭 + URL 입력(붙여넣기) + 옵션 + 비동기 등록 안내 + 등록 CTA.
 * 등록 → POST /my-recipes/import → { recipe_id, status:"processing" } → 진행 화면으로.
 * BE는 youtube만 지원(instagram → 400) → Instagram 탭은 준비중·비활성. 기본 YouTube.
 * 옵션(AI 자동추출·공개 범위)은 대응 API 필드가 없어 캡처 정합 표시용(델타).
 */
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { Button, Card } from '@/shared/design-system'
import { isApiError } from '@/shared/services/http'
import { extractYoutubeId } from '@/features/recipe/youtube'
import { meService } from '../../api'

const router = useRouter()

const url = ref('')
const submitting = ref(false)
const error = ref<string | null>(null)

// 유튜브 링크 형태(11자 video id 추출 가능)만 등록 허용 — BE도 youtube 전용.
const isValid = computed(() => extractYoutubeId(url.value.trim()) !== null)

async function pasteFromClipboard() {
  try {
    const text = await navigator.clipboard.readText()
    if (text) {
      url.value = text.trim()
      error.value = null
    }
  } catch {
    // 클립보드 접근 거부/미지원 — 직접 입력으로 폴백(조용히 무시).
  }
}

async function submit() {
  if (submitting.value) return
  error.value = null
  if (!isValid.value) {
    error.value = '유튜브 영상 링크를 확인해 주세요.'
    return
  }
  submitting.value = true
  try {
    const res = await meService.startImport({ source: 'youtube', source_url: url.value.trim() })
    router.replace(`/me/videos/import/${res.recipe_id}`)
  } catch (e: unknown) {
    if (isApiError(e) && (e.status === 409 || e.code === 'RECIPE_URL_DUPLICATE')) {
      error.value = '이미 등록한 영상이에요.'
    } else if (isApiError(e) && e.status === 400) {
      error.value = '지원하지 않는 링크예요. 유튜브 영상 링크를 입력해 주세요.'
    } else {
      error.value = '등록에 실패했어요. 잠시 후 다시 시도해 주세요.'
    }
    submitting.value = false
  }
}
</script>

<template>
  <main class="w-full bg-[var(--color-bg)] px-5 py-6 md:mx-auto md:max-w-screen-sm">
    <form class="flex flex-col gap-6" @submit.prevent="submit">
      <!-- 플랫폼 선택 -->
      <fieldset class="flex flex-col gap-2">
        <legend class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
          어디에 올라온 영상인가요?
        </legend>
        <div class="grid grid-cols-2 gap-3">
          <Card variant="accent-tint" radius="lg" class="flex flex-col gap-0.5 border-2 border-[var(--color-accent)] p-4">
            <span class="text-[length:var(--font-size-body)] font-bold text-[color:var(--color-accent)]">YouTube</span>
            <span class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">영상 / 쇼츠</span>
          </Card>
          <div
            aria-disabled="true"
            title="준비중"
            class="flex flex-col gap-0.5 rounded-[var(--radius-lg)] border border-[var(--color-border)] bg-[var(--color-bg-muted)] p-4 opacity-60"
          >
            <span class="text-[length:var(--font-size-body)] font-bold text-[color:var(--color-text-muted)]">Instagram</span>
            <span class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">릴스 · 준비중</span>
          </div>
        </div>
      </fieldset>

      <!-- URL 입력 -->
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
            :aria-invalid="error ? true : undefined"
            class="h-12 min-w-0 flex-1 rounded-[var(--radius-md)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-3 text-[length:var(--font-size-body)] text-[color:var(--color-text)] placeholder:text-[color:var(--color-text-muted)] focus:border-[var(--color-brand)] focus:outline-none focus:shadow-[var(--ring-brand)]"
            @input="error = null"
          />
          <Button type="button" variant="secondary" size="lg" @click="pasteFromClipboard">
            📋 붙여넣기
          </Button>
        </div>
        <p v-if="error" aria-live="polite" class="text-[length:var(--font-size-label)] text-[color:var(--color-accent-hover)]">
          {{ error }}
        </p>
        <p v-else class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
          유튜브 영상 링크(자막 있는 영상)만 지원해요.
        </p>
      </div>

      <!-- 옵션(표시 전용 — 대응 API 필드 없음) -->
      <Card variant="surface" radius="lg" class="flex flex-col">
        <div class="flex items-center justify-between px-4 py-3.5">
          <span class="text-[length:var(--font-size-body)] font-semibold text-[color:var(--color-text)]">AI 레시피 자동 추출</span>
          <span class="rounded-full bg-[var(--color-accent-tint)] px-2.5 py-1 text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-accent)]">ON</span>
        </div>
        <div class="flex items-center justify-between border-t border-[var(--color-border-soft)] px-4 py-3.5">
          <span class="text-[length:var(--font-size-body)] font-semibold text-[color:var(--color-text)]">공개 범위</span>
          <span class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">검토 후 공개</span>
        </div>
      </Card>

      <!-- 비동기 등록 안내 -->
      <Card variant="accent-tint" radius="lg" class="flex flex-col gap-1 p-4">
        <p class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-accent)]">비동기로 등록돼요</p>
        <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
          등록 버튼을 누르면 바로 마이 &gt; 내 영상에 추가되고, 분석·추출은 백그라운드에서 진행돼요.
        </p>
      </Card>

      <Button type="submit" variant="primary" size="lg" class="w-full" :loading="submitting" :disabled="!isValid">
        등록하기 →
      </Button>
    </form>
  </main>
</template>
