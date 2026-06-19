<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Button } from '@/shared/design-system'
import { useDeviceLayout } from '@/shared/composables/useDeviceLayout'
import type { RecipeListItem } from '@/features/recipe/api'
import RecipeFilterBar, {
  type RecipeFilterState,
} from '@/features/recipe/components/RecipeFilterBar.vue'
import RecommendationCard from '../components/RecommendationCard.vue'
import { recommendationService, type RecommendationInsight } from '../api'

const router = useRouter()
const { isDesktop } = useDeviceLayout()

const insight = ref<RecommendationInsight | null>(null)
const recommendations = ref<RecipeListItem[]>([])
const loading = ref(false)
const initialized = ref(false)
const error = ref(false)
const page = ref(1)
const filters = ref<RecipeFilterState>({
  tags: [],
  difficulties: [],
  maxMinutes: null,
  sort: 'latest',
})

const keywordTags = computed(() => {
  const counts = new Map<string, number>()
  for (const recipe of recommendations.value) {
    for (const tag of recipe.tags) counts.set(tag, (counts.get(tag) ?? 0) + 1)
  }
  const tags = [...counts.entries()]
    .sort((a, b) => b[1] - a[1])
    .slice(0, 6)
    .map(([name]) => name)
  return tags.length ? tags : ['고단백', '연어', '두부요리', '15분 요리', '한식', '저칼로리']
})

const filteredRecommendations = computed(() => {
  const items = recommendations.value.filter((recipe) => {
    const matchesMinutes =
      filters.value.maxMinutes === null ||
      (recipe.cook_minutes !== null && recipe.cook_minutes <= filters.value.maxMinutes)
    const matchesDifficulty =
      !filters.value.difficulties.length ||
      (recipe.difficulty !== null && filters.value.difficulties.includes(recipe.difficulty))
    return matchesMinutes && matchesDifficulty
  })

  return [...items].sort((a, b) => {
    if (filters.value.sort === 'popular') return b.save_count - a.save_count
    if (filters.value.sort === 'shortest') {
      return (a.cook_minutes ?? Number.MAX_SAFE_INTEGER) - (b.cook_minutes ?? Number.MAX_SAFE_INTEGER)
    }
    return new Date(b.created_at).getTime() - new Date(a.created_at).getTime()
  })
})

const pageSize = computed(() => (isDesktop.value ? 9 : 6))
const totalPages = computed(() =>
  Math.max(1, Math.ceil(filteredRecommendations.value.length / pageSize.value)),
)
const pagedRecommendations = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return filteredRecommendations.value.slice(start, start + pageSize.value)
})

const balanceSignals = computed(() =>
  (insight.value?.nutrients ?? []).map((nutrient) => ({
    ...nutrient,
    percent: nutrient.percent ?? (nutrient.status === 'low' ? 62 : 100),
  })),
)

watch(
  filters,
  () => {
    page.value = 1
  },
  { deep: true },
)

watch([totalPages, pageSize], () => {
  if (page.value > totalPages.value) page.value = totalPages.value
})

function resetFilters() {
  filters.value = { tags: [], difficulties: [], maxMinutes: null, sort: 'latest' }
}

async function load() {
  loading.value = true
  error.value = false
  try {
    const [nextInsight, nextRecommendations] = await Promise.all([
      recommendationService.getInsight(),
      recommendationService.getRecommendations({ limit: 30 }),
    ])
    insight.value = nextInsight
    recommendations.value = nextRecommendations.items
  } catch {
    error.value = true
  } finally {
    loading.value = false
    initialized.value = true
  }
}

onMounted(load)
</script>

