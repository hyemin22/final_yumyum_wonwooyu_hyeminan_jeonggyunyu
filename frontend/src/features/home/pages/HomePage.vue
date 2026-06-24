<script setup lang="ts">
/**
 * 홈 · 대시보드 (F5) — 프로토타입: AppF5 / WebF5
 * 라우트: /home
 *
 * 한 페이지에서 md 분기로 모바일/웹 두 레이아웃 모두 렌더.
 * 데이터는 useHome (실 API: GET /meals?date=오늘 + GET /me).
 * 준비중 영역(저녁 추천)은 mock 초기값 유지 + 배지 표시.
 * 최근 등록한 끼니: GET /me/photos?limit=7 실 배선. 주간 추이: GET /summaries/weekly(#43).
 */
import { useRouter } from 'vue-router'
import { Button, Card, Icon } from '@/shared/design-system'
import { useHome } from '@/features/home/composables/useHome'
import NutritionDonut from '@/features/home/components/NutritionDonut.vue'

const router = useRouter()

const {
  headerLabel,
  nowLabel,
  todayTotal,
  meals,
  recentMeals,
  recentLoading,
  recentError,
  dinnerSuggestion,
  dinnerSuggestionWeb,
  weeklyTrend,
  weeklyTrendLoading,
  weeklyTrendError,
  dailyInsight,
  insightLoading,
  insightError,
  reloadInsight,
  isLoading,
  error,
} = useHome()

// getDay() 0=일…6=토 → 한글 요일. 인덱스 의존 대신 날짜 문자열로 도출.
const KO_WEEKDAY = ['일', '월', '화', '수', '목', '금', '토']
function dayLabel(dateStr: string): string {
  return KO_WEEKDAY[new Date(dateStr).getDay()] ?? ''
}

/** 인라인 SVG 라인차트 포인트 계산 */
function chartPoints(days: typeof weeklyTrend.value) {
  if (!days.length) return ''
  const vals = days.map((d) => d.nutrition.kcal_total)
  const maxVal = Math.max(...vals, 1)
  const W = 280
  const H = 64
  const PAD = 8
  return vals
    .map((v, i) => {
      const x = days.length === 1 ? W / 2 : (i / (days.length - 1)) * W
      const y = PAD + (1 - v / maxVal) * (H - PAD * 2)
      return `${x.toFixed(1)},${y.toFixed(1)}`
    })
    .join(' ')
}

function macroPct(v: number, g: number) {
  if (g <= 0) return 0
  return Math.min(100, Math.round((v / g) * 100))
}
</script>

