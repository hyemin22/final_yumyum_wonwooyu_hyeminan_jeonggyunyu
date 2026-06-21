<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useDeviceLayout } from '@/shared/composables/useDeviceLayout'
import StoryShareSurface from '../components/StoryShareSurface.vue'
import { renderStoryCanvas, storyCanvasToBlob } from '../canvas/renderStoryCanvas'
import { useStoryDraft } from '../composables/useStoryDraft'

const router = useRouter()
const { isDesktop } = useDeviceLayout()
const draftStore = useStoryDraft()
const blob = ref<Blob | null>(null)

async function prepareBlob(): Promise<void> {
  if (draftStore.selectedStoryPhotos.value.length === 0) {
    void router.replace({ name: 'story-create' })
    return
  }

  const totalKcal = draftStore.selectedPhotoSources.value.reduce(
    (sum, source) => sum + (source.nutrition.kcal ?? 0),
    0,
  )

  const canvas = await renderStoryCanvas(draftStore.selectedStoryPhotos.value, {
    dateLabel: draftStore.draft.value.date,
    totalKcalLabel: `${Math.round(totalKcal)} kcal`,
    macroLabels: {
      carb: 'CARB',
      protein: 'PROTEIN',
      fat: 'FAT',
    },
  })
  blob.value = await storyCanvasToBlob(canvas)
}

onMounted(() => {
  if (draftStore.selectedStoryPhotos.value.length === 0 || isDesktop.value) {
    void router.replace({ name: 'story-create' })
    return
  }

  void prepareBlob()
})
</script>

<template>
  <StoryShareSurface
    :open="true"
    :blob="blob"
    title="스토리 공유"
    description="현재 미리보기를 공유하거나 이미지로 저장할 수 있어요."
    @close="router.push({ name: 'story-create' })"
  />
</template>
