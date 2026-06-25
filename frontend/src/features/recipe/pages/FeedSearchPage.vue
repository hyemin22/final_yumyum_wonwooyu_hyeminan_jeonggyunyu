<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useDebounceFn, useIntersectionObserver, useMediaQuery } from '@vueuse/core'
import { Button, Icon } from '@/shared/design-system'
import {
  APP_HEADER_SEARCH_SLOT_DESKTOP_ID,
  APP_HEADER_SEARCH_SLOT_ID,
  useAppHeader,
} from '@/shared/composables/useAppHeader'
import { recipeService, type RecipeListItem, type TagCount } from '../api'
import { filtersFromQuery, queryFromFilters } from '../filterQuery'
import { useRecipeList } from '../composables/useRecipeList'
import RecipeCard from '../components/RecipeCard.vue'
import RecipeCardSkeleton from '../components/RecipeCardSkeleton.vue'
import RecipeFilterBar, { type RecipeFilterState } from '../components/RecipeFilterBar.vue'

const route = useRoute()
const router = useRouter()
const appHeader = useAppHeader()

const isWide = useMediaQuery('(min-width: 768px)')
const searchSlot = computed(() =>
  `#${isWide.value ? APP_HEADER_SEARCH_SLOT_DESKTOP_ID : APP_HEADER_SEARCH_SLOT_ID}`,
)

const filters = computed(() => filtersFromQuery(route.query))
const submittedQ = computed(() => (typeof route.query.q === 'string' ? route.query.q : ''))
const hasCommittedSearch = computed(() => Boolean(submittedQ.value || filters.value.tags.length))

const qInput = ref(submittedQ.value)
const draftTags = ref<string[]>([...filters.value.tags])
const popularTags = ref<TagCount[]>([])
const previewItems = ref<RecipeListItem[]>([])
const previewLoading = ref(false)
const previewError = ref(false)
const matchCount = ref<number | null>(null)
let previewSeq = 0

const { items, nextCursor, loading, error, initialized, reload, loadMore } = useRecipeList(
  async (cursor) => {
    if (submittedQ.value) {
      const response = await recipeService.searchRecipes(submittedQ.value, {
        tags: filters.value.tags,
        difficulties: filters.value.difficulties,
        maxMinutes: filters.value.maxMinutes ?? undefined,
        sort: filters.value.sort,
        cursor,
      })
      if (!cursor) matchCount.value = response.match_count
      return response
    }

    const response = await recipeService.getRecipes({
      tags: filters.value.tags,
      difficulties: filters.value.difficulties,
      maxMinutes: filters.value.maxMinutes ?? undefined,
      sort: filters.value.sort,
      cursor,
    })
    if (!cursor) matchCount.value = null
    return response
  },
)

function syncDraftState() {
  qInput.value = submittedQ.value
  draftTags.value = [...filters.value.tags]
}

async function fetchPreviewTitles(raw: string) {
  const q = raw.trim()
  if (!q) {
    previewSeq++
    previewItems.value = []
    previewLoading.value = false
    previewError.value = false
    return
  }

  const mySeq = ++previewSeq
  previewLoading.value = true
  previewError.value = false

  try {
    const response = await recipeService.searchRecipes(q, {
      tags: draftTags.value,
      difficulties: filters.value.difficulties,
      maxMinutes: filters.value.maxMinutes ?? undefined,
      sort: filters.value.sort,
      limit: 4,
    })
    if (mySeq !== previewSeq) return
    previewItems.value = response.items
  } catch {
    if (mySeq !== previewSeq) return
    previewItems.value = []
    previewError.value = true
  } finally {
    if (mySeq === previewSeq) previewLoading.value = false
  }
}

const debouncedPreview = useDebounceFn(fetchPreviewTitles, 250)

watch(qInput, (value) => {
  debouncedPreview(value)
})

watch(
  () => draftTags.value.join(','),
  () => {
    if (qInput.value.trim()) debouncedPreview(qInput.value)
  },
)

watch(
  () => route.query,
  () => {
    if (route.name !== 'feed-search') return
    syncDraftState()
    void fetchPreviewTitles(submittedQ.value)
    if (hasCommittedSearch.value) reload()
    else matchCount.value = null
  },
  { immediate: true },
)

recipeService
  .getTags()
  .then((response) => {
    popularTags.value = response.items
  })
  .catch(() => {})

function toggleDraftTag(name: string) {
  draftTags.value = draftTags.value.includes(name)
    ? draftTags.value.filter((tag) => tag !== name)
    : [...draftTags.value, name]
}

function removeDraftTag(name: string) {
  draftTags.value = draftTags.value.filter((tag) => tag !== name)
}

function goToFeed() {
  router.push('/feed')
}

function openRecipeDetail(recipeId: number) {
  router.push(`/recipes/${recipeId}`)
}

