<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Button, Card } from '@/shared/design-system'
import { useDeviceLayout } from '@/shared/composables/useDeviceLayout'
import { storyApi } from '../api'
import StoryCanvas from '../components/StoryCanvas.vue'
import StoryShareSurface from '../components/StoryShareSurface.vue'
import { useStoryDraft } from '../composables/useStoryDraft'

const router = useRouter()
const { isDesktop } = useDeviceLayout()
const draftStore = useStoryDraft()
const blob = ref<Blob | null>(null)
const shareOpen = ref(false)
const creating = ref(false)
const error = ref<string | null>(null)

const totalKcal = computed(() =>
  draftStore.selectedPhotoSources.value.reduce((sum, source) => sum + (source.nutrition.kcal ?? 0), 0),
)

function handleRendered(payload: { blob: Blob }) {
  blob.value = payload.blob
  error.value = null
}

function handleRenderError(renderError: Error) {
  blob.value = null
  error.value = renderError.message
}

function openShareSurface() {
  if (!blob.value) return
  shareOpen.value = true
}

async function handleCreateStory(): Promise<void> {
  if (creating.value || draftStore.draft.value.selectedPhotoIds.length === 0) return

  creating.value = true
  error.value = null

  try {
    const story = await storyApi.createStory({
      kind: draftStore.draft.value.kind,
      date: draftStore.draft.value.date,
      photoIds: draftStore.draft.value.selectedPhotoIds,
    })
    void router.push(`/stories/${story.id}/complete`)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '스토리 생성에 실패했습니다.'
  } finally {
    creating.value = false
  }
}

onMounted(() => {
  if (draftStore.selectedStoryPhotos.value.length === 0 || isDesktop.value) {
    void router.replace({ name: 'story-create' })
  }
})
</script>

<template>
  <div class="mx-auto flex w-full max-w-3xl flex-col gap-5 px-4 py-5 md:px-6">
    <Card radius="lg" class="space-y-5 p-5">
      <div class="space-y-1">
        <p class="text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-brand-deep)]">
          STORY PREVIEW
        </p>
        <h2 class="text-[length:var(--font-size-h1)] font-bold text-[color:var(--color-text)]">
          선택한 사진으로 스토리를 확인하고 공유하세요.
        </h2>
      </div>

      <StoryCanvas
        :photos="draftStore.selectedStoryPhotos.value"
        :date-label="draftStore.draft.value.date"
        :total-kcal="totalKcal"
        carb-label="CARB"
        protein-label="PROTEIN"
        fat-label="FAT"
        @rendered="handleRendered"
        @error="handleRenderError"
      />

      <div class="rounded-[var(--radius-md)] bg-[var(--color-bg-muted)] px-4 py-3">
        <p class="text-[length:var(--font-size-body)] font-semibold text-[color:var(--color-text)]">
          {{ draftStore.selectedStoryPhotos.value.length }}장의 사진이 현재 순서대로 반영됩니다.
        </p>
        <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
          공유 전에 다시 사진 선택 화면으로 돌아가 순서를 조정할 수 있습니다.
        </p>
      </div>

      <p v-if="error" class="text-[length:var(--font-size-caption)] text-red-500">
        {{ error }}
      </p>

      <div class="grid gap-3 md:grid-cols-3">
        <Button variant="secondary" size="lg" @click="router.push({ name: 'story-photo-picker' })">
          사진 다시 선택
        </Button>
        <Button variant="secondary" size="lg" :disabled="!blob" @click="openShareSurface">
          공유/저장
        </Button>
        <Button size="lg" :loading="creating" :disabled="!blob" @click="handleCreateStory">
          스토리 생성 완료
        </Button>
      </div>
    </Card>

    <StoryShareSurface
      :open="shareOpen"
      :blob="blob"
      title="스토리 공유"
      description="현재 미리보기를 공유하거나 이미지로 저장할 수 있어요."
      @close="shareOpen = false"
      @error="handleRenderError"
    />
  </div>
</template>
