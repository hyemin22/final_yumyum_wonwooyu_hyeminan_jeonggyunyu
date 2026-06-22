<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterView, useRouter } from 'vue-router'
import { storyApi } from '../api'
import StoryCanvas from '../components/StoryCanvas.vue'
import StoryPhotoGrid from '../components/StoryPhotoGrid.vue'
import StoryShareSurface from '../components/StoryShareSurface.vue'
import { createStoryDraft, provideStoryDraft } from '../composables/useStoryDraft'
import { useStoryShare } from '../composables/useStoryShare'

const router = useRouter()
const draftStore = provideStoryDraft(createStoryDraft())
const { downloadStoryBlob } = useStoryShare()
const blob = ref<Blob | null>(null)
const shareOpen = ref(false)
const creating = ref(false)
const error = ref<string | null>(null)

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
    await router.push(`/stories/${story.id}/complete`)
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : '스토리를 저장하지 못했습니다.'
  } finally {
    creating.value = false
  }
}

async function download(): Promise<void> {
  if (!blob.value) return
  try {
    await downloadStoryBlob(blob.value, { fileName: `nyamnyam-${draftStore.draft.value.date}.png` })
  } catch (reason) {
    handleRenderError(reason instanceof Error ? reason : new Error('이미지를 저장하지 못했습니다.'))
  }
}

onMounted(() => void draftStore.hydratePhotoSources())
</script>

<template>
  <main
    class="story-editor relative min-h-[calc(100dvh-56px)] bg-[#e8e6e0] text-[#23301a] md:h-[calc(100dvh-64px)] md:min-h-0 md:overflow-hidden md:p-[18px]"
  >
    <header class="relative flex h-[52px] items-center justify-between bg-white px-3.5 md:hidden">
      <button type="button" class="text-[20px]" aria-label="닫기" @click="router.push('/')">
        ×
      </button>
      <div class="pointer-events-none absolute inset-x-0 text-center">
        <h1 class="text-xs font-bold">스토리 만들기</h1>
        <p class="mt-0.5 text-[8px] tracking-wider text-[#a7ad9c]">720 × 1280 · 단일 템플릿</p>
      </div>
        <button
          type="button"
          class="relative z-10 text-[11px] font-bold text-[#f5821f] disabled:opacity-40"
          :disabled="selectedCount === 0 || creating"
          @click="saveStory"
        >
          📚 저장
      </button>
    </header>

    <div
      class="mx-auto grid h-[calc(100dvh-108px)] max-w-[1200px] grid-cols-1 md:h-full md:grid-cols-[220px_minmax(260px,1fr)_200px] md:gap-3.5"
    >
      <aside
        class="hidden min-h-0 flex-col rounded-[12px] border border-[#23301a]/[.07] bg-white p-3.5 md:flex"
      >
        <h2 class="text-xs font-bold">식단 사진 선택</h2>
        <p class="mt-0.5 text-[9px] text-[#a7ad9c]">내가 올린 사진 중 최대 3장</p>
        <div class="mt-2 flex items-center justify-between">
          <span class="text-[10px] font-semibold text-[#f5821f]">선택 {{ selectedCount }} / 3</span>
          <input
            :value="draftStore.draft.value.date"
            type="date"
            class="w-[118px] bg-transparent text-[9px] text-[#6a7360]"
            @change="draftStore.setDate(($event.target as HTMLInputElement).value)"
          />
        </div>
        <div class="story-scroll mt-2 min-h-0 flex-1 overflow-y-auto">
          <p
            v-if="draftStore.loadingSources.value"
            class="py-8 text-center text-[10px] text-[#a7ad9c]"
          >
            사진을 불러오는 중...
          </p>
          <p
            v-else-if="draftStore.photoSources.value.length === 0"
            class="rounded-[8px] bg-[#eef2e6] px-3 py-8 text-center text-[10px] leading-relaxed text-[#6a7360]"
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
        <h2 class="hidden text-xs font-bold md:block">스토리 미리보기</h2>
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
            class="flex aspect-[9/16] h-full max-h-[520px] flex-col items-center justify-center rounded-[12px] bg-[#23301a] px-8 text-center text-white shadow-[0_16px_48px_rgba(0,0,0,.3)] md:max-h-full"
          >
            <span class="text-[30px]">🖼</span>
            <strong class="mt-3 text-[14px]">식단 사진을 선택해주세요</strong>
            <span class="mt-1 text-[10px] text-white/55">최대 3장을 선택한 순서대로 배치해요</span>
          </div>
        </div>
        <button
          type="button"
          class="h-9 w-full max-w-[360px] rounded-[8px] border border-[#f5821f] bg-[#ffe8d0] text-[11px] font-bold text-[#f5821f] md:hidden"
          @click="router.push({ name: 'story-photo-picker' })"
        >
          🖼 사진 선택
        </button>
        <div class="grid w-full max-w-[360px] grid-cols-2 gap-2 md:hidden">
          <button
            type="button"
            class="h-[42px] rounded-[8px] border border-[#23301a]/10 bg-white text-xs font-bold disabled:opacity-40"
            :disabled="!blob"
            @click="download"
          >
            ↓ 기기에 저장
          </button>
          <button
            type="button"
            class="h-[42px] rounded-[8px] bg-[#f5821f] text-xs font-bold text-white shadow-[0_6px_16px_rgba(245,130,31,.32)] disabled:opacity-40"
            :disabled="!blob"
            @click="shareOpen = true"
          >
            ↗ 공유
          </button>
        </div>
      </section>

      <aside
        class="hidden flex-col gap-2.5 rounded-[12px] border border-[#23301a]/[.07] bg-white p-3.5 md:flex"
      >
        <h2 class="text-xs font-bold">내보내기</h2>
        <p class="text-[9px] text-[#a7ad9c]">720 × 1280 · 단일 템플릿</p>
        <hr class="my-1.5 border-[#23301a]/[.07]" />
        <button
          type="button"
          class="h-10 rounded-[8px] bg-[#f5821f] text-xs font-bold text-white disabled:opacity-40"
          :disabled="selectedCount === 0 || creating"
          @click="saveStory"
        >
          {{ creating ? '저장 중...' : '📚 저장' }}
        </button>
        <button
          type="button"
          class="h-9 rounded-[8px] border border-[#23301a]/10 bg-white text-[11px] font-bold disabled:opacity-40"
          :disabled="!blob"
          @click="download"
        >
          ↓ 기기에 저장
        </button>
        <button
          type="button"
          class="h-9 rounded-[8px] border border-[#f0d800] bg-[#fee500] text-[11px] font-extrabold text-[#1a1a1a] disabled:opacity-40"
          :disabled="!blob"
          @click="shareOpen = true"
        >
          <span class="mr-1 rounded-[4px] bg-[#1a1a1a] px-1 py-0.5 text-[8px] text-[#fee500]"
            >K</span
          >
          공유하기
        </button>
        <p class="mt-auto text-[9px] leading-relaxed text-[#a7ad9c]">
          <b class="text-[#6a7360]">저장</b>하면 내 라이브러리에 보관되어<br />마이 › 스토리에서
          다시 볼 수 있어요.
        </p>
      </aside>
    </div>

    <p
      v-if="error"
      class="fixed bottom-3 left-1/2 z-20 -translate-x-1/2 rounded-[8px] bg-[#c0392b] px-4 py-2 text-xs text-white"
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
    <StoryShareSurface
      :open="shareOpen"
      :blob="blob"
      :description="`${draftStore.draft.value.date} · ${totalKcal.toLocaleString('ko-KR')} KCAL`"
      @close="shareOpen = false"
      @error="handleRenderError"
    />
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