<template>
  <main
    class="min-h-dvh bg-[var(--color-bg)] pb-[calc(var(--tabbar-height)+max(var(--safe-area-bottom),1rem))] md:pb-10"
  >
    <div class="mx-auto w-full max-w-screen-xl px-[18px] pt-4 md:px-8 md:pt-6">
      <header class="flex items-start justify-between">
        <div>
          <h1 class="text-[20px] font-bold text-[color:var(--color-text)] md:text-[22px]">
            요리 추천
          </h1>
          <p class="mt-1 text-[11px] text-[color:var(--color-text-muted)]">
            <span class="md:hidden">최근 식단 분석 기반</span>
            <span class="hidden md:inline">최근 7일 식단 + 저장 영상 분석 기반</span>
          </p>
        </div>
        <button
          type="button"
          aria-label="레시피 검색"
          class="grid size-8 place-items-center rounded-full text-[16px] text-[color:var(--color-text-soft)] md:hidden"
          @click="router.push('/feed/search')"
        >
          🔍
        </button>
      </header>

      <div class="mt-4 hidden border-b border-[var(--color-border-soft)] md:flex">
        <div
          class="border-b-2 border-[var(--color-accent)] py-2.5 text-[13px] font-bold text-[color:var(--color-accent-hover)]"
        >
          ✨ 내 영양소 기준
        </div>
      </div>

      <div class="mt-4 md:mt-[18px] md:grid md:grid-cols-[280px_minmax(0,1fr)] md:gap-5">
        <aside class="flex flex-col gap-3.5">
          <section
            class="rounded-[12px] border border-[var(--color-accent)] bg-[var(--color-accent-tint)] p-3 md:p-4"
          >
            <div class="mb-2 flex items-center gap-1.5 md:mb-2.5">
              <span
                class="rounded-full bg-[var(--color-accent)] px-2 py-1 text-[10px] font-bold text-white"
              >
                <span class="md:hidden">✨ AI</span>
                <span class="hidden md:inline">✨ AI 영양분석</span>
              </span>
              <span
                class="text-[10px] font-semibold text-[color:var(--color-accent-hover)] md:hidden"
              >
                지난 7일 분석
              </span>
            </div>
            <p class="text-[12px] leading-[1.5] text-[color:var(--color-text)]">
              {{ insight?.description ?? '최근 식단을 분석하고 있어요.' }}
            </p>
            <p
              class="mt-2.5 text-[10px] text-[color:var(--color-text-soft)] md:mt-3.5 md:text-[11px]"
            >
              오늘 추천 키워드
            </p>
            <div class="mt-1 flex flex-wrap gap-1 md:mt-1.5 md:gap-1.5">
              <span
                v-for="tag in keywordTags"
                :key="tag"
                class="rounded-full border border-[var(--color-accent)] bg-white px-2.5 py-1 text-[10px] font-bold text-[color:var(--color-accent-hover)]"
              >
                #{{ tag }}
              </span>
            </div>
          </section>

          <RecipeFilterBar
            v-if="!isDesktop"
            v-model="filters"
            variant="dropdown"
            :tag-options="[]"
          />

          <section
            class="hidden rounded-[12px] border border-[var(--color-border)] bg-[var(--color-bg-surface)] p-4 md:block"
          >
            <h2 class="mb-2.5 text-[12px] font-semibold text-[color:var(--color-text)]">
              이번 주 영양 밸런스
            </h2>
            <div v-for="signal in balanceSignals" :key="signal.name" class="mb-2.5 last:mb-0">
              <div class="flex justify-between text-[10px]">
                <span>{{ signal.name }}</span>
                <span
                  :class="
                    signal.status === 'low'
                      ? 'text-[#c0392b]'
                      : 'text-[color:var(--color-accent-hover)]'
                  "
                >
                  {{ signal.percent }}% · {{ signal.status === 'low' ? '부족' : '충분' }}
                </span>
              </div>
              <div
                class="mt-1 h-[5px] overflow-hidden rounded-full bg-[var(--color-border-soft)]"
              >
                <div
                  class="h-full rounded-full"
                  :class="
                    signal.status === 'low' ? 'bg-[#c0392b]' : 'bg-[var(--color-accent)]'
                  "
                  :style="{ width: `${Math.min(signal.percent, 100)}%` }"
                />
              </div>
            </div>
          </section>
        </aside>

        <section class="mt-[18px] min-w-0 md:mt-0">
          <div class="flex items-center justify-between gap-3">
            <h2 class="text-[13px] font-bold md:text-[14px] md:font-semibold">
              <span class="md:hidden">추천 영상</span>
              <span class="hidden md:inline">
                당신을 위한 추천
                <small class="ml-1 text-[11px] font-normal text-[color:var(--color-text-muted)]">
                  총 {{ filteredRecommendations.length }}개
                </small>
              </span>
            </h2>
            <span class="text-[10px] text-[color:var(--color-text-muted)] md:hidden">
              {{ page }} / {{ totalPages }} 페이지
            </span>
            <RecipeFilterBar
              v-if="isDesktop"
              v-model="filters"
              variant="dropdown"
              :tag-options="[]"
            />
          </div>

          <div aria-live="polite">
            <p
              v-if="loading && !initialized"
              class="py-12 text-center text-[11px] text-[color:var(--color-text-muted)]"
            >
              맞춤 추천을 준비하는 중…
            </p>
            <div v-else-if="error" class="py-12 text-center">
              <p class="text-[12px] text-[color:var(--color-text-soft)]">
                추천을 불러오지 못했습니다.
              </p>
              <Button class="mt-3" variant="secondary" size="sm" @click="load">
                다시 시도
              </Button>
            </div>
            <div v-else-if="initialized && !pagedRecommendations.length" class="py-12 text-center">
              <p class="text-[12px] text-[color:var(--color-text-soft)]">
                조건에 맞는 추천이 없어요.
              </p>
              <Button class="mt-3" variant="secondary" size="sm" @click="resetFilters">
                초기화
              </Button>
            </div>
          </div>

          <div
            v-if="pagedRecommendations.length"
            class="mt-2.5 grid grid-cols-2 gap-2 md:grid-cols-3 md:gap-3"
          >
            <RecommendationCard
              v-for="recipe in pagedRecommendations"
              :key="recipe.id"
              :recipe="recipe"
              @click="router.push(`/recipes/${recipe.id}`)"
            />
          </div>

          <div
            v-if="filteredRecommendations.length"
            class="mt-3.5 flex items-center justify-between md:mt-[18px] md:justify-center md:gap-1"
          >
            <button
              type="button"
              :disabled="page === 1"
              class="h-9 min-w-[84px] rounded-[var(--radius-md)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-3 text-[11px] text-[color:var(--color-text-soft)] disabled:opacity-40 md:h-7 md:min-w-0 md:px-2.5"
              @click="page -= 1"
            >
              ← <span class="md:hidden">이전</span>
            </button>

            <div class="flex gap-1 md:hidden" aria-hidden="true">
              <span
                v-for="number in totalPages"
                :key="number"
                class="h-[5px] rounded-full"
                :class="
                  number === page
                    ? 'w-3.5 bg-[var(--color-accent)]'
                    : 'w-[5px] bg-[var(--color-border)]'
                "
              />
            </div>

            <div class="hidden gap-1 md:flex">
              <button
                v-for="number in totalPages"
                :key="number"
                type="button"
                :aria-current="number === page ? 'page' : undefined"
                class="grid size-7 place-items-center rounded-[6px] border text-[11px] font-medium"
                :class="
                  number === page
                    ? 'border-[var(--color-accent)] bg-[var(--color-accent)] font-bold text-white'
                    : 'border-[var(--color-border)] bg-[var(--color-bg-surface)] text-[color:var(--color-text-soft)]'
                "
                @click="page = number"
              >
                {{ number }}
              </button>
            </div>

            <button
              type="button"
              :disabled="page === totalPages"
              class="h-9 min-w-[84px] rounded-[var(--radius-md)] border border-[var(--color-accent)] bg-[var(--color-accent)] px-3 text-[11px] font-semibold text-white disabled:border-[var(--color-border)] disabled:bg-[var(--color-bg-surface)] disabled:text-[color:var(--color-text-muted)] disabled:opacity-40 md:h-7 md:min-w-0 md:px-2.5"
              @click="page += 1"
            >
              <span class="md:hidden">다음</span> →
            </button>
          </div>
        </section>
      </div>
    </div>
  </main>
</template>
