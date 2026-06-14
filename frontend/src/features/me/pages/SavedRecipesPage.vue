<script setup lang="ts">
/**
 * 저장한 레시피 (SavedV1 / WebV8) — 라우트: /me/saved
 *
 * 명세(my.md#saved): 저장 목록 + 빈 상태 → "레시피 탐색" CTA.
 * 정렬 3종(recent 기본·popular·shortest)은 라우트 query `?sort=`가 단일 진실 소스
 * (뒤로가기·새로고침 복원). 기본값 recent는 query·파라미터 모두 생략.
 */
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useIntersectionObserver } from '@vueuse/core'
import { Button } from '@/shared/design-system'
import { meService, type SavedRecipeSort } from '../api'
import { useRecipeList } from '@/features/recipe/composables/useRecipeList'
import RecipeCard from '@/features/recipe/components/RecipeCard.vue'

const SORTS: { value: SavedRecipeSort; label: string }[] = [
  { value: 'recent', label: '최근 저장순' },
  { value: 'popular', label: '저장 많은 순' },
  { value: 'shortest', label: '조리시간 짧은 순' },
]

const route = useRoute()
const router = useRouter()

const sort = computed<SavedRecipeSort>(() => {
  const v = route.query.sort
  return SORTS.some((s) => s.value === v) ? (v as SavedRecipeSort) : 'recent'
})

const { items, nextCursor, loading, error, initialized, reload, loadMore } = useRecipeList(
  (cursor) =>
    meService.getSaved({
      sort: sort.value === 'recent' ? undefined : sort.value,
      cursor,
    }),
)

onMounted(reload)

// 정렬 변경·뒤로가기 모두 query 변화로 수렴 — 한 곳에서 재조회.
// 다른 라우트로 떠나는 중의 query 변화는 무시(언마운트 직전 불필요 요청 방지)
watch(
  () => route.query,
  () => {
    if (route.name === 'me-saved') reload()
  },
)

function onSortChange(e: Event) {
  const v = (e.target as HTMLSelectElement).value as SavedRecipeSort
  router.replace({ query: v === 'recent' ? {} : { sort: v } })
}

const sentinel = ref<HTMLElement | null>(null)
useIntersectionObserver(sentinel, (entries) => {
  if (entries.some((e) => e.isIntersecting)) loadMore()
})
</script>

<template>
  <div class="flex min-h-dvh flex-col bg-[var(--color-bg)]">
    <header
      class="sticky top-0 z-10 flex items-center gap-2 border-b border-[var(--color-border)] bg-[var(--color-bg-surface)] px-3 py-2"
    >
      <button
        type="button"
        aria-label="뒤로 가기"
        class="grid size-9 place-items-center rounded-full text-[color:var(--color-text-soft)]"
        @click="router.back()"
      >
        <span aria-hidden="true">←</span>
      </button>
      <p class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">
        저장한 레시피
      </p>
    </header>

    <main class="w-full flex-1 px-5 pt-4 pb-12 md:mx-auto md:max-w-screen-xl md:px-8">
      <div class="flex">
        <select
          aria-label="정렬"
          :value="sort"
          class="ml-auto rounded-[var(--radius-sm)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-2 py-1 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)]"
          @change="onSortChange"
        >
          <option v-for="s in SORTS" :key="s.value" :value="s.value">{{ s.label }}</option>
        </select>
      </div>

      <div aria-live="polite">
        <p
          v-if="error && !items.length"
          class="mt-10 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
        >
          저장한 레시피를 불러오지 못했습니다.
        </p>
        <p
          v-else-if="initialized && !loading && !items.length"
          class="mt-10 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
        >
          저장한 레시피가 없어요.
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
      <div
        v-else-if="initialized && !loading && !items.length"
        class="mt-3 flex justify-center"
      >
        <Button variant="primary" size="sm" @click="router.push('/feed')">레시피 탐색</Button>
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
  </div>
</template>
