<script setup lang="ts">
/**
 * 레시피 검색 (FeedSearchV1 / WebSearchV1) — 라우트: /feed/search
 *
 * 명세(main.md#feedSearch): 제목 검색 + 디바운스 300ms 자동완성(최대 5개, match_count 표시) +
 * 관련 태그·인기 태그 + feed와 동일 필터·정렬 동시 적용. 검색어는 라우트 query `q`가 진실 소스.
 * 백엔드가 blank q를 400 처리하므로 빈 입력은 suggestions 호출을 억제한다.
 */
import { onMounted, nextTick, ref, watch, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useDebounceFn, useIntersectionObserver, useMediaQuery } from '@vueuse/core'
import { Button, Icon } from '@/shared/design-system'
import {
  useAppHeader,
  APP_HEADER_SEARCH_SLOT_ID,
  APP_HEADER_SEARCH_SLOT_DESKTOP_ID,
} from '@/shared/composables/useAppHeader'
import { recipeService, type RecipeSuggestion, type TagCount } from '../api'
import { filtersFromQuery, queryFromFilters, withSelectedTags } from '../filterQuery'
import { useRecipeList } from '../composables/useRecipeList'
import RecipeCard from '../components/RecipeCard.vue'
import RecipeCardSkeleton from '../components/RecipeCardSkeleton.vue'
import RecipeFilterBar, { type RecipeFilterState } from '../components/RecipeFilterBar.vue'

const route = useRoute()
const router = useRouter()

// 검색 폼은 곧 헤더 콘텐츠 — 셸 헤더 검색 영역으로 teleport.
// AppLayout 바깥(단독 mount 유닛 테스트, noop → teleportTarget null)에서는 비활성 → 폼이 제자리에 렌더.
const appHeader = useAppHeader()
// Tailwind md 브레이크포인트(768px) 기준으로 teleport 대상 슬롯을 동적으로 선택.
// 데스크톱: 웹 바의 #app-header-search-slot-desktop, 모바일: 모바일 바의 #app-header-search-slot.
// teleportReady가 onMounted+nextTick 이후 true가 되므로 첫 페인트 시점엔 isWide가 이미 결정됨.
const isWide = useMediaQuery('(min-width: 768px)')
const searchSlot = computed(() =>
  `#${isWide.value ? APP_HEADER_SEARCH_SLOT_DESKTOP_ID : APP_HEADER_SEARCH_SLOT_ID}`,
)
// 초기 마운트(딥링크/새로고침) 시 셸 헤더 슬롯이 아직 document 에 attach 되기 전이라 teleport 타깃을
// 못 찾는 문제 방지. Teleport 자체를 onMounted(트리 attach 완료) 이후에 v-if 로 마운트해 타깃에
// 곧바로 fresh-mount(이동 없음 → moveTeleport 크래시 회피). nextTick 은 paint 전 microtask 라 깜빡임 없음.
const teleportReady = ref(false)
onMounted(async () => {
  await nextTick()
  teleportReady.value = true
})

const filters = computed(() => filtersFromQuery(route.query))
const submittedQ = computed(() => (typeof route.query.q === 'string' ? route.query.q : ''))

const qInput = ref(submittedQ.value)

// ── 자동완성 ──────────────────────────────────────────────────────────────────
const suggestions = ref<RecipeSuggestion[]>([])
let suggestSeq = 0

async function fetchSuggestions(raw: string) {
  const q = raw.trim()
  // blank·입력이 이미 바뀐 디바운스 잔여 호출은 무시(백엔드 blank q = 400).
  // 방금 제출된 검색어와 같으면 재제안 불필요(제출 직후 드롭다운 재출현 방지)
  if (!q || q !== qInput.value.trim() || q === submittedQ.value) return
  const mySeq = ++suggestSeq
  try {
    const res = await recipeService.getSuggestions(q)
    if (mySeq === suggestSeq && q === qInput.value.trim()) suggestions.value = res.items
  } catch {
    // 자동완성 실패는 조용히 무시 — 검색 자체는 가능
  }
}