function submitSearch(keyword = qInput.value) {
  const q = keyword.trim()
  previewSeq++

  if (!q && !draftTags.value.length) {
    previewItems.value = []
    matchCount.value = null
    router.replace({ query: {} })
    return
  }

  qInput.value = q
  const query = queryFromFilters({ ...filters.value, tags: [...draftTags.value] })
  if (q) query.q = q
  router.replace({ query })
}

function onFiltersChange(next: RecipeFilterState) {
  const query = queryFromFilters(next)
  if (submittedQ.value) query.q = submittedQ.value
  router.replace({ query })
}

const resultTitle = computed(() => {
  if (submittedQ.value) return `'${submittedQ.value}' 검색 결과`
  if (filters.value.tags.length === 1) return `'${filters.value.tags[0]}' 태그 검색 결과`
  return '태그 검색 결과'
})

const emptyMessage = computed(() => {
  if (submittedQ.value) return `'${submittedQ.value}'와 일치하는 레시피가 없어요.`
  return '선택한 태그와 일치하는 레시피가 없어요.'
})

const showPreviewList = computed(() => Boolean(qInput.value.trim()))

const sentinel = ref<HTMLElement | null>(null)
useIntersectionObserver(sentinel, (entries) => {
  if (entries.some((entry) => entry.isIntersecting)) loadMore()
})
</script>

