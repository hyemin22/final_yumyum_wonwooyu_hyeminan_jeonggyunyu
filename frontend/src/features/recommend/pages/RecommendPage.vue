<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Button, Icon } from '@/shared/design-system'
import { useDeviceLayout } from '@/shared/composables/useDeviceLayout'
import RecipeFilterBar, {
  type RecipeFilterState,
} from '@/features/recipe/components/RecipeFilterBar.vue'
import RecommendationCard from '../components/RecommendationCard.vue'
import RecommendationCardSkeleton from '../components/RecommendationCardSkeleton.vue'
import NutritionBalanceCard from '../components/NutritionBalanceCard.vue'
import { recommendationService, type RecommendationInsight } from '../api'
import { useRecipeList } from '@/features/recipe/composables/useRecipeList'

const router = useRouter()
const { isDesktop } = useDeviceLayout()

const insight = ref<RecommendationInsight | null>(null)
const insightLoading = ref(true)
const insightError = ref(false)
const filters = ref<RecipeFilterState>({
  tags: [],
  difficulties: [],
  maxMinutes: null,
  sort: 'latest',
})
const {
  items: recommendations,
  nextCursor,
  loading,
  initialized,
  error,
  reload,
  loadMore,
} = useRecipeList((cursor) =>
  recommendationService.getRecommendations({
    cursor,
    max_minutes: filters.value.maxMinutes ?? undefined,
    difficulty: filters.value.difficulties[0],
    sort: filters.value.sort,
  }),
)

const keywordTags = computed(() => insight.value?.keywords ?? [])
const balance = computed(() => insight.value?.balance ?? [])

const filteredRecommendations = computed(() => recommendations.value)

watch(
  () => [filters.value.maxMinutes, filters.value.difficulties.join(','), filters.value.sort],
  () => void reload(),
)

function resetFilters() {
  filters.value = { tags: [], difficulties: [], maxMinutes: null, sort: 'latest' }
}

async function loadInsight() {
  insightLoading.value = true
  insightError.value = false
  try {
    insight.value = await recommendationService.getInsight()
  } catch {
    insight.value = null
    insightError.value = true
  } finally {
    insightLoading.value = false
  }
}

onMounted(() => {
  void loadInsight()
  void reload()
})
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
          <Icon name="search" />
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
              {{
                insightLoading
                  ? '최근 식단을 분석하고 있어요.'
                  : insightError
                    ? 'AI 분석을 불러오지 못했어요.'
                    : insight?.insight
              }}
            </p>
            <Button
              v-if="insightError"
              class="mt-2"
              variant="secondary"
              size="sm"
              @click="loadInsight"
            >
              분석 다시 시도
            </Button>
            <p
              v-if="keywordTags.length"
              class="mt-2.5 text-[10px] text-[color:var(--color-text-soft)] md:mt-3.5 md:text-[11px]"
            >
              오늘 추천 키워드
            </p>
            <div v-if="keywordTags.length" class="mt-1 flex flex-wrap gap-1 md:mt-1.5 md:gap-1.5">
              <span
                v-for="tag in keywordTags"
                :key="tag"
                class="rounded-full border border-[var(--color-accent)] bg-white px-2.5 py-1 text-[10px] font-bold text-[color:var(--color-accent-hover)]"
              >
                #{{ tag }}
              </span>
            </div>
          </section>

          <NutritionBalanceCard v-if="balance.length" :items="balance" class="hidden md:block" />

          <RecipeFilterBar
            v-if="!isDesktop"
            v-model="filters"
            variant="dropdown"
            :tag-options="[]"
            single-difficulty
            show-sort
          />
        </aside>

        <section class="mt-[18px] min-h-[60dvh] min-w-0 md:mt-0">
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
            <RecipeFilterBar
              v-if="isDesktop"
              v-model="filters"
              variant="dropdown"
              :tag-options="[]"
              single-difficulty
              show-sort
            />
          </div>

          <!-- 초기 로딩: 스켈레톤 그리드 — 팝인·높이 점프 방지 -->
          <div
            v-if="loading && !initialized"
            aria-busy="true"
            aria-label="추천 불러오는 중"
            class="mt-2.5 grid grid-cols-2 gap-2 md:grid-cols-3 md:gap-3"
          >
            <RecommendationCardSkeleton v-for="n in 6" :key="n" />
          </div>

          <div aria-live="polite">
            <div v-if="error && !loading" class="py-12 text-center">
              <p class="text-[12px] text-[color:var(--color-text-soft)]">
                추천을 불러오지 못했습니다.
              </p>
              <Button class="mt-3" variant="secondary" size="sm" @click="reload">
                다시 시도
              </Button>
            </div>
            <div
              v-else-if="initialized && !filteredRecommendations.length"
              class="py-12 text-center"
            >
              <p class="text-[12px] text-[color:var(--color-text-soft)]">
                조건에 맞는 추천이 없어요.
              </p>
              <Button class="mt-3" variant="secondary" size="sm" @click="resetFilters">
                초기화
              </Button>
            </div>
          </div>

          <div
            v-if="filteredRecommendations.length"
            :aria-busy="loading"
            class="mt-2.5 grid grid-cols-2 gap-2 md:grid-cols-3 md:gap-3"
          >
            <RecommendationCard
              v-for="recipe in filteredRecommendations"
              :key="recipe.id"
              :recipe="recipe"
              @click="router.push(`/recipes/${recipe.id}`)"
            />
            <!-- loadMore 중: 꼬리 스켈레톤으로 공간 예약 -->
            <template v-if="loading && initialized">
              <RecommendationCardSkeleton v-for="n in 3" :key="`sk-${n}`" />
            </template>
          </div>

          <div v-if="nextCursor && !loading" class="mt-3.5 flex justify-center md:mt-[18px]">
            <Button variant="secondary" size="sm" @click="loadMore">더 보기</Button>
          </div>
        </section>
      </div>
    </div>
  </main>
</template>
