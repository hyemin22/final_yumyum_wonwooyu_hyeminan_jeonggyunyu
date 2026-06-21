<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useDeviceLayout } from '@/shared/composables/useDeviceLayout'
import { storyApi } from '../api'
import StoryCanvas from '../components/StoryCanvas.vue'
import StoryShareSurface from '../components/StoryShareSurface.vue'
import { useStoryDraft } from '../composables/useStoryDraft'
import { useStoryShare } from '../composables/useStoryShare'

const router = useRouter()
const { isDesktop } = useDeviceLayout()
const { downloadStoryBlob } = useStoryShare()
const draftStore = useStoryDraft()
const blob = ref<Blob | null>(null)
const shareOpen = ref(false)
const creating = ref(false)
const error = ref<string | null>(null)
const totalKcal = computed(() =>
  draftStore.selectedPhotoSources.value.reduce(
    (sum, source) => sum + (source.nutrition.kcal ?? 0),
    0,
  ),
)

function handleRendered(payload: { blob: Blob }) {
  blob.value = payload.blob
  error.value = null
}
function handleError(reason: Error) {
  blob.value = null
  error.value = reason.message
}

async function create(): Promise<void> {
  if (creating.value || !blob.value) return
  creating.value = true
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
  await downloadStoryBlob(blob.value, { fileName: `nyamnyam-${draftStore.draft.value.date}.png` })
}

onMounted(() => {
  if (draftStore.selectedStoryPhotos.value.length === 0 || isDesktop.value)
    void router.replace({ name: 'story-create' })
})
</script>

<template>
  <section class="fixed inset-0 z-40 flex flex-col bg-white text-[#23301a] md:hidden">
    <header class="relative flex h-[52px] shrink-0 items-center justify-between px-3.5">
      <button
        type="button"
        class="text-[18px]"
        @click="router.push({ name: 'story-photo-picker' })"
      >
        ←
      </button>
      <div class="absolute inset-x-0 text-center pointer-events-none">
        <h1 class="text-xs font-bold">스토리 미리보기</h1>
        <p class="mt-0.5 text-[8px] tracking-wider text-[#a7ad9c]">720 × 1280 · 단일 템플릿</p>
      </div>
      <button
        type="button"
        class="relative z-10 text-[11px] font-bold text-[#f5821f] disabled:opacity-40"
        :disabled="!blob || creating"
        @click="create"
      >
        📚 저장
      </button>
    </header>

    <div class="flex min-h-0 flex-1 items-center justify-center bg-[#e8e6e0] px-5 py-3">
      <StoryCanvas
        class="h-full max-h-[560px]"
        :photos="draftStore.selectedStoryPhotos.value"
        :date-label="draftStore.draft.value.date"
        :total-kcal="totalKcal"
        resolution-badge
        @rendered="handleRendered"
        @error="handleError"
      />
    </div>

    <div class="shrink-0 space-y-2 bg-white px-3.5 py-3">
      <p v-if="error" class="rounded-[8px] bg-[#fbe4e0] px-3 py-2 text-[10px] text-[#c0392b]">
        {{ error }}
      </p>
      <div class="grid grid-cols-2 gap-2">
        <button
          type="button"
          class="h-[42px] rounded-[8px] border border-[#23301a]/10 text-xs font-bold disabled:opacity-40"
          :disabled="!blob"
          @click="download"
        >
          ↓ 기기에 저장
        </button>
        <button
          type="button"
          class="h-[42px] rounded-[8px] bg-[#f5821f] text-xs font-bold text-white disabled:opacity-40"
          :disabled="!blob"
          @click="shareOpen = true"
        >
          ↗ 공유
        </button>
      </div>
      <button
        type="button"
        class="h-10 w-full rounded-[8px] bg-[#79c12f] text-xs font-bold text-white disabled:opacity-40"
        :disabled="!blob || creating"
        @click="create"
      >
        {{ creating ? '저장 중...' : '스토리 생성 완료' }}
      </button>
    </div>

    <StoryShareSurface
      :open="shareOpen"
      :blob="blob"
      :description="`${draftStore.draft.value.date} · ${totalKcal.toLocaleString('ko-KR')} KCAL`"
      @close="shareOpen = false"
      @error="handleError"
    />
  </section>
</template>
