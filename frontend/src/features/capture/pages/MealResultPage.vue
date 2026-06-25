<script setup lang="ts">
/**
 * 사진 분석 결과 (PhotoAnalysisV1 / PhotoAnalysisWebV1) — 라우트: /meals/:id
 *
 * 이슈 #3(기록 ②): #2 placeholder를 교체.
 * - 끼니 존재(404)·소유권(403)·분석 상태(analyzing/failed) 분기 처리.
 * - done 시 추정 음식 리스트(isAiEstimated 배지, 영양) + 끼니 총 영양 표시.
 * - 편집 모드: PhotoAnalysisEditV1 (이슈 #3 커밋 4).
 * - #43: 웹 2-col(좌 사진·우 영양), 총칼로리 hero 카드 + 탄단지 진행바.
 */
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { Button, Card } from '@/shared/design-system'
import { captureApi } from '../api'
import { isApiError } from '@/shared/services/http'
import type { Meal, MealItem, MealNutrition } from '../types'
import PhotoAnalysisEditV1 from '../components/PhotoAnalysisEditV1.vue'
import { useMeStore } from '@/features/me/store'

const props = defineProps<{ id: string }>()
const router = useRouter()

// me 스토어 — 라우터 가드에서 이미 hydrate됨, 추가 fetch 없음.
const { targetKcal, macroCarbPct, macroProteinPct, macroFatPct } = storeToRefs(useMeStore())

const loading = ref(true)
const errorCode = ref<'NOT_FOUND' | 'FORBIDDEN' | 'SERVER' | null>(null)
const meal = ref<Meal | null>(null)

/** 편집 모드 토글 — PhotoAnalysisEditV1 표시 여부 */
const editing = ref(false)

