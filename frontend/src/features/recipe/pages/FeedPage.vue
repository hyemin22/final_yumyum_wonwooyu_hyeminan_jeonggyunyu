<script setup lang="ts">
/**
 * 레시피 피드 (FeedV1 / WebV2) — 라우트: /feed
 *
 * 명세(main.md#feed): 태그(복수 AND)·난이도(복수 OR)·조리시간(15/30/60 단일) 필터 +
 * 정렬 3종 + cursor 무한 스크롤. 앱·웹은 같은 API — 화면 폭에 따라 카드 열 수만 조절.
 * 필터·정렬 상태는 라우트 query가 단일 진실 소스(뒤로가기·새로고침 복원).
 */
import { onMounted, ref, watch, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useIntersectionObserver } from '@vueuse/core'
import { Button, Fab, TabBar } from '@/shared/design-system'
import { recipeService, type TagCount } from '../api'
import { filtersFromQuery, queryFromFilters, withSelectedTags } from '../filterQuery'
import { useRecipeList } from '../composables/useRecipeList'
import RecipeCard from '../components/RecipeCard.vue'
import RecipeFilterBar, { type RecipeFilterState } from '../components/RecipeFilterBar.vue'

const route = useRoute()
const router = useRouter()

const filters = computed(() => filtersFromQuery(route.query))

const tagOptions = ref<TagCount[]>([])
// 인기 태그 상위 N에 없는 선택 태그(예: 검색 인기 태그 칩 경유 진입)도 해제 가능하게 병합
const filterTagOptions = computed(() => withSelectedTags(tagOptions.value, filters.value.tags))

const { items, nextCursor, loading, error, initialized, reload, loadMore } = useRecipeList(
  (cursor) =>
    recipeService.getRecipes({
      tags: filters.value.tags,
      difficulties: filters.value.difficulties,
      maxMinutes: filters.value.maxMinutes ?? undefined,
      sort: filters.value.sort,
      cursor,
    }),
)

onMounted(() => {
  reload()
  // 태그 목록 실패는 치명적이지 않음 — 필터 칩만 비워둔다
  recipeService
    .getTags()
    .then((res) => {
      tagOptions.value = res.items
    })
    .catch(() => {})
})

// 필터 변경·뒤로가기 모두 query 변화로 수렴 — 한 곳에서 재조회.
// 다른 라우트로 떠나는 중의 query 변화는 무시(언마운트 직전 불필요 요청 방지)
watch(
  () => route.query,
  () => {
    if (route.name === 'feed') reload()
  },
)

function onFiltersChange(next: RecipeFilterState) {
  router.replace({ query: queryFromFilters(next) })
}

const sentinel = ref<HTMLElement | null>(null)
useIntersectionObserver(sentinel, (entries) => {
  if (entries.some((e) => e.isIntersecting)) loadMore()
})
</script>

<template>
  <div class="flex min-h-dvh flex-col bg-[var(--color-bg)]">
    <header
      class="sticky top-0 z-10 flex items-center justify-between gap-3 border-b border-[var(--color-border)] bg-[var(--color-bg-surface)] px-5 py-3"
    >
      <h1 class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
        레시피
      </h1>
      <button
        type="button"
        aria-label="레시피 검색"
        class="grid size-9 place-items-center rounded-full bg-[var(--color-bg-muted)] text-[color:var(--color-text-soft)]"
        @click="router.push('/feed/search')"
      >
        <span aria-hidden="true">🔍</span>
      </button>
    </header>

    <main class="w-full flex-1 px-5 pt-4 pb-28 md:mx-auto md:max-w-screen-xl md:px-8">
      <RecipeFilterBar
        :model-value="filters"
        :tag-options="filterTagOptions"
        @update:model-value="onFiltersChange"
      />

      <div aria-live="polite">
        <p
          v-if="error && !items.length"
          class="mt-10 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
        >
          레시피를 불러오지 못했습니다.
        </p>
        <p
          v-else-if="initialized && !loading && !items.length"
          class="mt-10 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
        >
          조건에 맞는 레시피가 없어요.
        </p>
        <p
          v-else-if="loading && !items.length"
          class="mt-10 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
        >
          불러오는 중…
        </p>
      </div>

      <div v-if="error && !items.length" class="mt-3 flex justify-center">
        <Button variant="secondary" size="sm" @click="reload()">다시 시도</Button>
      </div>

      <div v-if="items.length" class="mt-4 grid grid-cols-2 gap-3 md:grid-cols-3 lg:grid-cols-4">
        <RecipeCard
          v-for="recipe in items"
          :key="recipe.id"
          :recipe="recipe"
          @click="router.push(`/recipes/${recipe.id}`)"
        />
      </div>

      <div v-if="nextCursor" ref="sentinel" class="h-px" aria-hidden="true" />
      <p
        v-if="loading && items.length"
        aria-live="polite"
        class="py-4 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
      >
        더 불러오는 중…
      </p>
    </main>

    <div class="fixed inset-x-0 bottom-0 z-10 md:hidden">
      <TabBar active="feed">
        <template #fab>
          <Fab variant="accent" size="lg" :ariaLabel="'끼니 기록'" @click="router.push('/capture')" />
        </template>
      </TabBar>
    </div>
  </div>
</template>