<template>
  <!-- ─────────────────────────── 모바일 ─────────────────────────── -->
  <div class="md:hidden bg-[var(--color-bg)]">
    <main class="px-5 pt-6">
      <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
        {{ headerLabel }}
      </p>
      <h1 class="mt-1 text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
        오늘의 식사 타임라인
      </h1>

      <!-- 일일 인사이트 배너 (#34) -->
      <section
        class="mt-4 rounded-[12px] border border-[var(--color-accent)] bg-[var(--color-accent-tint)] p-3"
      >
        <div class="mb-2 flex items-center gap-1.5">
          <span
            class="rounded-full bg-[var(--color-accent)] px-2 py-1 text-[10px] font-bold text-white"
          >
            ✨ AI 일일 인사이트
          </span>
        </div>
        <p class="text-[12px] leading-[1.5] text-[color:var(--color-text)]">
          {{
            insightLoading
              ? '오늘 식단을 분석하고 있어요.'
              : insightError
                ? 'AI 분석을 불러오지 못했어요.'
                : dailyInsight
          }}
        </p>
        <Button
          v-if="insightError"
          class="mt-2"
          variant="secondary"
          size="sm"
          @click="reloadInsight()"
        >
          분석 다시 시도
        </Button>
      </section>

      <Card variant="surface" radius="lg" class="mt-5 flex flex-col gap-4 p-5">
        <div class="flex items-center gap-5">
          <NutritionDonut
            :consumed="todayTotal.kcal"
            :goal="todayTotal.goalKcal"
            :size="104"
          />
          <ul class="flex flex-1 flex-col gap-3">
            <li v-for="m in todayTotal.macros" :key="m.key" class="flex flex-col gap-1">
              <div class="flex justify-between text-[length:var(--font-size-label)] font-semibold">
                <span class="text-[color:var(--color-text-soft)]">{{ m.label }}</span>
                <span class="text-[color:var(--color-text)]">{{ m.value }}/{{ m.goal }}</span>
              </div>
              <div class="h-1.5 overflow-hidden rounded-full bg-[var(--color-bg-muted)]">
                <div
                  class="h-full rounded-full bg-[var(--color-brand)]"
                  :style="{ width: macroPct(m.value, m.goal) + '%' }"
                />
              </div>
            </li>
          </ul>
        </div>
      </Card>

      <!-- 끼니 타임라인: 로딩·에러·빈 상태 분기 -->
      <div v-if="isLoading" class="mt-6 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
        불러오는 중...
      </div>

      <div v-else-if="error" class="mt-6 flex flex-col gap-2">
        <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
          끼니 정보를 불러오지 못했습니다.
        </p>
      </div>

      <div v-else-if="!meals.length" class="mt-6 flex flex-col gap-2">
        <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
          오늘 기록된 끼니가 없어요.
        </p>
        <RouterLink
          to="/capture"
          class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-accent-hover)] underline"
        >
          첫 끼니 기록하기 →
        </RouterLink>
      </div>

      <ol v-else class="mt-6 flex flex-col gap-4">
        <li v-for="meal in meals" :key="meal.id" class="flex gap-3">
          <div class="w-12 shrink-0 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
            {{ meal.eatenAtHHMM }}
          </div>
          <Card
            variant="surface"
            radius="md"
            interactive
            class="flex-1 p-3"
            @click="router.push('/meals/' + meal.id)"
          >
            <div class="flex items-start gap-3">
              <img
                v-if="meal.photoUrl"
                :src="meal.photoUrl"
                :alt="meal.slotLabelKo"
                class="size-12 shrink-0 rounded-[var(--radius-sm)] object-cover"
              />
              <div class="flex-1">
                <div class="flex items-baseline justify-between">
                  <span class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">
                    {{ meal.slotLabelKo }}
                    <span class="text-[color:var(--color-text-soft)]"> · {{ meal.nutrition.kcal ?? 0 }}kcal</span>
                  </span>
                </div>
                <p
                  v-if="meal.foodNames.length"
                  class="mt-0.5 truncate text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
                >
                  {{ [...new Set(meal.foodNames)].join(', ') }}
                </p>
                <div class="mt-1 flex gap-3 text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
                  <span>탄 {{ meal.nutrition.carbG ?? 0 }}<span class="text-[color:var(--color-text-muted)]">g</span></span>
                  <span>단 {{ meal.nutrition.proteinG ?? 0 }}<span class="text-[color:var(--color-text-muted)]">g</span></span>
                  <span>지 {{ meal.nutrition.fatG ?? 0 }}<span class="text-[color:var(--color-text-muted)]">g</span></span>
                </div>
              </div>
            </div>
          </Card>
        </li>

        <li class="flex gap-3">
          <div class="w-12 shrink-0 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-accent-hover)]">
            {{ nowLabel }}
          </div>
          <div class="flex-1 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-accent-hover)]">
            지금
          </div>
        </li>

        <li>
          <Card variant="accent-tint" radius="lg" class="flex flex-col gap-3 p-4">
            <div class="flex items-center justify-between">
              <span class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">
                저녁 · 미기록
              </span>
              <button
                type="button"
                class="rounded-full bg-[var(--color-accent)] px-3 py-1 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-on-accent)]"
                @click="router.push('/capture')"
              >
                <Icon name="plus" /> 기록
              </button>
            </div>
            <div class="flex items-center gap-2">
              <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
                AI 추천 저녁 메뉴
              </p>
              <span class="rounded-full bg-[var(--color-bg-muted)] px-2 py-0.5 text-xs font-semibold text-[color:var(--color-text-muted)]">
                준비중
              </span>
            </div>
            <Card variant="surface" radius="md" class="flex items-center gap-3 p-3">
              <div class="flex-1">
                <p class="text-[length:var(--font-size-body)] font-semibold text-[color:var(--color-text)]">
                  {{ dinnerSuggestion.name }}
                </p>
                <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
                  {{ dinnerSuggestion.meta }}
                </p>
              </div>
              <span aria-hidden="true" class="text-[color:var(--color-brand-deep)]">▶</span>
            </Card>
          </Card>
        </li>
      </ol>

      <!-- 이번 주 추이 (모바일) -->
      <section class="mt-5">
        <p class="mb-3 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
          이번 주 추이
        </p>
        <Card variant="surface" radius="lg" class="p-4">
          <div v-if="weeklyTrendLoading" class="h-16 animate-pulse rounded-[var(--radius-md)] bg-[var(--color-bg-muted)]" />
          <p
            v-else-if="weeklyTrendError"
            class="py-4 text-center text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
          >
            추이를 불러오지 못했습니다.
          </p>
          <p
            v-else-if="!weeklyTrend.length"
            class="py-4 text-center text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
          >
            아직 기록이 없어요.
          </p>
          <div v-else>
            <svg
              viewBox="0 0 280 64"
              class="w-full overflow-visible"
              aria-label="이번 주 일별 칼로리 추이"
              role="img"
            >
              <line x1="0" y1="32" x2="280" y2="32" stroke="var(--color-border)" stroke-width="1" />
              <polyline
                :points="chartPoints(weeklyTrend)"
                fill="none"
                stroke="var(--color-brand)"
                stroke-width="2"
                stroke-linejoin="round"
                stroke-linecap="round"
              />
              <circle
                v-for="(d, i) in weeklyTrend"
                :key="d.date"
                :cx="(weeklyTrend.length === 1 ? 140 : (i / (weeklyTrend.length - 1)) * 280).toFixed(1)"
                :cy="(8 + (1 - d.nutrition.kcal_total / Math.max(...weeklyTrend.map(x => x.nutrition.kcal_total), 1)) * 48).toFixed(1)"
                r="3"
                fill="var(--color-brand)"
              />
            </svg>
            <div class="mt-1 grid grid-cols-7 text-center text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
              <span v-for="d in weeklyTrend" :key="d.date">{{ dayLabel(d.date) }}</span>
            </div>
          </div>
        </Card>
      </section>

      <!-- 최근 등록한 끼니 (모바일) -->
      <section class="mt-5 pb-[calc(var(--tabbar-height)+max(var(--safe-area-bottom),1rem))]">
        <header class="mb-3 flex items-center justify-between">
          <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
            최근 등록한 끼니 <span class="text-[color:var(--color-text-muted)]">최근 7끼</span>
          </p>
          <button
            type="button"
            class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-brand-deep)] hover:underline"
            @click="router.push({ name: 'me-photos' })"
          >
            전체 기록 →
          </button>
        </header>
        <div v-if="recentLoading" class="grid grid-cols-3 gap-2">
          <div
            v-for="n in 6"
            :key="n"
            class="aspect-[4/5] animate-pulse rounded-[var(--radius-md)] bg-[var(--color-bg-muted)]"
          />
        </div>
        <Card v-else-if="recentError" variant="muted" radius="md" class="px-4 py-5 text-center">
          <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
            끼니를 불러오지 못했어요.
          </p>
        </Card>
        <Card
          v-else-if="recentMeals.length === 0"
          variant="muted"
          radius="md"
          class="flex flex-col items-center gap-2 px-4 py-6 text-center"
        >
          <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)]">
            아직 등록한 끼니가 없어요
          </p>
          <button
            type="button"
            class="mt-1 rounded-full bg-[var(--color-accent)] px-3 py-1 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-on-accent)]"
            @click="router.push('/capture')"
          >
            <Icon name="plus" /> 끼니 기록하기
          </button>
        </Card>
        <div v-else class="grid grid-cols-3 gap-2">
          <Card
            v-for="meal in recentMeals"
            :key="meal.id"
            as="article"
            variant="surface"
            radius="md"
            interactive
            class="flex flex-col overflow-hidden"
            @click="router.push('/meals/' + meal.id)"
          >
            <div class="relative aspect-square w-full bg-[var(--color-bg-muted)]">
              <img
                v-if="meal.photoUrl"
                :src="meal.photoUrl"
                :alt="`${meal.slotLabelKo} 사진`"
                loading="lazy"
                class="h-full w-full object-cover"
              />
              <span
                class="absolute left-1 top-1 rounded-full bg-black/55 px-1.5 py-0.5 text-[10px] font-semibold text-white"
              >
                {{ meal.slotLabelKo }}
              </span>
            </div>
            <div class="flex flex-col gap-0.5 px-2 py-1.5">
              <span class="text-[length:var(--font-size-caption)] font-extrabold text-[color:var(--color-brand-deep)]">
                {{ meal.kcal != null ? `${meal.kcal} kcal` : '—' }}
              </span>
              <span class="text-[10px] text-[color:var(--color-text-muted)]">
                {{ meal.dateLabel }}
              </span>
            </div>
          </Card>
        </div>
      </section>
    </main>
  </div>

  <!-- ─────────────────────────── 웹 ─────────────────────────── -->
  <div class="hidden md:block bg-[var(--color-bg)]">
    <main class="px-8 py-8">
      <div class="mx-auto flex max-w-screen-xl flex-col gap-6">
        <section class="flex flex-col gap-1">
          <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
            {{ headerLabel }}
          </p>
          <h1 class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
            오늘의 기록
          </h1>
        </section>

        <!-- 일일 인사이트 배너 (#34) -->
        <section
          class="rounded-[12px] border border-[var(--color-accent)] bg-[var(--color-accent-tint)] p-4"
        >
          <div class="mb-2 flex items-center gap-1.5">
            <span
              class="rounded-full bg-[var(--color-accent)] px-2 py-1 text-[10px] font-bold text-white"
            >
              ✨ AI 일일 인사이트
            </span>
          </div>
          <p class="text-[13px] leading-[1.5] text-[color:var(--color-text)]">
            {{
              insightLoading
                ? '오늘 식단을 분석하고 있어요.'
                : insightError
                  ? 'AI 분석을 불러오지 못했어요.'
                  : dailyInsight
            }}
          </p>
          <Button
            v-if="insightError"
            class="mt-2"
            variant="secondary"
            size="sm"
            @click="reloadInsight()"
          >
            분석 다시 시도
          </Button>
        </section>

        <section class="grid grid-cols-[minmax(0,1fr)_minmax(0,1.2fr)] gap-6">
          <!-- 오늘 합계 + 추세 -->
          <div class="flex flex-col gap-5">
            <Card variant="surface" radius="lg" class="flex flex-col gap-4 p-6">
              <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
                오늘 합계
              </p>
              <div class="flex items-center gap-5">
                <NutritionDonut
                  :consumed="todayTotal.kcal"
                  :goal="todayTotal.goalKcal"
                  :size="120"
                />
                <ul class="flex flex-1 flex-col gap-3">
                  <li v-for="m in todayTotal.macros" :key="m.key" class="flex flex-col gap-1">
                    <div class="flex justify-between text-[length:var(--font-size-label)] font-semibold">
                      <span class="text-[color:var(--color-text-soft)]">{{ m.label }}</span>
                      <span class="text-[color:var(--color-text)]">{{ m.value }}/{{ m.goal }}</span>
                    </div>
                    <div class="h-1.5 overflow-hidden rounded-full bg-[var(--color-bg-muted)]">
                      <div
                        class="h-full rounded-full bg-[var(--color-brand)]"
                        :style="{ width: macroPct(m.value, m.goal) + '%' }"
                      />
                    </div>
                  </li>
                </ul>
              </div>
            </Card>

            <!-- 이번 주 칼로리 추이 — 실 API 배선 -->
            <Card variant="surface" radius="lg" class="flex flex-col gap-4 p-6">
              <header class="flex items-center justify-between">
                <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
                  이번 주 추이
                </p>
              </header>

              <!-- 로딩 -->
              <div v-if="weeklyTrendLoading" class="h-24 animate-pulse rounded-[var(--radius-md)] bg-[var(--color-bg-muted)]" />

              <!-- 에러 -->
              <p
                v-else-if="weeklyTrendError"
                class="py-6 text-center text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
              >
                추이를 불러오지 못했습니다.
              </p>

              <!-- 데이터 없음 -->
              <p
                v-else-if="!weeklyTrend.length"
                class="py-6 text-center text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
              >
                아직 기록이 없어요.
              </p>

              <!-- 라인차트 -->
              <div v-else>
                <svg
                  viewBox="0 0 280 80"
                  class="w-full overflow-visible"
                  aria-label="이번 주 일별 칼로리 추이"
                  role="img"
                >
                  <!-- 그리드 라인(선택) -->
                  <line x1="0" y1="40" x2="280" y2="40" stroke="var(--color-border)" stroke-width="1" />
                  <!-- 라인 -->
                  <polyline
                    :points="chartPoints(weeklyTrend)"
                    fill="none"
                    stroke="var(--color-brand)"
                    stroke-width="2"
                    stroke-linejoin="round"
                    stroke-linecap="round"
                  />
                  <!-- 데이터 포인트 -->
                  <circle
                    v-for="(d, i) in weeklyTrend"
                    :key="d.date"
                    :cx="(weeklyTrend.length === 1 ? 140 : (i / (weeklyTrend.length - 1)) * 280).toFixed(1)"
                    :cy="(8 + (1 - d.nutrition.kcal_total / Math.max(...weeklyTrend.map(x => x.nutrition.kcal_total), 1)) * 48).toFixed(1)"
                    r="3"
                    fill="var(--color-brand)"
                  />
                </svg>
                <!-- 요일 레이블 -->
                <div class="mt-1 grid grid-cols-7 text-center text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
                  <span v-for="d in weeklyTrend" :key="d.date">{{ dayLabel(d.date) }}</span>
                </div>
              </div>
            </Card>
          </div>

          <!-- 식사 타임라인 -->
          <Card variant="surface" radius="lg" class="flex flex-col gap-4 p-6">
            <header class="flex items-baseline justify-between">
              <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
                식사 타임라인
              </p>
              <span class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)]">
                {{ meals.length }} / 3 끼
              </span>
            </header>

            <!-- 로딩 -->
            <div v-if="isLoading" class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
              불러오는 중...
            </div>

            <!-- 에러 -->
            <div v-else-if="error" class="flex flex-col gap-2">
              <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
                끼니 정보를 불러오지 못했습니다.
              </p>
            </div>

            <!-- 빈 상태 -->
            <div v-else-if="!meals.length" class="flex flex-col gap-2">
              <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
                오늘 기록된 끼니가 없어요.
              </p>
              <RouterLink
                to="/capture"
                class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-accent-hover)] underline"
              >
                첫 끼니 기록하기 →
              </RouterLink>
            </div>

            <!-- 정상 -->
            <ol v-else class="flex flex-col gap-4">
              <li v-for="meal in meals" :key="meal.id" class="flex gap-4">
                <div class="w-14 shrink-0 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
                  {{ meal.eatenAtHHMM }}
                </div>
                <Card
                  variant="muted"
                  radius="md"
                  interactive
                  class="flex-1 p-3"
                  @click="router.push('/meals/' + meal.id)"
                >
                  <div class="flex items-start gap-3">
                    <img
                      v-if="meal.photoUrl"
                      :src="meal.photoUrl"
                      :alt="meal.slotLabelKo"
                      class="size-12 shrink-0 rounded-[var(--radius-sm)] object-cover"
                    />
                    <div class="flex-1">
                      <div class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-soft)]">
                        {{ meal.slotLabelKo }}
                      </div>
                      <p
                        v-if="meal.foodNames.length"
                        class="mt-0.5 truncate text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
                      >
                        {{ [...new Set(meal.foodNames)].join(', ') }}
                      </p>
                      <div class="mt-1 flex items-baseline justify-between">
                        <span class="text-[length:var(--font-size-body)] font-semibold text-[color:var(--color-text)]">
                          {{ meal.nutrition.kcal ?? 0 }} kcal
                        </span>
                      </div>
                      <div class="mt-1 flex gap-3 text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
                        <span>탄 {{ meal.nutrition.carbG ?? 0 }}<span class="text-[color:var(--color-text-muted)]">g</span></span>
                        <span>단 {{ meal.nutrition.proteinG ?? 0 }}<span class="text-[color:var(--color-text-muted)]">g</span></span>
                        <span>지 {{ meal.nutrition.fatG ?? 0 }}<span class="text-[color:var(--color-text-muted)]">g</span></span>
                      </div>
                    </div>
                  </div>
                </Card>
              </li>
              <li class="flex gap-4">
                <div class="w-14 shrink-0 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-accent-hover)]">
                  {{ nowLabel }}
                </div>
                <div class="flex-1 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-accent-hover)]">
                  지금
                </div>
              </li>

              <li>
                <Card variant="accent-tint" radius="md" class="flex flex-col gap-3 p-4">
                  <div class="flex items-center justify-between">
                    <span class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">
                      저녁 · 미기록
                    </span>
                    <button
                      type="button"
                      class="rounded-full bg-[var(--color-accent)] px-3 py-1 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-on-accent)]"
                      @click="router.push('/capture')"
                    >
                      <Icon name="plus" /> 기록하기
                    </button>
                  </div>
                  <div class="flex flex-col gap-2">
                    <div class="flex items-center gap-2">
                      <p class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-brand-deep)]">
                        ✦ AI 추천
                      </p>
                      <span class="rounded-full bg-[var(--color-bg-muted)] px-2 py-0.5 text-xs font-semibold text-[color:var(--color-text-muted)]">
                        준비중
                      </span>
                    </div>
                    <div class="grid grid-cols-2 gap-2">
                      <Card
                        v-for="(s, i) in dinnerSuggestionWeb"
                        :key="i"
                        variant="surface"
                        radius="md"
                        interactive
                        class="p-3"
                      >
                        <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)]">
                          {{ s.name }}
                        </p>
                        <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
                          {{ s.meta }}
                        </p>
                      </Card>
                    </div>
                  </div>
                </Card>
              </li>
            </ol>
          </Card>
        </section>

        <!-- 최근 등록한 끼니 — GET /me/photos?limit=7 실 배선 -->
        <section class="flex flex-col gap-3">
          <header class="flex items-center justify-between">
            <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
              최근 등록한 끼니 <span class="text-[color:var(--color-text-muted)]">최근 7끼</span>
            </p>
            <button
              type="button"
              class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-brand-deep)] hover:underline"
              @click="router.push({ name: 'me-photos' })"
            >
              전체 기록 →
            </button>
          </header>

          <!-- 로딩 -->
          <div v-if="recentLoading" class="grid grid-cols-4 gap-3 lg:grid-cols-7">
            <div
              v-for="n in 7"
              :key="n"
              class="aspect-[4/5] animate-pulse rounded-[var(--radius-md)] bg-[var(--color-bg-muted)]"
            />
          </div>

          <!-- 불러오기 실패 -->
          <Card v-else-if="recentError" variant="muted" radius="md" class="px-4 py-5 text-center">
            <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
              끼니를 불러오지 못했어요. 잠시 후 다시 시도해 주세요.
            </p>
          </Card>

          <!-- 빈 상태 -->
          <Card
            v-else-if="recentMeals.length === 0"
            variant="muted"
            radius="md"
            class="flex flex-col items-center gap-2 px-4 py-7 text-center"
          >
            <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)]">
              아직 등록한 끼니가 없어요
            </p>
            <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
              첫 끼니를 기록하면 여기에 모아 보여드려요.
            </p>
            <button
              type="button"
              class="mt-1 rounded-full bg-[var(--color-accent)] px-3 py-1 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-on-accent)]"
              @click="router.push('/capture')"
            >
              <Icon name="plus" /> 끼니 기록하기
            </button>
          </Card>

          <!-- 목록 -->
          <div v-else class="grid grid-cols-4 gap-3 lg:grid-cols-7">
            <Card
              v-for="meal in recentMeals"
              :key="meal.id"
              as="article"
              variant="surface"
              radius="md"
              interactive
              class="flex flex-col overflow-hidden"
              @click="router.push('/meals/' + meal.id)"
            >
              <div class="relative aspect-square w-full bg-[var(--color-bg-muted)]">
                <img
                  v-if="meal.photoUrl"
                  :src="meal.photoUrl"
                  :alt="`${meal.slotLabelKo} 사진`"
                  loading="lazy"
                  class="h-full w-full object-cover"
                />
                <span
                  class="absolute left-1.5 top-1.5 rounded-full bg-black/55 px-2 py-0.5 text-xs font-semibold text-white"
                >
                  {{ meal.slotLabelKo }}
                </span>
              </div>
              <div class="flex flex-col gap-0.5 px-2.5 py-2">
                <span class="text-[length:var(--font-size-label)] font-extrabold text-[color:var(--color-brand-deep)]">
                  {{ meal.kcal != null ? `${meal.kcal} kcal` : '—' }}
                </span>
                <span class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
                  {{ meal.dateLabel }}{{ meal.timeLabel ? ` · ${meal.timeLabel}` : '' }}
                </span>
              </div>
            </Card>
          </div>
        </section>
      </div>
    </main>
  </div>
</template>
