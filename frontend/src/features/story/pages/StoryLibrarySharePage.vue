<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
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
    class="min-h-[calc(100dvh-56px)] bg-[#e8e6e0] p-4 text-[#23301a] md:h-[calc(100dvh-64px)] md:min-h-0 md:p-[22px]"
  >
    <div class="mx-auto flex h-full max-w-[900px] flex-col items-center justify-center gap-3">
      <div class="flex items-center gap-2">
        <span class="rounded-full bg-[#e9f5d1] px-3 py-1 text-[10px] font-bold text-[#55962a]"
          >✓ 저장됨</span
        >
        <h1 class="text-xs font-bold">스토리 다시 공유</h1>
      </div>
      <p v-if="loading" class="py-24 text-[14px] text-[#a7ad9c]">스토리를 불러오는 중...</p>
      <p v-else-if="error && !story" class="py-24 text-[14px] text-[#c0392b]">{{ error }}</p>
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
        <button
          type="button"
          class="h-[42px] rounded-[8px] border border-[#23301a]/10 bg-white text-xs font-bold"
          @click="close"
        >
          ← 돌아가기
        </button>
        <button
          type="button"
          class="h-[42px] rounded-[8px] bg-[#f5821f] text-xs font-bold text-white disabled:opacity-40"
          :disabled="!blob"
          @click="shareOpen = true"
        >
          ↗ 공유 열기
        </button>
      </div>
      <p v-if="error && story" class="text-[10px] text-[#c0392b]">{{ error }}</p>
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