<template>
  <Teleport :to="searchSlot" :disabled="!appHeader.teleportTarget">
    <form class="flex items-center gap-2" @submit.prevent="submitSearch()">
      <div class="relative flex-1">
        <div class="flex min-h-[46px] items-center gap-2 rounded-[28px] border border-[var(--color-brand-deep)] bg-[var(--color-bg-muted)] px-4 py-2">
          <Icon name="search" class="shrink-0 text-[color:var(--color-brand-deep)]" aria-hidden="true" />
          <div class="flex min-w-0 flex-1 flex-wrap items-center gap-2">
            <div
              v-for="name in draftTags"
              :key="name"
              class="inline-flex items-center gap-1 rounded-full bg-[var(--color-accent-tint)] px-2.5 py-1 text-[11px] font-semibold text-[color:var(--color-accent-hover)]"
            >
              <span>#{{ name }}</span>
              <button
                type="button"
                :aria-label="`${name} 태그 제거`"
                class="grid size-3.5 place-items-center rounded-full text-[10px] leading-none text-[color:var(--color-accent-hover)]/80 transition-colors hover:bg-white/70 hover:text-[color:var(--color-accent-hover)]"
                @click="removeDraftTag(name)"
              >
                x
              </button>
            </div>
            <input
              v-model="qInput"
              type="search"
              placeholder="레시피 검색"
              autocomplete="off"
              aria-label="레시피 검색"
              class="min-w-[120px] flex-1 bg-transparent text-[length:var(--font-size-label)] text-[color:var(--color-text)] placeholder:text-[color:var(--color-text-muted)] focus:outline-none"
            />
          </div>
        </div>
      </div>

      <button
        type="button"
        class="shrink-0 text-[13px] font-semibold text-[color:var(--color-accent-hover)] md:hidden"
        @click="goToFeed"
      >
        취소
      </button>

      <Button type="submit" size="sm" class="hidden md:inline-flex">검색</Button>
    </form>
  </Teleport>

  <main class="w-full bg-white px-5 pt-4 pb-8 md:mx-auto md:max-w-screen-xl md:px-8 md:pb-10">
    <div class="md:grid md:grid-cols-[minmax(0,1fr)_300px] md:gap-6">
      <section>
        <div
          v-if="showPreviewList"
          class="rounded-[20px] border border-[var(--color-border)] bg-[var(--color-bg-surface)]"
        >
          <div class="flex items-center justify-between border-b border-[var(--color-border)] px-4 py-3">
            <h2 class="text-[12px] font-semibold text-[color:var(--color-text-soft)]">영상 제목 매칭</h2>
            <span
              v-if="previewLoading"
              class="text-[11px] text-[color:var(--color-text-muted)]"
            >
              불러오는 중
            </span>
          </div>

          <div
            v-if="previewError"
            class="px-4 py-4 text-[12px] text-[color:var(--color-text-soft)]"
          >
            제목 매칭 결과를 불러오지 못했어요.
          </div>

          <div
            v-else-if="!previewLoading && !previewItems.length"
            class="px-4 py-4 text-[12px] text-[color:var(--color-text-soft)]"
          >
            매칭된 영상 제목이 없어요.
          </div>

          <button
            v-for="recipe in previewItems"
            :key="recipe.id"
            type="button"
            class="flex w-full items-center gap-3 border-t border-[var(--color-border-soft)] px-4 py-3 text-left first:border-t-0 hover:bg-[var(--color-bg-muted)]"
            @click="openRecipeDetail(recipe.id)"
          >
            <Icon name="search" class="shrink-0 text-[color:var(--color-text-muted)]" />
            <span class="line-clamp-1 flex-1 text-[14px] text-[color:var(--color-text)]">
              {{ recipe.title }}
            </span>
          </button>
        </div>

        <template v-if="hasCommittedSearch">
          <div class="mt-6 flex items-center justify-between gap-3">
            <h2 class="text-[13px] font-bold md:text-[14px] md:font-semibold">
              <span>{{ resultTitle }}</span>
              <small
                v-if="matchCount !== null"
                class="ml-1 text-[11px] font-normal text-[color:var(--color-text-muted)]"
              >
                {{ matchCount }}건
              </small>
            </h2>
            <div class="flex items-center gap-2">
              <RecipeFilterBar
                :model-value="filters"
                variant="dropdown"
                :tag-options="[]"
                :show-tags="false"
                show-sort
                @update:model-value="onFiltersChange"
              />
              <Button type="button" size="sm" class="md:hidden" @click="submitSearch()">
                검색
              </Button>
            </div>
          </div>

          <div aria-live="polite">
            <p
              v-if="error && !items.length"
              class="mt-10 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
            >
              검색 결과를 불러오지 못했어요.
            </p>
          </div>

          <div v-if="error && !items.length" class="mt-3 flex justify-center">
            <Button variant="secondary" size="sm" @click="reload()">다시 시도</Button>
          </div>

          <div
            v-if="initialized && !loading && !error && !items.length"
            class="mt-10 flex flex-col items-center gap-3"
          >
            <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
              {{ emptyMessage }}
            </p>
            <Button variant="secondary" size="sm" @click="router.push('/feed')">
              레시피로 돌아가기
            </Button>
          </div>

          <div
            v-if="loading && !items.length"
            aria-busy="true"
            aria-label="레시피를 불러오는 중"
            class="mt-4 grid grid-cols-2 gap-3 md:grid-cols-3 lg:grid-cols-4"
          >
            <RecipeCardSkeleton v-for="n in 6" :key="n" />
          </div>

          <div
            v-if="items.length"
            :aria-busy="loading"
            class="mt-4 grid grid-cols-2 gap-3 md:grid-cols-3 lg:grid-cols-4"
          >
            <RecipeCard
              v-for="recipe in items"
              :key="recipe.id"
              :recipe="recipe"
              class="motion-safe:animate-f5-fade-in"
              @click="openRecipeDetail(recipe.id)"
            />
            <template v-if="loading">
              <RecipeCardSkeleton v-for="n in 3" :key="`sk-${n}`" />
            </template>
          </div>

          <div v-if="nextCursor" ref="sentinel" class="h-px" aria-hidden="true" />
        </template>

        <p
          v-else
          class="hidden py-12 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-muted)] md:block"
        >
          키워드를 입력하고 인기 태그를 골라 레시피를 찾아보세요.
        </p>
      </section>

      <aside class="mt-6 hidden md:block md:mt-0">
        <div class="rounded-[20px] border border-[var(--color-border)] bg-[var(--color-bg-surface)] p-5">
          <h2 class="mb-4 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">
            인기 태그
          </h2>
          <div class="flex flex-wrap gap-2" role="group" aria-label="인기 태그 선택">
            <button
              v-for="tag in popularTags"
              :key="tag.id"
              type="button"
              :aria-pressed="draftTags.includes(tag.name)"
              :class="[
                'inline-flex items-center rounded-full border px-3 py-1.5 text-[length:var(--font-size-label)] font-semibold transition-colors',
                draftTags.includes(tag.name)
                  ? 'border-[var(--color-brand)] bg-[var(--color-brand-tint)] text-[color:var(--color-brand-deep)]'
                  : 'border-[var(--color-border)] bg-white text-[color:var(--color-text-soft)] hover:bg-[var(--color-bg-muted)]'
              ]"
              @click="toggleDraftTag(tag.name)"
            >
              <span>{{ tag.name }}</span>
              <span class="ml-1 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
                {{ tag.recipe_count }}
              </span>
            </button>
          </div>
        </div>
      </aside>

      <section class="mt-6 flex flex-col gap-3 md:hidden">
        <h2 class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-soft)]">
          인기 태그
        </h2>
        <div class="flex flex-wrap gap-2" role="group" aria-label="인기 태그 선택">
          <button
            v-for="tag in popularTags"
            :key="tag.id"
            type="button"
            :aria-pressed="draftTags.includes(tag.name)"
            :class="[
              'rounded-full border px-3 py-1.5 text-[length:var(--font-size-label)] font-semibold transition-colors',
              draftTags.includes(tag.name)
                ? 'border-[var(--color-brand)] bg-[var(--color-brand-tint)] text-[color:var(--color-brand-deep)]'
                : 'border-[var(--color-border)] bg-[var(--color-bg-surface)] text-[color:var(--color-text-soft)]'
            ]"
            @click="toggleDraftTag(tag.name)"
          >
            {{ tag.name }}
            <span class="ml-1 text-[color:var(--color-text-muted)]">{{ tag.recipe_count }}</span>
          </button>
        </div>
        <Button v-if="!hasCommittedSearch" type="button" size="sm" @click="submitSearch()">
          검색
        </Button>
      </section>
    </div>
  </main>
</template>