const debouncedSuggest = useDebounceFn(fetchSuggestions, 300)

watch(qInput, (value) => {
  if (!value.trim()) {
    suggestSeq++ // 응답 대기 중인 제안 폐기
    suggestions.value = []
    return
  }
  debouncedSuggest(value)
})

// ── 검색 결과 ─────────────────────────────────────────────────────────────────
const matchCount = ref<number | null>(null)
const relatedTags = ref<TagCount[]>([])

const { items, nextCursor, loading, error, initialized, reload, loadMore } = useRecipeList(
  async (cursor) => {
    const res = await recipeService.searchRecipes(submittedQ.value, {
      tags: filters.value.tags,
      difficulties: filters.value.difficulties,
      maxMinutes: filters.value.maxMinutes ?? undefined,
      sort: filters.value.sort,
      cursor,
    })
    if (!cursor) {
      matchCount.value = res.match_count
      relatedTags.value = res.related_tags
    }
    return res
  },
)

// ── 검색-전 태그 선택 (pendingTags) ────────────────────────────────────────────
// 인기/관련 태그 칩을 클릭 시 /feed 로 점프하지 않고, 로컬에서 선택 토글.
// 검색 제출 시 키워드와 함께 쿼리에 포함. 제출 후 초기화.
const pendingTags = ref<string[]>([])

function togglePendingTag(name: string) {
  pendingTags.value = pendingTags.value.includes(name)
    ? pendingTags.value.filter((t) => t !== name)
    : [...pendingTags.value, name]
}

// ── 인기 태그(검색 전 초기 화면) ───────────────────────────────────────────────
const popularTags = ref<TagCount[]>([])

onMounted(() => {
  recipeService
    .getTags()
    .then((res) => {
      popularTags.value = res.items
    })
    .catch(() => {})
  if (submittedQ.value) reload()
})

watch(
  () => route.query,
  () => {
    // 다른 라우트로 떠나는 중의 query 변화는 무시(언마운트 직전 불필요 요청 방지)
    if (route.name !== 'feed-search') return
    qInput.value = submittedQ.value
    if (submittedQ.value) reload()
  },
)

function submitSearch(keyword: string) {
  const q = keyword.trim()
  if (!q) return
  suggestSeq++
  suggestions.value = []
  qInput.value = q
  // 검색-전 pendingTags를 키워드와 함께 쿼리에 포함
  const merged = { ...filters.value, tags: pendingTags.value }
  router.replace({ query: { ...queryFromFilters(merged), q } })
  pendingTags.value = []
}

function onFiltersChange(next: RecipeFilterState) {
  const query = queryFromFilters(next)
  if (submittedQ.value) query.q = submittedQ.value
  router.replace({ query })
}

// related_tags는 선택 태그를 제외하고 내려옴 — 선택 태그를 병합해 해제 가능하게 유지
const filterTagOptions = computed(() =>
  withSelectedTags(
    relatedTags.value.length ? relatedTags.value : popularTags.value,
    filters.value.tags,
  ),
)

const sentinel = ref<HTMLElement | null>(null)
useIntersectionObserver(sentinel, (entries) => {
  if (entries.some((e) => e.isIntersecting)) loadMore()
})
</script>

