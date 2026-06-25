<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Button, Card, Icon } from '@/shared/design-system'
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
    await downloadStoryBlob(blob.value, { fileName: `snapeat-${story.value.date}.png` })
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
    class="min-h-[calc(100dvh-56px)] bg-[var(--color-bg-canvas)] text-[color:var(--color-text)] md:h-[calc(100dvh-64px)] md:min-h-0 md:p-[22px]"
  >
    <header class="flex h-[52px] items-center justify-between border-b border-[var(--color-border-soft)] bg-[var(--color-bg-surface)] px-3.5 md:hidden">
      <button
        type="button"
        class="grid h-9 w-9 place-items-center rounded-[var(--radius-sm)] transition-colors hover:bg-[var(--color-bg-muted)]"
        aria-label="뒤로"
        @click="router.push('/me/stories')"
      >
        <Icon name="arrow-left" class="text-[length:var(--font-size-h2)]" />
      </button>
      <div class="text-center">
        <h1 class="text-[length:var(--font-size-label)] font-bold">완성된 스토리</h1>
        <p class="mt-0.5 text-[length:var(--font-size-caption)] tracking-wider text-[color:var(--color-text-muted)]">720 × 1280 · 단일 템플릿</p>
      </div>
      <button
        type="button"
        class="text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-error)] disabled:opacity-40"
        :disabled="deleting"
        @click="remove"
      >
        <Icon name="trash-fill" aria-hidden="true" class="mr-0.5" /> 삭제
      </button>
    </header>

    <div
      v-if="loading"
      class="flex h-[60vh] items-center justify-center text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]"
    >
      완성된 스토리를 불러오는 중...
    </div>
    <div
      v-else-if="error && !story"
      class="flex h-[60vh] flex-col items-center justify-center gap-3 text-[length:var(--font-size-label)] text-[color:var(--color-error)]"
    >
      <p>{{ error }}</p>
      <Button variant="secondary" size="sm" @click="hydrate">다시 시도</Button>
    </div>
    <div
      v-else-if="story"
      class="mx-auto grid h-[calc(100dvh-108px)] max-w-[960px] grid-cols-1 md:h-full md:grid-cols-[1fr_300px] md:gap-4"
    >
      <section class="flex min-h-0 flex-col items-center justify-center gap-2.5 p-3 md:p-0">
        <div class="hidden items-center gap-2 md:flex">
          <span class="inline-flex items-center gap-1 rounded-full bg-[var(--color-brand-tint)] px-3 py-1 text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-brand-deep)]">
            <Icon name="check" aria-hidden="true" />완성됨
          </span>
          <h1 class="text-[length:var(--font-size-label)] font-bold">완성된 스토리</h1>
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
        class="flex shrink-0 flex-col gap-3 bg-[var(--color-bg-surface)] p-3.5 md:rounded-[var(--radius-md)] md:border md:border-[var(--color-border-soft)] md:p-[18px]"
      >
        <div class="hidden md:block">
          <h2 class="text-[length:var(--font-size-h2)] font-extrabold">{{ story.date }}</h2>
          <p class="mt-1 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
            720 × 1280 · 단일 템플릿 · 라이브러리 저장됨
          </p>
        </div>
        <hr class="hidden border-[var(--color-border-soft)] md:block" />
        <Card class="flex items-start gap-2 p-3">
          <Icon name="warning-fill" aria-hidden="true" class="mt-0.5 shrink-0 text-[color:var(--color-text-soft)]" />
          <p class="text-[length:var(--font-size-caption)] leading-f5-relaxed text-[color:var(--color-text-soft)]">
            완성된 스토리는 <b class="text-[color:var(--color-text)]">수정할 수 없어요.</b> 다시 저장하거나 공유만 할 수 있어요.
          </p>
        </Card>
        <p v-if="error" class="text-[length:var(--font-size-caption)] text-[color:var(--color-error)]">{{ error }}</p>
        <div class="grid grid-cols-2 gap-2 md:mt-auto md:grid-cols-1">
          <Button
            variant="secondary"
            size="lg"
            class="w-full"
            :disabled="!blob"
            @click="download"
          >
            <Icon name="arrow-down" aria-hidden="true" class="mr-0.5" /> 기기에 저장
          </Button>
          <Button
            variant="kakao"
            size="lg"
            class="w-full"
            :disabled="!blob"
            @click="shareOpen = true"
          >
            공유
          </Button>
          <Button
            variant="ghost"
            size="sm"
            class="hidden w-full text-[color:var(--color-error)] hover:bg-[var(--color-error-tint)] md:flex"
            :disabled="deleting"
            @click="remove"
          >
            <Icon name="trash-fill" aria-hidden="true" class="mr-0.5" />
            {{ deleting ? '삭제 중...' : '스토리 삭제' }}
          </Button>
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
