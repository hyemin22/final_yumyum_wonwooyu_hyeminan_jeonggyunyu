<script setup lang="ts">
/**
 * 사진 분석 결과 (PhotoAnalysisV1 / PhotoAnalysisWebV1) — 라우트: /meals/:id
 *
 * 이슈 #3(기록 ②): #2 placeholder를 교체.
 * - 끼니 존재(404)·소유권(403)·분석 상태(analyzing/failed) 분기 처리.
 * - done 시 추정 음식 리스트(isAiEstimated 배지, 영양) + 끼니 총 영양 표시.
 * - 편집 모드: PhotoAnalysisEditV1 (이슈 #3 커밋 4).
 */
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Button } from '@/shared/design-system'
import { captureApi } from '../api'
import { isApiError } from '@/shared/services/http'
import type { Meal, MealItem, MealNutrition } from '../types'
import PhotoAnalysisEditV1 from '../components/PhotoAnalysisEditV1.vue'

const props = defineProps<{ id: string }>()
const router = useRouter()

const loading = ref(true)
const errorCode = ref<'NOT_FOUND' | 'FORBIDDEN' | 'SERVER' | null>(null)
const meal = ref<Meal | null>(null)

/** 편집 모드 토글 — PhotoAnalysisEditV1 표시 여부 */
const editing = ref(false)

/** PhotoAnalysisEditV1 @update 수신 → meal의 items·nutrition 갱신 */
function handleMealUpdate(updated: { items: MealItem[]; nutrition: MealNutrition }) {
  if (!meal.value) return
  meal.value = { ...meal.value, items: updated.items, nutrition: updated.nutrition }
}

async function fetchMeal() {
  loading.value = true
  errorCode.value = null
  try {
    meal.value = await captureApi.getMeal(Number(props.id))
  } catch (e) {
    if (isApiError(e)) {
      if (e.status === 404) errorCode.value = 'NOT_FOUND'
      else if (e.status === 403) errorCode.value = 'FORBIDDEN'
      else errorCode.value = 'SERVER'
    } else {
      errorCode.value = 'SERVER'
    }
  } finally {
    loading.value = false
  }
}

onMounted(fetchMeal)

/** 영양값을 소수점 1자리로 포맷 (null은 '-') */
function fmt(v: number | null): string {
  return v == null ? '-' : Number.isInteger(v) ? String(v) : v.toFixed(1)
}
</script>

