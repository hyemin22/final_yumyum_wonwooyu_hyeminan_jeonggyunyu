<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useIntersectionObserver, onClickOutside } from '@vueuse/core'
import { Button } from '@/shared/design-system'
import { meService, type SavedRecipeSort } from '../api'
import { useRecipeList } from '@/features/recipe/composables/useRecipeList'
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
const { items, nextCursor, loading, error, initialized, reload, loadMore } = useRecipeList((cursor) =>
  meService.getSaved({ sort: sort.value === 'recent' ? undefined : sort.value, cursor }),
)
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
  <!-- Mobile saved list -->
  <div class="md:hidden">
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
  </div>

  <!-- Desktop saved grid -->
  <div class="hidden md:block">
    <MyBreadcrumb :crumbs="[{ label: '마이', to: '/me' }, { label: '저장' }]" class="mb-3" />
    <header class="mb-5 flex items-start justify-between gap-4">
      <div>
        <h1 class="text-[28px] font-extrabold text-[color:var(--color-text)]">저장한 레시피</h1>
        <p class="mt-1 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
          총 {{ meStore.summary?.saved_count ?? items.length }}개
        </p>
      </div>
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
  </div>
</template>
