<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterView, useRouter } from 'vue-router'
import { Button, Icon } from '@/shared/design-system'
import { storyApi } from '../api'
import StoryCanvas from '../components/StoryCanvas.vue'
import StoryPhotoGrid from '../components/StoryPhotoGrid.vue'
import { createStoryDraft, provideStoryDraft } from '../composables/useStoryDraft'
import { useStoryShare } from '../composables/useStoryShare'

const router = useRouter()
const draftStore = provideStoryDraft(createStoryDraft())
const { downloadStoryBlob, shareStoryBlob } = useStoryShare()
const blob = ref<Blob | null>(null)
const creating = ref(false)
const error = ref<string | null>(null)
const savedStoryId = ref<number | null>(null)

const selectedCount = computed(() => draftStore.draft.value.selectedPhotoIds.length)
const totalKcal = computed(() =>
  draftStore.selectedPhotoSources.value.reduce((sum, item) => sum + (item.nutrition.kcal ?? 0), 0),
)
const carb = computed(
  () =>
    `${Math.round(draftStore.selectedPhotoSources.value.reduce((sum, item) => sum + (item.nutrition.carbG ?? 0), 0))}g 탄수`,
)
const protein = computed(
  () =>
    `${Math.round(draftStore.selectedPhotoSources.value.reduce((sum, item) => sum + (item.nutrition.proteinG ?? 0), 0))}g 단백`,
)
const fat = computed(
  () =>
    `${Math.round(draftStore.selectedPhotoSources.value.reduce((sum, item) => sum + (item.nutrition.fatG ?? 0), 0))}g 지방`,
)

function handleRendered(payload: { blob: Blob }) {
  blob.value = payload.blob
  error.value = null
}

function handleRenderError(renderError: Error) {
  blob.value = null
  error.value = renderError.message
}

async function saveStory(): Promise<void> {
  if (creating.value || selectedCount.value === 0) return
  creating.value = true
  error.value = null
  try {
    const story = await storyApi.createStory({
      kind: draftStore.draft.value.kind,
      date: draftStore.draft.value.date,
      photoIds: draftStore.draft.value.selectedPhotoIds,
    })
    // F5: 저장 후 상세로 이동하지 않고 현재 화면에서 완료 상태로 전환
    savedStoryId.value = story.id
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : '스토리를 저장하지 못했습니다.'
  } finally {
    creating.value = false
  }
}

async function download(): Promise<void> {
  if (!blob.value) return
  try {
    await downloadStoryBlob(blob.value, { fileName: `snapeat-${draftStore.draft.value.date}.png` })
  } catch (reason) {
    handleRenderError(reason instanceof Error ? reason : new Error('이미지를 저장하지 못했습니다.'))
  }
}

async function share(): Promise<void> {
  if (!blob.value) return
  try {
    await shareStoryBlob(blob.value, {
      fileName: `snapeat-${draftStore.draft.value.date}.png`,
      text: `${draftStore.draft.value.date} · ${totalKcal.value.toLocaleString('ko-KR')} KCAL`,
    })
  } catch (reason) {
    handleRenderError(reason instanceof Error ? reason : new Error('공유에 실패했습니다.'))
  }
}

onMounted(() => void draftStore.hydratePhotoSources())
</script>

