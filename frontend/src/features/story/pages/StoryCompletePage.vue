<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { BottomSheet, Button, Card, Icon } from '@/shared/design-system'
import { useAppHeader } from '@/shared/composables/useAppHeader'
import { storyApi } from '../api'
import StoryCanvas from '../components/StoryCanvas.vue'
import { useStoryShare } from '../composables/useStoryShare'
import type { Story } from '../types'

const route = useRoute()
const router = useRouter()
const appHeader = useAppHeader()
const teleportReady = ref(false)
const { downloadStoryBlob, shareStoryBlob } = useStoryShare()
const story = ref<Story | null>(null)
const blob = ref<Blob | null>(null)
const loading = ref(false)
const deleting = ref(false)
const confirmingDelete = ref(false)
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
  confirmingDelete.value = false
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

onMounted(async () => {
  void hydrate()
  await nextTick()
  teleportReady.value = true
})
</script>

<template>
  <main
    class="min-h-[calc(100dvh-56px)] bg-white text-[color:var(--color-text)] md:h-[calc(100dvh-64px)] md:min-h-0 md:p-[22px]"
  >
    <!-- 모바일 삭제 액션 → 셸 헤더 우측 슬롯(#app-header-slot) -->
    <Teleport v-if="teleportReady" :to="appHeader.teleportTarget" :disabled="!appHeader.teleportTarget">
      <button
        type="button"
        class="flex items-center gap-1 rounded-[var(--radius-sm)] bg-[var(--color-error)] px-2.5 py-1.5 text-[length:var(--font-size-caption)] font-bold text-white disabled:opacity-40"
        :disabled="deleting"
        @click="confirmingDelete = true"
      >
        <Icon name="trash-fill" aria-hidden="true" /> 삭제
      </button>
    </Teleport>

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
          <span class="inline-flex items-center gap-1 rounded-full bg-[var(--color-brand-tint)] px-3 py-1 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-brand-deep)]">
            <Icon name="check" aria-hidden="true" />완성됨
          </span>
          <h1 class="text-[length:var(--font-size-h2)] font-bold">완성된 스토리</h1>
        </div>
        <div class="flex min-h-0 flex-1 items-center justify-center">
          <StoryCanvas
            class="h-full max-h-[600px] md:max-h-full"
            :photos="story.photos"
            :date-label="story.date"
            brand-label=""
            :total-kcal="story.nutrition.totalKcal"
            :carb-label="`${story.nutrition.carbG ?? 0}g 탄수화물`"
            :protein-label="`${story.nutrition.proteinG ?? 0}g 단백질`"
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
          <p class="mt-1 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
            720 × 1280 · 단일 템플릿 · 라이브러리 저장됨
          </p>
        </div>
        <hr class="hidden border-[var(--color-border-soft)] md:block" />
        <Card class="flex items-start gap-2 p-3">
          <Icon name="warning-fill" aria-hidden="true" class="mt-0.5 shrink-0 text-[color:var(--color-text-soft)]" />
          <p class="text-[length:var(--font-size-label)] leading-f5-relaxed text-[color:var(--color-text-soft)]">
            완성된 스토리는 <b class="text-[color:var(--color-text)]">수정할 수 없어요.</b> 다시 저장하거나 공유만 할 수 있어요.
          </p>
        </Card>
        <p v-if="error" class="text-[length:var(--font-size-label)] text-[color:var(--color-error)]">{{ error }}</p>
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
            @click="blob && shareStoryBlob(blob, { text: story ? `${story.date} · ${story.nutrition.totalKcal ?? 0} KCAL` : '' })"
          >
            <Icon name="share" aria-hidden="true" class="mr-0.5" /> 공유하기
          </Button>
          <button
            type="button"
            class="hidden h-13 w-full items-center justify-center gap-1.5 rounded-[var(--radius-md)] bg-[var(--color-error)] px-6 text-[length:var(--font-size-body)] font-bold text-white transition-opacity hover:opacity-90 disabled:opacity-40 md:flex"
            :disabled="deleting"
            @click="confirmingDelete = true"
          >
            <Icon name="trash-fill" aria-hidden="true" />
            {{ deleting ? '삭제 중...' : '스토리 삭제' }}
          </button>
        </div>
      </aside>
    </div>

    <!-- 삭제 확인 바텀시트 -->
    <BottomSheet :open="confirmingDelete" title="정말 삭제하시겠어요?" size="sm" @close="confirmingDelete = false">
      <div class="px-5 pb-5">
        <p class="mb-5 text-[length:var(--font-size-body)] text-[color:var(--color-text-muted)]">
          완성된 이미지가 영구 삭제되며 되돌릴 수 없어요.
        </p>
        <div class="flex gap-2">
          <button
            type="button"
            class="flex-1 rounded-[var(--radius-md)] border border-[var(--color-border)] py-3 text-[color:var(--color-text-muted)] font-bold"
            @click="confirmingDelete = false"
          >
            취소
          </button>
          <button
            type="button"
            class="flex-1 rounded-[var(--radius-md)] bg-[var(--color-error)] py-3 font-bold text-white"
            @click="remove"
          >
            삭제
          </button>
        </div>
      </div>
    </BottomSheet>
  </main>
</template>
