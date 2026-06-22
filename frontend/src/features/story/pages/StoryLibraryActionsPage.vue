<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { BottomSheet } from '@/shared/design-system'
import { storyApi } from '../api'
import { renderStoryCanvas, storyCanvasToBlob } from '../canvas/renderStoryCanvas'
import { useStoryShare } from '../composables/useStoryShare'

const route = useRoute()
const router = useRouter()
const deleting = ref(false)
const downloading = ref(false)
const error = ref<string | null>(null)
const storyId = computed(() => Number(route.params.id))
const { downloadStoryBlob } = useStoryShare()
function close() {
  void router.push({ name: 'story-library' })
}
function share() {
  void router.push(`/me/stories/${storyId.value}/share`)
}

async function download(): Promise<void> {
  if (!Number.isFinite(storyId.value) || downloading.value) return
  downloading.value = true
  error.value = null
  try {
    const story = await storyApi.getStory(storyId.value)
    const canvas = await renderStoryCanvas(story.photos, {
      dateLabel: story.date,
      totalKcalLabel: `${story.nutrition.totalKcal ?? 0}`,
      macroLabels: {
        carb: `${story.nutrition.carbG ?? 0}g 탄수`,
        protein: `${story.nutrition.proteinG ?? 0}g 단백`,
        fat: `${story.nutrition.fatG ?? 0}g 지방`,
      },
      imageCrossOrigin: 'anonymous',
    })
    await downloadStoryBlob(await storyCanvasToBlob(canvas), {
      fileName: `nyamnyam-${story.date}.png`,
    })
    close()
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : '스토리를 다운로드하지 못했습니다.'
  } finally {
    downloading.value = false
  }
}

async function remove(): Promise<void> {
  if (!Number.isFinite(storyId.value) || deleting.value) return
  if (!window.confirm('스토리를 삭제할까요? 선택한 이미지가 영구 삭제되며 되돌릴 수 없어요.'))
    return
  deleting.value = true
  error.value = null
  try {
    await storyApi.deleteStory(storyId.value)
    await router.push({ name: 'story-library', query: { refresh: String(Date.now()) } })
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : '스토리를 삭제하지 못했습니다.'
  } finally {
    deleting.value = false
  }
}
</script>

<template>
  <BottomSheet :open="true" title="스토리 관리" size="sm" @close="close">
    <div class="overflow-hidden rounded-[12px] border border-[#23301a]/10 bg-white text-[#23301a]">
      <button
        type="button"
        class="flex w-full items-center gap-3 border-b border-[#23301a]/[.07] px-4 py-3.5 text-left"
        @click="share"
      >
        <span class="w-5 text-center">↗</span
        ><span class="flex-1 text-[13px] font-semibold">공유</span
        ><span class="text-[#a7ad9c]">›</span>
      </button>
      <button
        type="button"
        class="flex w-full items-center gap-3 border-b border-[#23301a]/[.07] px-4 py-3.5 text-left disabled:opacity-50"
        :disabled="downloading"
        @click="download"
      >
        <span class="w-5 text-center">↓</span
        ><span class="flex-1 text-[13px] font-semibold">{{
          downloading ? '다운로드 중...' : '다운로드'
        }}</span
        ><span class="text-[#a7ad9c]">›</span>
      </button>
      <button
        type="button"
        class="flex w-full items-center gap-3 px-4 py-3.5 text-left text-[#c0392b] disabled:opacity-50"
        :disabled="deleting"
        @click="remove"
      >
        <span class="w-5 text-center">🗑</span
        ><span class="flex-1 text-[13px] font-semibold">{{
          deleting ? '삭제 중...' : '삭제'
        }}</span>
      </button>
    </div>
    <p v-if="error" class="mt-3 rounded-[8px] bg-[#fbe4e0] px-3 py-2 text-[11px] text-[#c0392b]">
      {{ error }}
    </p>
    <button
      type="button"
      class="mt-3 h-10 w-full rounded-[8px] bg-[#eef2e6] text-xs font-bold text-[#6a7360]"
      :disabled="deleting"
      @click="close"
    >
      닫기
    </button>
  </BottomSheet>
</template>