<template>
  <!-- 검색 폼은 셸 헤더 검색 영역으로 teleport. teleportTarget 이 없으면(단독 mount) 제자리 렌더. -->
  <Teleport v-if="teleportReady" :to="searchSlot" :disabled="!appHeader.teleportTarget">
    <form class="flex items-center gap-2" @submit.prevent="submitSearch(qInput)">
      <!-- 뒤로 버튼 — DS Icon 사용(raw ← 글리프 제거) -->
      <button
        type="button"
        aria-label="뒤로 가기"
        class="grid size-9 shrink-0 place-items-center rounded-full text-[color:var(--color-text-soft)] transition-colors hover:bg-[var(--color-bg-muted)] active:scale-90"
        @click="router.back()"
      >
        <Icon name="back" />
      </button>
      <!-- 검색 pill — idle pill과 동일 모양: radius-pill + bg-muted + leading search icon -->
      <div class="relative flex-1">
        <div class="flex items-center gap-2 rounded-[var(--radius-pill)] bg-[var(--color-bg-muted)] px-4 py-2 focus-within:bg-[var(--color-bg-muted)] focus-within:shadow-[var(--ring-brand)]">
          <Icon name="search" class="shrink-0 text-[color:var(--color-text-muted)]" aria-hidden="true" />
          <input
            v-model="qInput"
            type="search"
            placeholder="레시피 검색"
            autocomplete="off"
            aria-label="레시피 검색"
            class="min-w-0 flex-1 bg-transparent text-[length:var(--font-size-label)] text-[color:var(--color-text)] placeholder:text-[color:var(--color-text-muted)] focus:outline-none"
          />
          <!-- 인라인 제출: idle엔 별도 버튼이 없으므로 작은 send 아이콘 또는 엔터로만 제출 가능. 여기선 시각 노이즈 최소화 — Enter로 제출 -->
        </div>
        <ul
          v-if="suggestions.length"
          class="absolute inset-x-0 top-full z-20 mt-1 overflow-hidden rounded-[var(--radius-md)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] shadow-[var(--shadow-md)]"
        >
          <li v-for="s in suggestions" :key="s.keyword">
            <button
              type="button"
              class="flex w-full items-baseline justify-between gap-2 px-3 py-2 text-left text-[length:var(--font-size-label)] text-[color:var(--color-text)] hover:bg-[var(--color-bg-muted)]"
              @click="submitSearch(s.keyword)"
            >
              <span class="line-clamp-1">{{ s.keyword }}</span>
              <span class="shrink-0 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
                {{ s.match_count }}개
              </span>
            </button>
          </li>
        </ul>
      </div>
      <Button type="submit" size="sm">검색</Button>
    </form>
  </Teleport>

  <main class="w-full bg-[var(--color-bg)] px-5 pt-4 pb-8 md:mx-auto md:max-w-screen-xl md:px-8 md:pb-10">

    <!-- ── 검색 전: 2-col (좌=유도·선택태그 / 우=인기태그 레일) ── -->
    <template v-if="!submittedQ">
      <div class="md:grid md:grid-cols-[minmax(0,1fr)_260px] md:gap-6">
        <div>
          <!-- 선택된 태그 활성 칩 (키워드와 함께 제출됨) -->
          <div v-if="pendingTags.length" class="flex flex-wrap gap-1.5">
            <button
              v-for="name in pendingTags"
              :key="name"
              type="button"
              :aria-pressed="true"
              class="rounded-full border border-[var(--color-brand)] bg-[var(--color-brand)] px-3 py-1 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-on-brand)]"
              @click="togglePendingTag(name)"
            >
              #{{ name }} ×
            </button>
          </div>

          <!-- 모바일: 인기 태그 목록 (md+에서는 우 aside로 이동하여 숨김) -->
          <section class="mt-3 flex flex-col gap-3 md:hidden">
            <h2 class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-soft)]">
              인기 태그 <span class="font-normal text-[color:var(--color-text-muted)]">— 탭하여 검색에 추가</span>
            </h2>
            <div class="flex flex-wrap gap-1.5" role="group" aria-label="인기 태그 선택">
              <button
                v-for="tag in popularTags"
                :key="tag.id"
                type="button"
                :aria-pressed="pendingTags.includes(tag.name)"
                :class="[
                  'rounded-full border px-3 py-1 text-[length:var(--font-size-label)] font-semibold transition-colors',
                  pendingTags.includes(tag.name)
                    ? 'border-[var(--color-brand)] bg-[var(--color-brand)] text-[color:var(--color-text-on-brand)]'
                    : 'border-[var(--color-border)] bg-[var(--color-bg-surface)] text-[color:var(--color-text-soft)]'
                ]"
                @click="togglePendingTag(tag.name)"
              >
                #{{ tag.name }} <span :class="pendingTags.includes(tag.name) ? 'text-[color:var(--color-text-on-brand)] opacity-70' : 'text-[color:var(--color-text-muted)]'">{{ tag.recipe_count }}</span>
              </button>
            </div>
          </section>
          <!-- 웹: 검색 유도 메시지 -->
          <p class="hidden md:block py-12 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-muted)]">
            키워드를 입력하고 태그를 골라 검색해보세요
          </p>
        </div>

        <!-- 우 aside: 인기 #태그 레일 (md+만 표시) -->
        <aside class="hidden md:block">
          <h2 class="mb-3 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-soft)]">
            인기 #태그 <span class="font-normal text-[color:var(--color-text-muted)]">— 클릭하여 추가</span>
          </h2>
          <div class="flex flex-col gap-1" role="group" aria-label="인기 태그 선택">
            <button
              v-for="tag in popularTags"
              :key="tag.id"
              type="button"
              :aria-pressed="pendingTags.includes(tag.name)"
              :class="[
                'flex w-full items-center justify-between rounded-[var(--radius-md)] px-3 py-2 text-left text-[length:var(--font-size-label)] font-semibold transition-colors',
                pendingTags.includes(tag.name)
                  ? 'bg-[var(--color-brand-tint)] text-[color:var(--color-brand-deep)]'
                  : 'text-[color:var(--color-text)] hover:bg-[var(--color-bg-muted)]'
              ]"
              @click="togglePendingTag(tag.name)"
            >
              <span>#{{ tag.name }}</span>
              <span class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">{{ tag.recipe_count }}</span>
            </button>
          </div>
        </aside>
      </div>
    </template>

    <!-- ── 검색 후: 풀폭 — FeedPage와 동일 구조 ── -->
    <template v-else>
      <!-- 결과 헤더: 제목·카운트 + dropdown 필터(난이도·시간·정렬) -->
      <div class="flex items-center justify-between gap-3">
        <h2 class="text-[13px] font-bold md:text-[14px] md:font-semibold">
          <span>'{{ submittedQ }}' 검색 결과</span>
          <small v-if="matchCount !== null" class="ml-1 text-[11px] font-normal text-[color:var(--color-text-muted)]">
            {{ matchCount }}건
          </small>
        </h2>
        <RecipeFilterBar
          :model-value="filters"
          variant="dropdown"
          :tag-options="[]"
          :show-tags="false"
          show-sort
          @update:model-value="onFiltersChange"
        />
      </div>
      <!-- 태그 칩 행 — 관련/선택 태그를 chips variant로 노출(선택·해제 가능) -->
      <RecipeFilterBar
        v-if="filterTagOptions.length"
        :model-value="filters"
        :tag-options="filterTagOptions"
        :show-difficulty="false"
        :show-time="false"
        :show-sort="false"
        class="mt-2"
        @update:model-value="onFiltersChange"
      />

      <div aria-live="polite">
        <p
          v-if="error && !items.length"
          class="mt-10 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
        >
          검색에 실패했습니다.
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
          '{{ submittedQ }}'에 맞는 레시피가 없어요.
        </p>
        <!-- 명세상 빈 결과 → 추천 영상 유도. recommend 페이지 구현 전까지 피드 복귀로 대체 -->
        <Button variant="secondary" size="sm" @click="router.push('/feed')">피드로 돌아가기</Button>
      </div>

      <!-- 초기 로딩 스켈레톤 — FeedPage와 동일 패턴 -->
      <div
        v-if="loading && !items.length"
        aria-busy="true"
        aria-label="레시피 불러오는 중"
        class="mt-4 grid grid-cols-2 gap-3 md:grid-cols-3 lg:grid-cols-4"
      >
        <RecipeCardSkeleton v-for="n in 6" :key="n" />
      </div>

      <!-- 결과 그리드: FeedPage와 동일 cols -->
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
        <!-- 무한스크롤 꼬리 스켈레톤 -->
        <template v-if="loading">
          <RecipeCardSkeleton v-for="n in 3" :key="`sk-${n}`" />
        </template>
      </div>

      <div v-if="nextCursor" ref="sentinel" class="h-px" aria-hidden="true" />
    </template>
  </main>
</template>
