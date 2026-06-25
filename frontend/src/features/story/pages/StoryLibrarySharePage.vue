<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Button, Icon } from '@/shared/design-system'
import { storyApi } from '../api'
import StoryCanvas from '../components/StoryCanvas.vue'
import StoryShareSurface from '../components/StoryShareSurface.vue'
import type { Story } from '../types'

const route = useRoute()
const router = useRouter()
const story = ref<Story | null>(null)
const blob = ref<Blob | null>(null)
const shareOpen = ref(false)
const loading = ref(false)
const error = ref<string | null>(null)
const storyId = computed(() => Number(route.params.id))

async function hydrate(): Promise<void> {
  if (!Number.isFinite(storyId.value)) {
    error.value = '올바른 스토리 ID가 아닙니다.'
    return
  }
  loading.value = true
  try {
    story.value = await storyApi.getStory(storyId.value)
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : '스토리를 불러오지 못했습니다.'
  } finally {
    loading.value = false
  }
}

function close() {
  void router.push(`/me/stories/${storyId.value}/actions`)
}
onMounted(() => void hydrate())
</script>

<template>
  <main
    class="min-h-[calc(100dvh-56px)] bg-[var(--color-bg-canvas)] p-4 text-[color:var(--color-text)] md:h-[calc(100dvh-64px)] md:min-h-0 md:p-[22px]"
  >
    <div class="mx-auto flex h-full max-w-[900px] flex-col items-center justify-center gap-3">
      <div class="flex items-center gap-2">
        <span class="inline-flex items-center gap-1 rounded-full bg-[var(--color-brand-tint)] px-3 py-1 text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-brand-deep)]">
          <Icon name="check" aria-hidden="true" />저장됨
        </span>
        <h1 class="text-[length:var(--font-size-label)] font-bold">스토리 다시 공유</h1>
      </div>
      <p v-if="loading" class="py-24 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">스토리를 불러오는 중...</p>
      <p v-else-if="error && !story" class="py-24 text-[length:var(--font-size-label)] text-[color:var(--color-error)]">{{ error }}</p>
      <StoryCanvas
        v-else-if="story"
        class="min-h-0 flex-1"
        :photos="story.photos"
        :date-label="story.date"
        :total-kcal="story.nutrition.totalKcal"
        :carb-label="`${story.nutrition.carbG ?? 0}g 탄수`"
        :protein-label="`${story.nutrition.proteinG ?? 0}g 단백`"
        :fat-label="`${story.nutrition.fatG ?? 0}g 지방`"
        resolution-badge
        @rendered="blob = $event.blob"
        @error="error = $event.message"
      />
      <div class="grid w-full max-w-[360px] grid-cols-2 gap-2">
        <Button
          variant="secondary"
          size="lg"
          class="w-full"
          @click="close"
        >
          <Icon name="arrow-left" aria-hidden="true" class="mr-0.5" /> 돌아가기
        </Button>
        <Button
          variant="accent"
          size="lg"
          class="w-full"
          :disabled="!blob"
          @click="shareOpen = true"
        >
          공유 열기
        </Button>
      </div>
      <p v-if="error && story" class="text-[length:var(--font-size-caption)] text-[color:var(--color-error)]">{{ error }}</p>
    </div>
    <StoryShareSurface
      :open="shareOpen"
      :blob="blob"
      :description="story ? `${story.date} · ${story.nutrition.totalKcal ?? 0} KCAL` : ''"
      @close="shareOpen = false"
      @error="error = $event.message"
    />
  </main>
</template>
