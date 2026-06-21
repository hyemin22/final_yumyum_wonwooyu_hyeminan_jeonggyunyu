<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Button, Card } from '@/shared/design-system'
import { storyApi } from '../api'
import StoryCanvas from '../components/StoryCanvas.vue'
import StoryShareSurface from '../components/StoryShareSurface.vue'
import type { Story } from '../types'

const route = useRoute()
const router = useRouter()
const story = ref<Story | null>(null)
const blob = ref<Blob | null>(null)
const shareOpen = ref(true)
const loading = ref(false)
const error = ref<string | null>(null)

const storyId = computed(() => Number(route.params.id))

async function hydrateStory(): Promise<void> {
  if (!Number.isFinite(storyId.value)) {
    error.value = '올바른 스토리 ID가 아닙니다.'
    return
  }

  loading.value = true
  error.value = null

  try {
    story.value = await storyApi.getStory(storyId.value)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '스토리를 불러오지 못했습니다.'
  } finally {
    loading.value = false
  }
}

function handleRendered(payload: { blob: Blob }) {
  blob.value = payload.blob
}

function handleRenderError(renderError: Error) {
  error.value = renderError.message
  blob.value = null
}

function closeShare() {
  shareOpen.value = false
  void router.push(`/me/stories/${storyId.value}/actions`)
}

onMounted(() => {
  void hydrateStory()
})
</script>

<template>
  <div class="mx-auto flex w-full max-w-3xl flex-col gap-5 px-4 py-5 md:px-6">
    <Card radius="lg" class="space-y-5 p-5">
      <div class="space-y-1">
        <p class="text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-brand-deep)]">
          STORY SHARE
        </p>
        <h2 class="text-[length:var(--font-size-h1)] font-bold text-[color:var(--color-text)]">
          저장된 스토리를 다시 공유하세요.
        </h2>
      </div>

      <p v-if="loading" class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
        스토리를 불러오는 중입니다.
      </p>

      <p v-else-if="error" class="text-[length:var(--font-size-caption)] text-red-500">
        {{ error }}
      </p>

      <StoryCanvas
        v-else-if="story"
        :photos="story.photos"
        :date-label="story.date"
        :total-kcal="story.nutrition.totalKcal"
        carb-label="CARB"
        protein-label="PROTEIN"
        fat-label="FAT"
        @rendered="handleRendered"
        @error="handleRenderError"
      />

      <div class="grid gap-3 md:grid-cols-2">
        <Button variant="secondary" size="lg" @click="router.push(`/me/stories/${storyId}/actions`)">
          액션 시트로 돌아가기
        </Button>
        <Button size="lg" :disabled="!blob" @click="shareOpen = true">공유 열기</Button>
      </div>
    </Card>

    <StoryShareSurface
      :open="shareOpen"
      :blob="blob"
      title="스토리 공유"
      description="저장된 스토리를 다시 공유하거나 이미지로 저장할 수 있어요."
      @close="closeShare"
      @error="handleRenderError"
    />
  </div>
</template>