<template>
  <main
    class="story-editor relative min-h-[calc(100dvh-56px)] bg-[var(--color-bg-canvas)] text-[color:var(--color-text)] md:h-[calc(100dvh-64px)] md:min-h-0 md:overflow-hidden md:p-[18px]"
  >
    <header class="relative flex h-[52px] items-center justify-between bg-[var(--color-bg-surface)] border-b border-[var(--color-border-soft)] px-3.5 md:hidden">
      <button
        type="button"
        class="grid h-9 w-9 place-items-center rounded-[var(--radius-sm)] transition-colors hover:bg-[var(--color-bg-muted)]"
        aria-label="닫기"
        @click="router.push('/')"
      >
        <Icon name="close" class="text-[length:var(--font-size-h2)]" />
      </button>
      <div class="pointer-events-none absolute inset-x-0 text-center">
        <h1 class="text-[length:var(--font-size-label)] font-bold">스토리 만들기</h1>
        <p class="mt-0.5 text-[length:var(--font-size-caption)] tracking-wider text-[color:var(--color-text-muted)]">720 × 1280 · 단일 템플릿</p>
      </div>
      <!-- 저장 완료 후: 스토리 상세 진입 버튼 -->
      <button
        v-if="savedStoryId"
        type="button"
        class="relative z-10 text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-brand-deep)]"
        @click="router.push(`/stories/${savedStoryId}`)"
      >
        스토리 상세 →
      </button>
      <!-- 저장 전: 저장 버튼 -->
      <button
        v-else
        type="button"
        class="relative z-10 text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-accent)] disabled:opacity-40"
        :disabled="selectedCount === 0 || creating"
        @click="saveStory"
      >
        {{ creating ? '저장 중...' : '저장' }}
      </button>
    </header>

    <div
      class="mx-auto grid h-[calc(100dvh-108px)] max-w-[1200px] grid-cols-1 md:h-full md:grid-cols-[220px_minmax(260px,1fr)_200px] md:gap-3.5"
    >
      <aside
        class="hidden min-h-0 flex-col rounded-[var(--radius-md)] border border-[var(--color-border-soft)] bg-[var(--color-bg-surface)] p-3.5 md:flex"
      >
        <h2 class="text-[length:var(--font-size-label)] font-bold">식단 사진 선택</h2>
        <p class="mt-0.5 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">내가 올린 사진 중 최대 3장</p>
        <div class="mt-2 flex items-center justify-between">
          <span class="text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-accent)]">선택 {{ selectedCount }} / 3</span>
          <input
            :value="draftStore.draft.value.date"
            type="date"
            class="w-[118px] bg-transparent text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]"
            @change="draftStore.setDate(($event.target as HTMLInputElement).value)"
          />
        </div>
        <div class="story-scroll mt-2 min-h-0 flex-1 overflow-y-auto">
          <p
            v-if="draftStore.loadingSources.value"
            class="py-8 text-center text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
          >
            사진을 불러오는 중...
          </p>
          <p
            v-else-if="draftStore.photoSources.value.length === 0"
            class="rounded-[var(--radius-sm)] bg-[var(--color-bg-tint)] px-3 py-8 text-center text-[length:var(--font-size-caption)] leading-f5-relaxed text-[color:var(--color-text-soft)]"
          >
            이 날짜에 선택할 수 있는 식단 사진이 없어요.
          </p>
          <StoryPhotoGrid
            v-else
            :items="draftStore.photoSources.value"
            :selected-photo-ids="draftStore.draft.value.selectedPhotoIds"
            :columns="2"
            compact
            @toggle="draftStore.togglePhotoSelection"
          />
        </div>
      </aside>

      <section
        class="flex min-h-0 flex-col items-center justify-center gap-2 px-3 py-2 md:px-0 md:py-0"
      >
        <h2 class="hidden text-[length:var(--font-size-label)] font-bold md:block">스토리 미리보기</h2>
        <div class="flex min-h-0 flex-1 items-center justify-center">
          <StoryCanvas
            v-if="draftStore.selectedStoryPhotos.value.length"
            class="h-full max-h-[640px] md:max-h-full"
            :photos="draftStore.selectedStoryPhotos.value"
            :date-label="draftStore.draft.value.date"
            :total-kcal="totalKcal"
            :carb-label="carb"
            :protein-label="protein"
            :fat-label="fat"
            resolution-badge
            @rendered="handleRendered"
            @error="handleRenderError"
          />
          <div
            v-else
            class="flex aspect-[9/16] h-full max-h-[520px] flex-col items-center justify-center rounded-[var(--radius-md)] bg-[var(--color-bg-hero)] px-8 text-center text-[color:var(--color-text-on-hero)] shadow-[var(--shadow-md)] md:max-h-full"
          >
            <Icon name="image" class="text-[length:var(--font-size-display)]" aria-hidden="true" />
            <strong class="mt-3 text-[length:var(--font-size-label)]">식단 사진을 선택해주세요</strong>
            <span class="mt-1 text-[length:var(--font-size-caption)] text-[color:var(--color-text-on-hero-soft)]">최대 3장을 선택한 순서대로 배치해요</span>
          </div>
        </div>
        <button
          type="button"
          class="h-9 w-full max-w-[360px] rounded-[var(--radius-sm)] border border-[var(--color-accent)] bg-[var(--color-accent-tint)] text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-accent)] md:hidden"
          @click="router.push({ name: 'story-photo-picker' })"
        >
          <Icon name="image" aria-hidden="true" class="mr-0.5" /> 사진 선택
        </button>
        <div class="grid w-full max-w-[360px] grid-cols-2 gap-2 md:hidden">
          <Button
            variant="secondary"
            size="lg"
            class="w-full"
            :disabled="!blob"
            @click="download"
          >
            <Icon name="arrow-down" aria-hidden="true" class="mr-0.5" /> 저장
          </Button>
          <Button
            variant="accent"
            size="lg"
            class="w-full"
            :disabled="!blob"
            @click="share"
          >
            공유
          </Button>
        </div>
      </section>

      <aside
        class="hidden flex-col gap-2.5 rounded-[var(--radius-md)] border border-[var(--color-border-soft)] bg-[var(--color-bg-surface)] p-3.5 md:flex"
      >
        <h2 class="text-[length:var(--font-size-label)] font-bold">내보내기</h2>
        <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">720 × 1280 · 단일 템플릿</p>
        <hr class="my-1.5 border-[var(--color-border-soft)]" />
        <!-- 저장 완료 후: 완료 버튼(비활성) + 스토리 상세 버튼 -->
        <template v-if="savedStoryId">
          <Button
            variant="secondary"
            size="md"
            class="w-full"
            disabled
          >
            완료 ✓
          </Button>
          <Button
            variant="primary"
            size="md"
            class="w-full"
            @click="router.push(`/stories/${savedStoryId}`)"
          >
            스토리 상세 →
          </Button>
        </template>
        <!-- 저장 전: 저장 버튼 -->
        <Button
          v-else
          variant="primary"
          size="md"
          class="w-full"
          :disabled="selectedCount === 0 || creating"
          @click="saveStory"
        >
          {{ creating ? '저장 중...' : '저장' }}
        </Button>
        <Button
          variant="secondary"
          size="sm"
          class="w-full"
          :disabled="!blob"
          @click="download"
        >
          <Icon name="arrow-down" aria-hidden="true" class="mr-0.5" /> 기기에 저장
        </Button>
        <Button
          variant="kakao"
          size="sm"
          class="w-full"
          :disabled="!blob"
          @click="share"
        >
          공유하기
        </Button>
        <p class="mt-auto text-[length:var(--font-size-caption)] leading-f5-relaxed text-[color:var(--color-text-muted)]">
          <b class="text-[color:var(--color-text-soft)]">저장</b>하면 내 라이브러리에 보관되어<br />마이 › 스토리에서
          다시 볼 수 있어요.
        </p>
      </aside>
    </div>

    <p
      v-if="error"
      class="fixed bottom-3 left-1/2 z-20 -translate-x-1/2 rounded-[var(--radius-sm)] bg-[var(--color-error)] px-4 py-2 text-[length:var(--font-size-caption)] text-white"
    >
      {{ error }}
    </p>

    <RouterView v-slot="{ Component }">
      <Transition
        enter-active-class="transition duration-200 ease-out"
        enter-from-class="translate-y-3 opacity-0"
        leave-active-class="transition duration-150 ease-in"
        leave-to-class="translate-y-2 opacity-0"
      >
        <component :is="Component" />
      </Transition>
    </RouterView>
  </main>
</template>

<style scoped>
.story-scroll::-webkit-scrollbar {
  display: none;
}
.story-scroll {
  scrollbar-width: none;
}
</style>
