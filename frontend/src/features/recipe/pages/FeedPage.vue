<script setup lang="ts">
/**
 * 레시피 피드 (FeedV1 / WebV2) — 라우트: /feed
 *
 * 명세(main.md#feed): 태그(복수 AND)·난이도(복수 OR)·조리시간(15/30/60 단일) 필터 +
 * 정렬 3종 + cursor 무한 스크롤. 앱·웹은 같은 API — 화면 폭에 따라 카드 열 수만 조절.
 * 필터·정렬 상태는 라우트 query가 단일 진실 소스(뒤로가기·새로고침 복원).
 * 웹(md+): /recommend과 동일 구조 — 섹션 제목 옆 인라인 dropdown 필터+정렬, 풀폭 그리드.
 */
import { onMounted, ref, watch, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useIntersectionObserver } from '@vueuse/core'
import { BrowseHeader, Button } from '@/shared/design-system'
import { recipeService, type TagCount } from '../api'
import { filtersFromQuery, queryFromFilters, withSelectedTags } from '../filterQuery'
import { useRecipeList } from '../composables/useRecipeList'
import RecipeCard from '../components/RecipeCard.vue'
import RecipeCardSkeleton from '../components/RecipeCardSkeleton.vue'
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
  <main
    class="min-h-dvh bg-[var(--color-bg)] pb-[calc(var(--tabbar-height)+max(var(--safe-area-bottom),1rem))] md:pb-10"
  >
    <div class="mx-auto w-full max-w-screen-xl px-5 pt-4 md:px-8 md:pt-6">
      <BrowseHeader
        title="레시피"
        subtitle-mobile="영상 레시피 둘러보기"
        subtitle-desktop="난이도·조리시간으로 원하는 레시피를 찾아보세요"
        tab-label="🎬 영상 레시피"
      />

      <!-- 모바일: dropdown 필터바 (태그 숨김, 난이도·시간·정렬 유지) -->
      <div class="mt-4 md:hidden">
        <RecipeFilterBar
          variant="dropdown"
          :model-value="filters"
          :tag-options="filterTagOptions"
          :show-tags="false"
          show-sort
          @update:model-value="onFiltersChange"
        />
      </div>

      <!-- 웹: 풀폭 카드 그리드 (/recommend과 동일 구조 — 섹션 제목 옆 인라인 필터+정렬) -->
      <section class="mt-4 min-h-[60dvh] min-w-0 md:mt-[18px]">
        <div class="hidden items-center justify-between gap-3 md:flex">
          <h2 class="text-[13px] font-bold md:text-[14px] md:font-semibold">
            전체 레시피
            <small
              v-if="initialized && items.length"
              class="ml-1 text-[11px] font-normal text-[color:var(--color-text-muted)]"
            >
              {{ items.length }}개 이상
            </small>
          </h2>
          <RecipeFilterBar
            variant="dropdown"
            :model-value="filters"
            :tag-options="filterTagOptions"
            :show-tags="false"
            show-sort
            @update:model-value="onFiltersChange"
          />
        </div>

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
        </div>

        <!-- 초기 로딩: 중앙 텍스트 대신 스켈레톤 그리드 — 팝인·높이 점프 방지 -->
        <div
          v-if="loading && !items.length"
          aria-busy="true"
          aria-label="레시피 불러오는 중"
          class="mt-4 grid grid-cols-2 gap-3 md:grid-cols-3 lg:grid-cols-4"
        >
          <RecipeCardSkeleton v-for="n in 6" :key="n" />
        </div>

        <div v-if="error && !items.length" class="mt-3 flex justify-center">
          <Button variant="secondary" size="sm" @click="reload()">다시 시도</Button>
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
            @click="router.push(`/recipes/${recipe.id}`)"
          />
          <!-- 무한스크롤 append: 꼬리 스켈레톤으로 공간 예약 — 카드 팝인 점프 완화 -->
          <template v-if="loading">
            <RecipeCardSkeleton v-for="n in 3" :key="`sk-${n}`" />
          </template>
        </div>

        <div v-if="nextCursor" ref="sentinel" class="h-px" aria-hidden="true" />
      </section>
    </div>
  </main>
</template>
