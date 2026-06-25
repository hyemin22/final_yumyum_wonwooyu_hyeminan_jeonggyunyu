<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useIntersectionObserver, onClickOutside } from '@vueuse/core'
import { Button } from '@/shared/design-system'
import { meService, type MyVideoListItem, type SavedRecipeSort } from '../api'
import { useCursorList } from '@/shared/composables/useCursorList'
import MyBreadcrumb from '@/features/me/components/MyBreadcrumb.vue'
import { useMeStore } from '@/features/me/store'

const SORTS: { value: SavedRecipeSort; label: string }[] = [
  { value: 'recent', label: '최근 저장순' },
  { value: 'popular', label: '인기순' },
  { value: 'shortest', label: '조리시간 짧은 순' },
]

const route = useRoute()
const router = useRouter()
const meStore = useMeStore()

const sort = computed<SavedRecipeSort>(() => {
  const value = route.query.sort
  return SORTS.some((item) => item.value === value) ? (value as SavedRecipeSort) : 'recent'
})

const { items, nextCursor, loading, error, initialized, reload, loadMore } =
  useCursorList<MyVideoListItem>((cursor) => meService.getMyRecipes({ sort: sort.value === 'recent' ? undefined : sort.value, cursor }))

const sentinel = ref<HTMLElement | null>(null)
const skeletonItems = Array.from({ length: 8 }, (_, index) => index)

const desktopSortOpen = ref(false)
const desktopSortRef = ref<HTMLElement | null>(null)
onClickOutside(desktopSortRef, () => { desktopSortOpen.value = false })

const mobileSortOpen = ref(false)
const mobileSortRef = ref<HTMLElement | null>(null)
onClickOutside(mobileSortRef, () => { mobileSortOpen.value = false })

function onSortSelect(value: SavedRecipeSort) {
  router.replace({ query: value === 'recent' ? {} : { sort: value } })
}

onMounted(() => {
  reload()
  void meStore.loadSummary()
})

watch(
  () => route.query,
  () => {
    if (route.name === 'me-recipes') reload()
  },
)

useIntersectionObserver(sentinel, (entries) => {
  if (entries.some((entry) => entry.isIntersecting)) loadMore()
})

function openVideo(video: MyVideoListItem) {
  if (video.status === 'live' || video.status === 'review') {
    router.push(`/recipes/${video.id}`)
  }
}

function goImport() {
  router.push('/me/videos/import')
}
</script>

