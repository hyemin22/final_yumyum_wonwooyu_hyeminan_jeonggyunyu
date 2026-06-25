<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useIntersectionObserver } from '@vueuse/core'
import { Button, Icon } from '@/shared/design-system'
import { useCursorList } from '@/shared/composables/useCursorList'
import { storyApi } from '../api'
import StoryCanvas from '../components/StoryCanvas.vue'
import { useMeStore } from '@/features/me/store'
import MyBreadcrumb from '@/features/me/components/MyBreadcrumb.vue'

const route = useRoute()
const router = useRouter()
const meStore = useMeStore()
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

function openDetail(id: number) {
  void router.push(`/stories/${id}`)
}

onMounted(() => {
  void reload()
  void meStore.loadSummary()
})

watch(
  () => route.query.refresh,
  () => {
    if (route.name === 'story-library') void reload()
  },
)

useIntersectionObserver(sentinel, (entries) => {
  if (entries.some((entry) => entry.isIntersecting)) void loadMore()
})
</script>

<template>
  <section class="text-[color:var(--color-text)]">
    <div class="hidden md:block">
      <MyBreadcrumb :crumbs="[{ label: '마이', to: '/me' }, { label: '스토리' }]" class="mb-3" />
    </div>
    <header class="mb-5 flex items-start justify-between gap-4">
      <div>
        <h1 class="text-[28px] font-extrabold text-[color:var(--color-text)]">
          생성한 스토리 이미지
        </h1>
        <p class="mt-1 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
          총 {{ meStore.summary?.story_count ?? stories.length }}개 · 최근 생성본을 모아보고 공유, 다운로드, 삭제를 이어갈 수 있어요.
        </p>
      </div>
      <div class="flex items-center gap-2">
        <Button
          variant="accent"
          size="sm"
          @click="router.push('/stories/new')"
        >
          새로 만들기
        </Button>
      </div>
    </header>

    <div v-if="loading && !stories.length" class="py-24 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
      스토리를 불러오는 중입니다...
    </div>
    <div v-else-if="error && !stories.length" class="py-24 text-center">
      <p class="text-[length:var(--font-size-label)] text-[color:var(--color-error)]">스토리 목록을 불러오지 못했습니다.</p>
      <Button
        variant="secondary"
        size="sm"
        class="mt-3"
        @click="reload"
      >
        다시 시도
      </Button>
    </div>
    <div v-else-if="isEmpty" class="flex flex-col items-center py-24 text-center">
      <div class="flex gap-2 opacity-30">
        <div class="h-[100px] w-14 rotate-[-5deg] rounded-[var(--radius-xs)] bg-[var(--color-bg-hero)]" />
        <div class="h-[100px] w-14 rounded-[var(--radius-xs)] bg-[var(--color-bg-hero)]" />
        <div class="h-[100px] w-14 rotate-[5deg] rounded-[var(--radius-xs)] bg-[var(--color-bg-hero)]" />
      </div>
      <h2 class="mt-5 text-[length:var(--font-size-body)] font-bold text-[color:var(--color-text-soft)]">아직 만든 스토리가 없어요.</h2>
      <p class="mt-1.5 text-[length:var(--font-size-label)] leading-f5-relaxed text-[color:var(--color-text-muted)]">
        오늘 먹은 사진들을 모아<br />스토리용 이미지로 만들어보세요.
      </p>
      <Button
        variant="accent"
        size="md"
        class="mt-5"
        @click="router.push('/stories/new')"
      >
        첫 스토리 만들기
      </Button>
    </div>

    <div
      v-if="stories.length"
      class="grid grid-cols-3 gap-x-2.5 gap-y-4 sm:grid-cols-4 sm:gap-4"
    >
      <article v-for="story in stories" :key="story.id" class="group min-w-0">
        <div class="relative aspect-[9/16] w-full">
          <button type="button" class="block h-full w-full" @click="openDetail(story.id)">
            <StoryCanvas
              class="h-full w-full rounded-[var(--radius-sm)] shadow-none"
              :photos="story.photos"
              :date-label="story.date"
              :total-kcal="story.nutrition.totalKcal"
              :carb-label="`${story.nutrition.carbG ?? 0}g 탄수`"
              :protein-label="`${story.nutrition.proteinG ?? 0}g 단백`"
              :fat-label="`${story.nutrition.fatG ?? 0}g 지방`"
              thumbnail
              :exportable="false"
            />
            <span
              class="absolute inset-0 rounded-[var(--radius-sm)] bg-[var(--color-text)]/0 transition group-hover:bg-[var(--color-text)]/30"
            />
          </button>
          <button
            type="button"
            title="스토리 보기"
            class="absolute right-1.5 top-1.5 grid h-7 w-7 place-items-center rounded-full bg-[var(--color-bg-surface)]/95 shadow-sm md:opacity-0 md:transition md:group-hover:opacity-100"
            @click.stop="openDetail(story.id)"
          >
            <Icon name="more" class="text-[length:var(--font-size-label)]" />
          </button>
        </div>
        <div class="mt-2 flex items-baseline justify-between gap-1">
          <strong class="truncate text-[length:var(--font-size-caption)] md:text-[length:var(--font-size-label)]">{{ story.date }}</strong>
          <span class="hidden text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)] sm:inline">
            {{ story.kind === 'weekly' ? '주간' : '하루' }}
          </span>
        </div>
      </article>
    </div>

    <div v-if="nextCursor" ref="sentinel" class="h-px" />
    <p v-if="loading && stories.length" class="py-5 text-center text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
      더 불러오는 중입니다...
    </p>
  </section>
</template>