/** PhotoAnalysisEditV1 @update 수신 → meal의 메타 및 items·nutrition 갱신 */
function handleMealUpdate(updated: { items: MealItem[]; nutrition: MealNutrition; slot?: MealSlot; slotLabelKo?: string; eatenAtHHMM?: string }) {
  if (!meal.value) return
  meal.value = { 
    ...meal.value, 
    items: updated.items, 
    nutrition: updated.nutrition,
    ...(updated.slot && { slot: updated.slot }),
    ...(updated.slotLabelKo && { slotLabelKo: updated.slotLabelKo }),
    ...(updated.eatenAtHHMM && { eatenAtHHMM: updated.eatenAtHHMM })
  }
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

/**
 * 이 끼니 칼로리가 일일 목표의 몇 %인지. targetKcal 미설정 시 null.
 */
const goalPct = computed<number | null>(() => {
  const tgt = targetKcal.value
  const kcal = meal.value?.nutrition.kcal
  if (!tgt || !kcal) return null
  return Math.round((kcal / tgt) * 100)
})

/**
 * 탄단지 목표 그램. targetKcal + macro_*_pct 모두 있어야 산출(아니면 null).
 * 탄/단: 4 kcal/g, 지: 9 kcal/g.
 */
const goalMacroG = computed<{ carb: number; protein: number; fat: number } | null>(() => {
  const tkt = targetKcal.value
  const cp = macroCarbPct.value
  const pp = macroProteinPct.value
  const fp = macroFatPct.value
  if (!tkt || cp == null || pp == null || fp == null) return null
  return {
    carb: (tkt * cp) / 100 / 4,
    protein: (tkt * pp) / 100 / 4,
    fat: (tkt * fp) / 100 / 9,
  }
})

/** 진행바 너비 (0~100 clamp) */
function barWidth(actual: number | null, goal: number): string {
  if (!actual || !goal) return '0%'
  return `${Math.min(100, (actual / goal) * 100).toFixed(1)}%`
}
</script>

<template>
  <main class="w-full bg-[var(--color-bg)] px-5 pt-4 pb-8 md:mx-auto md:max-w-screen-xl md:px-8">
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

      <!-- 분석 완료(done) — 편집 모드 / 읽기 모드 -->
      <template v-if="meal && meal.status === 'done' && !loading">
        <!-- ① 편집 모드 -->
        <PhotoAnalysisEditV1
          v-if="editing"
          :meal="meal"
          :mealId="Number(id)"
          @update="handleMealUpdate"
          @done="editing = false"
        />

        <!-- ② 읽기 모드 -->
        <template v-else>
          <!-- 끼니 메타 (모바일 전용 — lg에서는 우 컬럼 헤딩으로 이동) -->
          <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)] lg:hidden">
            {{ meal.slotLabelKo }} · {{ meal.eatenAtHHMM }}
          </p>

          <!-- 등록 사진 썸네일 (모바일 전용 — lg에서는 좌 컬럼에 있음) -->
          <div
            v-if="meal.photoUrl"
            class="mt-3 aspect-video overflow-hidden rounded-[var(--radius-lg)] bg-[var(--color-bg-muted)] lg:hidden"
          >
            <img :src="meal.photoUrl" alt="등록한 사진" class="size-full object-cover" />
          </div>

          <!-- 웹 2-col: lg+ 에서 좌(사진·날짜) / 우(영양정보) 분리. 모바일은 단일 컬럼. -->
          <div class="mt-3 lg:mt-0 lg:grid lg:grid-cols-[minmax(0,1fr)_minmax(0,1.2fr)] lg:gap-6 lg:pt-2">

            <!-- 좌 컬럼: 등록 사진 + 날짜 (lg 전용) -->
            <div class="hidden lg:flex lg:flex-col lg:gap-3">
              <div class="aspect-square overflow-hidden rounded-[var(--radius-lg)] bg-[var(--color-bg-muted)]">
                <img
                  v-if="meal.photoUrl"
                  :src="meal.photoUrl"
                  alt="등록한 사진"
                  class="size-full object-cover"
                />
                <div
                  v-else
                  class="size-full flex items-center justify-center text-[color:var(--color-text-muted)] text-[length:var(--font-size-label)]"
                >
                  사진 없음
                </div>
              </div>
              <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
                {{ meal.slotLabelKo }} · {{ meal.eatenAtHHMM }}
              </p>
            </div>

            <!-- 우 컬럼(+ 모바일 전체): 영양 요약 + 음식 리스트 + 액션 -->
            <div class="flex flex-col gap-4">

              <!-- 식사유형 헤딩 (lg 전용) -->
              <h1 class="hidden lg:block text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
                {{ meal.slotLabelKo }}
              </h1>

              <!-- 총칼로리 hero 카드 -->
              <Card
                variant="brand-tint"
                radius="lg"
                class="p-5 text-center"
                aria-label="끼니 총 칼로리"
              >
                <p class="text-[length:var(--font-size-hero)] font-extrabold leading-f5-tight">
                  {{ fmt(meal.nutrition.kcal) }}
                  <span class="text-[length:var(--font-size-h1)] font-bold">kcal</span>
                </p>
                <p
                  v-if="goalPct !== null"
                  class="mt-1 text-[length:var(--font-size-label)] opacity-75"
                >
                  일일 목표의 {{ goalPct }}%
                </p>
              </Card>

              <!-- 탄단지 3-카드 (값 + 목표 대비 진행바) -->
              <div class="grid grid-cols-3 gap-2 md:gap-3" aria-label="탄단지 영양">
                <!-- 탄수화물 -->
                <Card class="p-3">
                  <p class="mb-1 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">탄수화물</p>
                  <p class="text-[length:var(--font-size-body)] font-extrabold text-[color:var(--color-text)]">
                    {{ fmt(meal.nutrition.carbG) }}g
                  </p>
                  <div
                    v-if="goalMacroG"
                    class="mt-2 h-1.5 overflow-hidden rounded-full bg-[var(--color-bg-muted)]"
                  >
                    <div
                      class="h-full rounded-full bg-[var(--color-brand)]"
                      :style="{ width: barWidth(meal.nutrition.carbG, goalMacroG.carb) }"
                    />
                  </div>
                </Card>
                <!-- 단백질 -->
                <Card class="p-3">
                  <p class="mb-1 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">단백질</p>
                  <p class="text-[length:var(--font-size-body)] font-extrabold text-[color:var(--color-text)]">
                    {{ fmt(meal.nutrition.proteinG) }}g
                  </p>
                  <div
                    v-if="goalMacroG"
                    class="mt-2 h-1.5 overflow-hidden rounded-full bg-[var(--color-bg-muted)]"
                  >
                    <div
                      class="h-full rounded-full bg-[var(--color-accent)]"
                      :style="{ width: barWidth(meal.nutrition.proteinG, goalMacroG.protein) }"
                    />
                  </div>
                </Card>
                <!-- 지방 -->
                <Card class="p-3">
                  <p class="mb-1 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">지방</p>
                  <p class="text-[length:var(--font-size-body)] font-extrabold text-[color:var(--color-text)]">
                    {{ fmt(meal.nutrition.fatG) }}g
                  </p>
                  <div
                    v-if="goalMacroG"
                    class="mt-2 h-1.5 overflow-hidden rounded-full bg-[var(--color-bg-muted)]"
                  >
                    <div
                      class="h-full rounded-full bg-[var(--color-text-muted)]"
                      :style="{ width: barWidth(meal.nutrition.fatG, goalMacroG.fat) }"
                    />
                  </div>
                </Card>
              </div>

              <!-- 음식 항목 리스트 -->
              <section aria-label="분석된 음식 목록">
                <h2
                  class="mb-2 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)]"
                >
                  분석된 음식
                </h2>
                <ul class="flex flex-col gap-2">
                  <li v-for="item in meal.items" :key="item.id">
                  <Card class="flex items-start justify-between p-3">
                    <div class="flex-1">
                      <div class="flex items-center gap-1.5">
                        <span
                          class="text-[length:var(--font-size-body)] font-medium text-[color:var(--color-text)]"
                        >
                          {{ item.name }}
                        </span>
                        <span
                          v-if="item.isAiEstimated"
                          class="rounded-[4px] bg-[var(--color-bg-muted)] px-1.5 py-0.5 text-[10px] text-[color:var(--color-text-soft)]"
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
                  </Card>
                  </li>
                </ul>
              </section>

              <!-- 액션 버튼 -->
              <div class="flex flex-col gap-3">
                <Button size="lg" variant="primary" @click="editing = true">
                  수정하기
                </Button>
                <Button size="lg" variant="secondary" @click="router.push('/home')">
                  홈으로
                </Button>
              </div>

            </div><!-- /우 컬럼 -->
          </div><!-- /2-col grid -->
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
</template>
