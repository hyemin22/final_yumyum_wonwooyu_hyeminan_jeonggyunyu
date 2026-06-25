<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { BrowseHeader, Button } from '@/shared/design-system'
import { useDeviceLayout } from '@/shared/composables/useDeviceLayout'
import RecipeFilterBar, {
  type RecipeFilterState,
} from '@/features/recipe/components/RecipeFilterBar.vue'
import RecipeCard from '@/features/recipe/components/RecipeCard.vue'
import RecipeCardSkeleton from '@/features/recipe/components/RecipeCardSkeleton.vue'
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
// 최근 7일 기록 없음: BE는 기록 0이면 keywords=[] 반환(insight는 NO_DATA 안내문).
// Array.isArray 로 keywords 필드 누락(파싱 실패)과 빈 배열을 구분한다.
const noWeeklyData = computed(
  () =>
    !insightLoading.value &&
    !insightError.value &&
    insight.value !== null &&
    Array.isArray(insight.value.keywords) &&
    insight.value.keywords.length === 0,
)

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
      <BrowseHeader
        title="요리 추천"
        subtitle-mobile="최근 7일 식단 기반"
        subtitle-desktop="최근 7일 식단 기반"
      />

      <div class="mt-4 md:mt-[18px] md:grid md:grid-cols-[280px_minmax(0,1fr)] md:gap-5">
        <aside class="flex flex-col gap-3.5">
          <section
            class="relative rounded-[12px] border border-[var(--color-accent)] bg-[var(--color-accent-tint)] p-3 md:p-4"
            :class="{ 'min-h-[120px]': noWeeklyData }"
          >
            <div class="mb-2 flex items-center gap-1.5 md:mb-2.5">
              <span
                class="rounded-full bg-[var(--color-accent)] px-2 py-1 text-[10px] font-bold text-[color:var(--color-text-on-accent)]"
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
                    : noWeeklyData
                      ? ''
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
                class="rounded-full border border-[var(--color-accent)] bg-[var(--color-bg-surface)] px-2.5 py-1 text-[10px] font-bold text-[color:var(--color-accent-hover)]"
              >
                #{{ tag }}
              </span>
            </div>
            <div
              v-if="noWeeklyData"
              role="status"
              class="absolute inset-0 flex items-center justify-center rounded-[12px] bg-white/42 px-4 backdrop-blur-[1.5px]"
            >
              <div
                class="w-full max-w-[240px] rounded-[16px] bg-white/78 px-4 py-3 text-center shadow-[0_16px_30px_rgba(118,146,73,0.14)]"
              >
                <p class="text-[13px] font-extrabold tracking-[-0.02em] text-[#213116]">
                  최근 7일간 기록된 식단이 없어요
                </p>
                <p class="mt-1 text-[11px] font-medium leading-5 text-[#778b5d]">
                  식단을 기록하면 AI가 영양을 분석해 드려요
                </p>
              </div>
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
            <RecipeCardSkeleton v-for="n in 6" :key="n" />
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
            <RecipeCard
              v-for="recipe in filteredRecommendations"
              :key="recipe.id"
              :recipe="recipe"
              class="motion-safe:animate-f5-fade-in"
              @click="router.push(`/recipes/${recipe.id}`)"
            />
            <!-- loadMore 중: 꼬리 스켈레톤으로 공간 예약 -->
            <template v-if="loading && initialized">
              <RecipeCardSkeleton v-for="n in 3" :key="`sk-${n}`" />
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