<template>
  <!-- Mobile videos list -->
  <div class="md:hidden">
    <Button variant="primary" size="lg" class="mt-5 w-full" @click="goImport">
      + 영상 가져오기(링크)
    </Button>

    <div class="mt-4 flex justify-end">
      <div class="relative" ref="mobileSortRef">
        <button
          type="button"
          :aria-expanded="mobileSortOpen"
          class="inline-flex h-8 items-center gap-1.5 rounded-full border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-3 text-[11px] font-bold text-[color:var(--color-text)]"
          @click="mobileSortOpen = !mobileSortOpen"
        >
          <span class="text-[color:var(--color-text-muted)]">정렬</span>
          {{ SORTS.find(s => s.value === sort)?.label ?? '최근 저장순' }}
          <span aria-hidden="true" class="text-[9px]">▾</span>
        </button>
        <div
          v-if="mobileSortOpen"
          class="absolute right-0 z-[var(--z-dropdown)] mt-2 w-48 rounded-[var(--radius-lg)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] p-2 shadow-[var(--shadow-md)]"
        >
          <button
            v-for="item in SORTS"
            :key="item.value"
            type="button"
            class="flex w-full items-center gap-2 rounded-[var(--radius-sm)] px-3 py-2.5 text-left text-[12px]"
            :class="sort === item.value ? 'bg-[var(--color-brand-tint)] font-bold' : ''"
            @click="onSortSelect(item.value); mobileSortOpen = false"
          >
            <span class="w-3 text-[color:var(--color-brand-deep)]">{{ sort === item.value ? '✓' : '' }}</span>
            {{ item.label }}
          </button>
        </div>
      </div>
    </div>

    <p
      v-if="error && !items.length"
      class="mt-10 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
    >
      내 영상을 불러오지 못했습니다.
    </p>

    <template v-else-if="initialized && !loading && !items.length">
      <p class="mt-10 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
        아직 가져온 영상이 없어요.
      </p>
      <p class="mt-1 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
        유튜브 링크로 영상을 가져와 레시피를 만들어 보세요.
      </p>
    </template>

    <p
      v-else-if="loading && !items.length"
      class="mt-10 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
    >
      불러오는 중...
    </p>

    <section v-else class="mt-4 space-y-4">
      <article
        v-for="video in items"
        :key="video.id"
        class="flex gap-3"
        @click="openVideo(video)"
      >
        <div class="relative size-24 shrink-0 overflow-hidden rounded-[var(--radius-sm)] bg-[#d7c89f]">
          <img
            v-if="video.thumbnail_url"
            :src="video.thumbnail_url"
            :alt="video.title"
            class="size-full object-cover"
          />
          <span
            class="absolute bottom-1 right-1 rounded bg-black/70 px-1.5 py-0.5 text-[10px] font-bold text-white"
          >
            --
          </span>
        </div>
        <div class="min-w-0 py-1">
          <p class="truncate font-bold text-[color:var(--color-text)]">{{ video.title }}</p>
          <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
            {{ video.source }} · {{ video.kcal ?? '-' }}kcal · {{ video.cook_minutes ?? '-' }}분
          </p>
        </div>
      </article>
    </section>

    <div v-if="error && !items.length" class="mt-3 flex justify-center">
      <Button variant="secondary" size="sm" @click="reload()">다시 시도</Button>
    </div>

    <div v-if="nextCursor" ref="sentinel" class="h-px" aria-hidden="true" />

    <p
      v-if="loading && items.length"
      aria-live="polite"
      class="py-4 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
    >
      더 불러오는 중...
    </p>
  </div>

  <!-- Desktop videos grid -->
  <div class="hidden md:block">
    <header class="mb-5 flex items-start justify-between gap-4">
      <div>
        <MyBreadcrumb :crumbs="[{ label: '마이', to: '/me' }, { label: '내 영상' }]" class="mb-3" />
        <h1 class="text-[28px] font-extrabold text-[color:var(--color-text)]">내 영상</h1>
        <p class="mt-1 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
          총 {{ meStore.summary?.video_count ?? items.length }}편
        </p>
      </div>

      <div class="flex items-center gap-2">
        <div class="relative" ref="desktopSortRef">
          <button
            type="button"
            :aria-expanded="desktopSortOpen"
            class="inline-flex h-9 items-center gap-1.5 rounded-full border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-4 text-[13px] font-bold text-[color:var(--color-text)]"
            @click="desktopSortOpen = !desktopSortOpen"
          >
            <span class="text-[color:var(--color-text-muted)]">정렬</span>
            {{ SORTS.find(s => s.value === sort)?.label ?? '최근 저장순' }}
            <span aria-hidden="true" class="text-[9px]">▾</span>
          </button>
          <div
            v-if="desktopSortOpen"
            class="absolute right-0 z-[var(--z-dropdown)] mt-2 w-48 rounded-[var(--radius-lg)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] p-2 shadow-[var(--shadow-md)]"
          >
            <button
              v-for="item in SORTS"
              :key="item.value"
              type="button"
              class="flex w-full items-center gap-2 rounded-[var(--radius-sm)] px-3 py-2.5 text-left text-[12px]"
              :class="sort === item.value ? 'bg-[var(--color-brand-tint)] font-bold' : ''"
              @click="onSortSelect(item.value); desktopSortOpen = false"
            >
              <span class="w-3 text-[color:var(--color-brand-deep)]">{{ sort === item.value ? '✓' : '' }}</span>
              {{ item.label }}
            </button>
          </div>
        </div>
        <Button variant="secondary" size="sm" disabled>편집</Button>
        <Button variant="primary" size="sm" @click="goImport">+ 영상 가져오기</Button>
      </div>
    </header>

    <p
      v-if="error && !items.length"
      class="mt-10 text-center text-[color:var(--color-text-soft)]"
    >
      내 영상을 불러오지 못했습니다.
    </p>

    <p
      v-else-if="loading && !items.length"
      class="mt-10 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
    >
      불러오는 중...
    </p>

    <template v-else-if="initialized && !loading && !items.length">
      <p class="mt-10 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
        아직 가져온 영상이 없어요.
      </p>
      <p class="mt-1 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
        유튜브 링크로 영상을 가져와 레시피를 만들어 보세요.
      </p>
    </template>

    <section v-else class="grid grid-cols-2 gap-4 lg:grid-cols-3 xl:grid-cols-4">
      <article
        v-for="video in items"
        :key="video.id"
        class="relative overflow-hidden rounded-[var(--radius-md)] bg-white shadow-sm"
        @click="openVideo(video)"
      >
        <div
          class="relative aspect-[4/3] bg-[#d7c89f]"
          :class="video.status === 'processing' ? 'bg-[#858277]' : ''"
        >
          <img
            v-if="video.thumbnail_url"
            :src="video.thumbnail_url"
            :alt="video.title"
            class="size-full object-cover"
          />
          <span
            v-if="video.status === 'processing'"
            class="absolute left-2 top-2 rounded-[var(--radius-xs)] bg-[var(--color-accent)] px-2 py-1 text-[10px] font-bold text-white"
          >
            AI 분석중
          </span>
          <span
            class="absolute bottom-2 right-2 rounded bg-black/70 px-2 py-1 text-[length:var(--font-size-caption)] font-bold text-white"
          >
            --
          </span>
          <button
            v-if="video.status === 'live' || video.status === 'review'"
            type="button"
            class="absolute right-2 top-2 rounded bg-black/60 px-2 py-1 text-xs text-white hover:bg-black/80"
            :aria-label="`${video.title} 편집`"
            @click.stop="router.push(`/me/videos/${video.id}/edit`)"
          >
            ✎ 편집
          </button>
        </div>
        <div class="p-4">
          <p class="truncate font-bold text-[color:var(--color-text)]">{{ video.title }}</p>
          <p class="mt-1 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
            {{ video.source }} · {{ video.kcal ?? '-' }}kcal · {{ video.cook_minutes ?? '-' }}분
          </p>
        </div>
      </article>

      <template v-if="loading && !items.length">
        <article
          v-for="item in skeletonItems"
          :key="item"
          class="aspect-[4/5] rounded-[var(--radius-md)] bg-[#d7c89f]"
        />
      </template>
    </section>

    <div v-if="error && !items.length" class="mt-3 flex justify-center">
      <Button variant="secondary" size="sm" @click="reload()">다시 시도</Button>
    </div>

    <div v-if="nextCursor" ref="sentinel" class="h-px" aria-hidden="true" />

    <p
      v-if="loading && items.length"
      aria-live="polite"
      class="py-4 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
    >
      더 불러오는 중...
    </p>
  </div>
</template>
