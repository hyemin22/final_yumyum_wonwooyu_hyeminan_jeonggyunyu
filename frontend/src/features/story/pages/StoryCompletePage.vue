<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { storyApi } from '../api'
import StoryCanvas from '../components/StoryCanvas.vue'
import StoryShareSurface from '../components/StoryShareSurface.vue'
import { useStoryShare } from '../composables/useStoryShare'
import type { Story } from '../types'

const route = useRoute()
const router = useRouter()
const { downloadStoryBlob } = useStoryShare()
const story = ref<Story | null>(null)
const blob = ref<Blob | null>(null)
const shareOpen = ref(false)
const loading = ref(false)
const deleting = ref(false)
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

async function download(): Promise<void> {
  if (blob.value && story.value)
    await downloadStoryBlob(blob.value, { fileName: `nyamnyam-${story.value.date}.png` })
}

async function remove(): Promise<void> {
  if (!window.confirm('스토리를 삭제할까요? 완성된 이미지가 영구 삭제되며 되돌릴 수 없어요.'))
    return
  deleting.value = true
  try {
    await storyApi.deleteStory(storyId.value)
    await router.push('/me/stories')
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : '스토리를 삭제하지 못했습니다.'
  } finally {
    deleting.value = false
  }
}

onMounted(() => void hydrate())
</script>

<template>
  <main
    class="min-h-[calc(100dvh-56px)] bg-[#e8e6e0] text-[#23301a] md:h-[calc(100dvh-64px)] md:min-h-0 md:p-[22px]"
  >
    <header class="flex h-[52px] items-center justify-between bg-white px-3.5 md:hidden">
      <button type="button" class="text-[18px]" @click="router.push('/me/stories')">←</button>
      <div class="text-center">
        <h1 class="text-xs font-bold">완성된 스토리</h1>
        <p class="mt-0.5 text-[8px] tracking-wider text-[#a7ad9c]">720 × 1280 · 단일 템플릿</p>
      </div>
      <button
        type="button"
        class="text-[11px] font-bold text-[#c0392b]"
        :disabled="deleting"
        @click="remove"
      >
        🗑 삭제
      </button>
    </header>

    <div
      v-if="loading"
      class="flex h-[60vh] items-center justify-center text-[14px] text-[#6a7360]"
    >
      완성된 스토리를 불러오는 중...
    </div>
    <div
      v-else-if="error && !story"
      class="flex h-[60vh] flex-col items-center justify-center gap-3 text-[14px] text-[#c0392b]"
    >
      <p>{{ error }}</p>
      <button class="rounded-[8px] border px-4 py-2" @click="hydrate">다시 시도</button>
    </div>
    <div
      v-else-if="story"
      class="mx-auto grid h-[calc(100dvh-108px)] max-w-[960px] grid-cols-1 md:h-full md:grid-cols-[1fr_300px] md:gap-4"
    >
      <section class="flex min-h-0 flex-col items-center justify-center gap-2.5 p-3 md:p-0">
        <div class="hidden items-center gap-2 md:flex">
          <span class="rounded-full bg-[#e9f5d1] px-3 py-1 text-[10px] font-bold text-[#55962a]"
            >✓ 완성됨</span
          >
          <h1 class="text-xs font-bold">완성된 스토리</h1>
        </div>
        <div class="flex min-h-0 flex-1 items-center justify-center">
          <StoryCanvas
            class="h-full max-h-[600px] md:max-h-full"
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
        </div>
      </section>

      <aside
        class="flex shrink-0 flex-col gap-3 bg-white p-3.5 md:rounded-[14px] md:border md:border-[#23301a]/[.07] md:p-[18px]"
      >
        <div class="hidden md:block">
          <h2 class="text-[16px] font-extrabold">{{ story.date }}</h2>
          <p class="mt-1 text-[10px] text-[#a7ad9c]">
            720 × 1280 · 단일 템플릿 · 라이브러리 저장됨
          </p>
        </div>
        <hr class="hidden border-[#23301a]/[.07] md:block" />
        <div
          class="flex items-start gap-2 rounded-[10px] border border-[#23301a]/[.07] bg-[#eef2e6] px-3 py-2.5"
        >
          <span>🔒</span>
          <p class="text-[10.5px] leading-relaxed text-[#6a7360]">
            완성된 스토리는 <b>수정할 수 없어요.</b> 다시 저장하거나 공유만 할 수 있어요.
          </p>
        </div>
        <p v-if="error" class="text-[10px] text-[#c0392b]">{{ error }}</p>
        <div class="grid grid-cols-2 gap-2 md:mt-auto md:grid-cols-1">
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
            class="h-[42px] rounded-[8px] border border-[#f0d800] bg-[#fee500] text-xs font-extrabold text-[#1a1a1a] disabled:opacity-40"
            :disabled="!blob"
            @click="shareOpen = true"
          >
            <span class="mr-1 rounded-[4px] bg-[#1a1a1a] px-1 py-0.5 text-[8px] text-[#fee500]"
              >K</span
            >
            공유
          </button>
          <button
            type="button"
            class="hidden h-[38px] rounded-[8px] border border-[#e3b3ad] text-[11px] font-bold text-[#c0392b] md:block"
            :disabled="deleting"
            @click="remove"
          >
            🗑 스토리 삭제
          </button>
        </div>
      </aside>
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
