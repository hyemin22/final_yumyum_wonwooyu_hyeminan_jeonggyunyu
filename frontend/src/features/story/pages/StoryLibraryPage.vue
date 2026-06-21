<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useIntersectionObserver } from '@vueuse/core'
import { Button, Card } from '@/shared/design-system'
import { useCursorList } from '@/shared/composables/useCursorList'
import { storyApi } from '../api'
import StoryCanvas from '../components/StoryCanvas.vue'

const route = useRoute()
const router = useRouter()
const sentinel = ref<HTMLElement | null>(null)

const {
  items: stories,
  nextCursor,
  loading,
  error,
  initialized,
  reload,
  loadMore,
} = useCursorList((cursor) => storyApi.getMyStories({ cursor }))

const isEmpty = computed(() => initialized.value && !loading.value && stories.value.length === 0)

function openActions(storyId: number) {
  void router.push(`/me/stories/${storyId}/actions`)
}

onMounted(() => {
  void reload()
})

watch(
  () => route.query.refresh,
  () => {
    if (route.name === 'story-library') {
      void reload()
    }
  },
)

useIntersectionObserver(sentinel, (entries) => {
  if (entries.some((entry) => entry.isIntersecting)) {
    void loadMore()
  }
})
</script>

<template>
  <main class="w-full bg-[var(--color-bg)] px-5 pt-4 md:mx-auto md:max-w-screen-xl md:px-8">
    <div class="mb-4 flex items-center justify-between gap-3">
      <div>
        <h1 class="text-[length:var(--font-size-h1)] font-bold text-[color:var(--color-text)]">
          내 스토리
        </h1>
        <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
          저장된 스토리를 다시 공유하거나 삭제할 수 있습니다.
        </p>
      </div>
      <Button variant="secondary" size="sm" @click="reload()">새로고침</Button>
    </div>

    <div aria-live="polite">
      <p
        v-if="error && !stories.length"
        class="mt-10 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
      >
        스토리 목록을 불러오지 못했습니다.
      </p>
      <p
        v-else-if="loading && !stories.length"
        class="mt-10 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
      >
        불러오는 중...
      </p>
      <p
        v-else-if="isEmpty"
        class="mt-10 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
      >
        아직 저장된 스토리가 없습니다.
      </p>
    </div>

    <div v-if="error && !stories.length" class="mt-3 flex justify-center">
      <Button variant="secondary" size="sm" @click="reload()">다시 시도</Button>
    </div>

    <div v-if="stories.length" class="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
      <Card
        v-for="story in stories"
        :key="story.id"
        as="button"
        interactive
        radius="lg"
        class="overflow-hidden text-left"
        @click="openActions(story.id)"
      >
        <StoryCanvas
          :photos="story.photos"
          :date-label="story.date"
          :total-kcal="story.nutrition.totalKcal"
          carb-label="CARB"
          protein-label="PROTEIN"
          fat-label="FAT"
        />
        <div class="space-y-1 p-4">
          <p class="text-[length:var(--font-size-body)] font-semibold text-[color:var(--color-text)]">
            {{ story.date }}
          </p>
          <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
            {{ story.nutrition.totalKcal ?? '-' }} kcal
          </p>
        </div>
      </Card>
    </div>

    <div v-if="nextCursor" ref="sentinel" class="h-px" aria-hidden="true" />
    <p
      v-if="loading && stories.length"
      aria-live="polite"
      class="py-4 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
    >
      더 불러오는 중...
    </p>
  </main>
</template>
