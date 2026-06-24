<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import { useRoute, useRouter } from 'vue-router'
import { useIntersectionObserver } from '@vueuse/core'
import { Button } from '@/shared/design-system'
import { meService, type SavedRecipeSort } from '../api'
import { useRecipeList } from '@/features/recipe/composables/useRecipeList'
import MyProfileTabs from '@/features/me/components/MyProfileTabs.vue'
import MyHubSidebar from '@/features/me/components/MyHubSidebar.vue'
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
const { sidebarStats } = storeToRefs(meStore)

const sort = computed<SavedRecipeSort>(() => {
  const value = route.query.sort
  return SORTS.some((item) => item.value === value) ? (value as SavedRecipeSort) : 'recent'
})
const { items, nextCursor, loading, error, initialized, reload, loadMore } = useRecipeList((cursor) =>
  meService.getSaved({ sort: sort.value === 'recent' ? undefined : sort.value, cursor }),
)
const sentinel = ref<HTMLElement | null>(null)
const skeletonItems = Array.from({ length: 8 }, (_, index) => index)

onMounted(() => {
  reload()
  void meStore.loadSummary()
})
watch(
  () => route.query,
  () => {
    if (route.name === 'me-saved') reload()
  },
)
useIntersectionObserver(sentinel, (entries) => {
  if (entries.some((entry) => entry.isIntersecting)) loadMore()
})

function onSortChange(event: Event) {
  const value = (event.target as HTMLSelectElement).value as SavedRecipeSort
  router.replace({ query: value === 'recent' ? {} : { sort: value } })
}
</script>

<template>
  <div class="bg-[var(--color-bg)] md:hidden">
    <main class="px-5 pt-6 pb-24">
      <MyProfileTabs active="saved" />
      <div class="mt-4 flex justify-end">
        <select
          aria-label="정렬"
          :value="sort"
          class="rounded-[var(--radius-pill)] border border-[var(--color-border)] bg-white px-4 py-2 text-[length:var(--font-size-label)] font-bold"
          @change="onSortChange"
        >
          <option v-for="item in SORTS" :key="item.value" :value="item.value">{{ item.label }}</option>
        </select>
      </div>

      <p v-if="error && !items.length" class="mt-10 text-center text-[color:var(--color-text-soft)]">
        저장한 레시피를 불러오지 못했습니다.
      </p>
      <div v-if="error && !items.length" class="mt-3 flex justify-center">
        <Button variant="secondary" size="sm" @click="reload()">다시 시도</Button>
      </div>

      <section class="mt-4 space-y-3">
        <article
          v-for="recipe in items"
          :key="recipe.id"
          class="flex gap-3 border-b border-[var(--color-border-soft)] pb-3"
          @click="router.push(`/recipes/${recipe.id}`)"
        >
          <div class="relative size-24 shrink-0 overflow-hidden rounded-[var(--radius-sm)] bg-[#d7c89f]">
            <img v-if="recipe.thumbnail_url" :src="recipe.thumbnail_url" :alt="recipe.title" class="size-full object-cover" />
          </div>
          <div class="min-w-0 py-1">
            <p class="truncate font-bold text-[color:var(--color-text)]">{{ recipe.title }}</p>
            <p class="mt-1 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
              {{ recipe.kcal ?? '-' }}kcal · {{ recipe.cook_minutes ?? '-' }}분
            </p>
          </div>
        </article>
      </section>
    </main>
  </div>

  <div class="hidden bg-[var(--color-bg)] md:block">
    <main class="mx-auto grid max-w-screen-xl grid-cols-[220px_minmax(0,1fr)]">
      <MyHubSidebar active="saved" :stats="sidebarStats" />

      <section class="px-8 py-8">
        <MyBreadcrumb :crumbs="[{ label: '마이', to: '/me' }, { label: '저장' }]" class="hidden mb-3 md:block" />
        <header class="mb-5 flex items-start justify-between gap-4">
          <div>
            <h1 class="text-[28px] font-extrabold text-[color:var(--color-text)]">저장한 레시피</h1>
            <p class="mt-1 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
              총 {{ meStore.summary?.saved_count ?? items.length }}개
            </p>
          </div>
          <select
            aria-label="정렬"
            :value="sort"
            class="rounded-[var(--radius-pill)] border border-[var(--color-border)] bg-white px-4 py-2 text-[length:var(--font-size-label)] font-bold"
            @change="onSortChange"
          >
            <option v-for="item in SORTS" :key="item.value" :value="item.value">{{ item.label }}</option>
          </select>
        </header>

        <p v-if="error && !items.length" class="mt-10 text-center text-[color:var(--color-text-soft)]">
          저장한 레시피를 불러오지 못했습니다.
        </p>
        <div v-if="error && !items.length" class="mt-3 flex justify-center">
          <Button variant="secondary" size="sm" @click="reload()">다시 시도</Button>
        </div>

        <section class="grid grid-cols-2 gap-4 lg:grid-cols-3 xl:grid-cols-4">
          <article
            v-for="recipe in items"
            :key="recipe.id"
            class="overflow-hidden rounded-[var(--radius-md)] bg-white shadow-sm"
            @click="router.push(`/recipes/${recipe.id}`)"
          >
            <div class="relative aspect-[4/3] bg-[#d7c89f]">
              <img v-if="recipe.thumbnail_url" :src="recipe.thumbnail_url" :alt="recipe.title" class="size-full object-cover" />
            </div>
            <div class="p-4">
              <p class="truncate font-bold text-[color:var(--color-text)]">{{ recipe.title }}</p>
              <p class="mt-1 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
                {{ recipe.kcal ?? '-' }}kcal · {{ recipe.cook_minutes ?? '-' }}분
              </p>
            </div>
          </article>
          <template v-if="loading && !items.length">
            <article v-for="item in skeletonItems" :key="item" class="aspect-[4/5] rounded-[var(--radius-md)] bg-[#d7c89f]" />
          </template>
        </section>

        <div v-if="nextCursor" ref="sentinel" class="h-px" aria-hidden="true" />
        <p v-if="loading && items.length" class="py-4 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
          더 불러오는 중입니다...
        </p>
      </section>
    </main>
  </div>
</template>