<template>
  <div class="flex min-h-dvh flex-col bg-[var(--color-bg)]">
    <header
      class="sticky top-0 z-10 flex items-center gap-3 border-b border-[var(--color-border)] bg-[var(--color-bg-surface)] px-5 py-3"
    >
      <button
        type="button"
        aria-label="홈으로"
        class="grid size-9 place-items-center rounded-full bg-[var(--color-bg-muted)] text-[color:var(--color-text-soft)]"
        @click="router.push('/home')"
      >
        ←
      </button>
      <h1 class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
        분석 결과
      </h1>
    </header>

    <main class="w-full flex-1 px-5 pt-4 pb-28 md:mx-auto md:max-w-screen-xl md:px-8">
      <!-- 로딩·에러·비완료 상태 피드백 -->
      <div aria-live="polite">
        <p
          v-if="loading"
          class="mt-10 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
        >
          불러오는 중…
        </p>
        <p
          v-else-if="errorCode === 'NOT_FOUND'"
          class="mt-10 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
        >
          끼니를 찾을 수 없습니다.
        </p>
        <p
          v-else-if="errorCode === 'FORBIDDEN'"
          class="mt-10 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
        >
          접근 권한이 없습니다.
        </p>
        <p
          v-else-if="errorCode === 'SERVER'"
          class="mt-10 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
        >
          정보를 불러오지 못했습니다.
        </p>
        <p
          v-else-if="meal && (meal.status === 'analyzing' || meal.status === 'uploaded')"
          class="mt-10 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
        >
          아직 분석 중이에요. 잠시 후 다시 확인해 주세요.
        </p>
        <p
          v-else-if="meal && meal.status === 'failed'"
          class="mt-10 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
        >
          분석에 실패했습니다.
        </p>
      </div>

      <!-- 분析 완료(done) — 편집 모드 / 읽기 모드 -->
      <template v-if="meal && meal.status === 'done' && !loading">
        <!-- ① 편집 모드 -->
        <PhotoAnalysisEditV1
          v-if="editing"
          :meal="meal"
          :mealId="Number(id)"
          @update="handleMealUpdate"
          @addFood="() => {/* 커밋 5: BottomSheet 실연결 예정 */}"
          @done="editing = false"
        />

        <!-- ② 읽기 모드 -->
        <template v-else>
          <!-- 끼니 메타 -->
          <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
            {{ meal.slotLabelKo }} · {{ meal.eatenAtHHMM }}
          </p>

          <!-- 끼니 총 영양 카드 -->
          <section
            class="mt-3 rounded-2xl bg-[var(--color-bg-surface)] p-4 shadow-sm"
            aria-label="끼니 총 영양"
          >
            <h2
              class="mb-2 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]"
            >
              총 영양
            </h2>
            <div class="grid grid-cols-4 gap-2 text-center">
              <div>
                <p
                  class="text-[length:var(--font-size-h2)] font-extrabold text-[color:var(--color-text)]"
                >
                  {{ fmt(meal.nutrition.kcal) }}
                </p>
                <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
                  kcal
                </p>
              </div>
              <div>
                <p
                  class="text-[length:var(--font-size-h2)] font-extrabold text-[color:var(--color-text)]"
                >
                  {{ fmt(meal.nutrition.carbG) }}
                </p>
                <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
                  탄수화물
                </p>
              </div>
              <div>
                <p
                  class="text-[length:var(--font-size-h2)] font-extrabold text-[color:var(--color-text)]"
                >
                  {{ fmt(meal.nutrition.proteinG) }}
                </p>
                <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
                  단백질
                </p>
              </div>
              <div>
                <p
                  class="text-[length:var(--font-size-h2)] font-extrabold text-[color:var(--color-text)]"
                >
                  {{ fmt(meal.nutrition.fatG) }}
                </p>
                <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
                  지방
                </p>
              </div>
            </div>
          </section>

          <!-- 음식 항목 리스트 -->
          <section aria-label="분析된 음식 목록" class="mt-4">
            <h2
              class="mb-2 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)]"
            >
              분析된 음식
            </h2>
            <ul class="flex flex-col gap-2">
              <li
                v-for="item in meal.items"
                :key="item.id"
                class="flex items-start justify-between rounded-xl bg-[var(--color-bg-surface)] p-3 shadow-sm"
              >
                <div class="flex-1">
                  <div class="flex items-center gap-1.5">
                    <span
                      class="text-[length:var(--font-size-body)] font-medium text-[color:var(--color-text)]"
                    >
                      {{ item.name }}
                    </span>
                    <span
                      v-if="item.isAiEstimated"
                      class="rounded bg-[var(--color-bg-muted)] px-1.5 py-0.5 text-[10px] text-[color:var(--color-text-soft)]"
                      aria-label="AI 추정값"
                    >
                      AI 추정
                    </span>
                  </div>
                  <p
                    class="mt-0.5 text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]"
                  >
                    {{ item.grams }}g
                  </p>
                </div>
                <div class="text-right text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
                  <p>{{ fmt(item.nutrition.kcal) }} kcal</p>
                  <p>탄 {{ fmt(item.nutrition.carbG) }} · 단 {{ fmt(item.nutrition.proteinG) }} · 지 {{ fmt(item.nutrition.fatG) }}g</p>
                </div>
              </li>
            </ul>
          </section>

          <!-- 액션 버튼 -->
          <div class="mt-6 flex flex-col gap-3">
            <Button size="lg" variant="primary" @click="editing = true">
              수정하기
            </Button>
            <Button size="lg" variant="secondary" @click="router.push('/home')">
              홈으로
            </Button>
          </div>
        </template>
      </template>

      <!-- 에러/비완료 시 홈 버튼 -->
      <template v-if="!loading && (errorCode || (meal && meal.status !== 'done'))">
        <div class="mt-6 flex flex-col gap-3">
          <Button v-if="errorCode === 'SERVER'" size="lg" variant="secondary" @click="fetchMeal">
            다시 시도
          </Button>
          <Button size="lg" variant="primary" @click="router.push('/home')">
            홈으로
          </Button>
        </div>
      </template>
    </main>
  </div>
</template>
