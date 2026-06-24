<script setup lang="ts">
/**
 * 이번 주 추이 카드.
 * - 이번 주 평균 영양 균형 점수 헤드라인 (정확 숫자)
 * - 칼로리 달성률 + 영양 균형 점수 2계열 SVG 라인차트
 * - 요일별 정확 점수(균형/칼로리달성률) 항상 노출 (hover 불필요)
 */
import { computed } from 'vue'
import { Card } from '@/shared/design-system'
import SectionHeader from './SectionHeader.vue'
import type { WeeklyDay } from '@/features/home/api'

const props = defineProps<{
  days: WeeklyDay[]
  weekScore: number | null
  weekKcalTotal: number
  today: Date
  goalKcal: number
  loading: boolean
  error: boolean
}>()

const KO_WEEKDAY = ['일', '월', '화', '수', '목', '금', '토']
function dayLabel(dateStr: string): string {
  return KO_WEEKDAY[new Date(dateStr).getDay()] ?? ''
}

// 오늘 이전(포함)인 날짜만
const pastWeekDays = computed(() =>
  props.days.filter(d => {
    const parts = d.date.split('-').map(Number)
    const [y, m, day] = [parts[0] ?? 0, parts[1] ?? 1, parts[2] ?? 1]
    const t = props.today
    return new Date(y, m - 1, day) <= new Date(t.getFullYear(), t.getMonth(), t.getDate())
  })
)

function kcalPct(d: WeeklyDay): number {
  return props.goalKcal > 0 ? (d.nutrition.kcal_total / props.goalKcal) * 100 : 0
}

function balanceScore(d: WeeklyDay): number {
  return d.balance_score ?? 0
}

// viewBox W=280, H=72
function polyPoints(
  days: WeeklyDay[],
  valueOf: (d: WeeklyDay) => number,
  W: number,
  H: number,
): string {
  if (!days.length) return ''
  const total = props.days.length || 7
  return days
    .map(d => {
      const idx = props.days.indexOf(d)
      const x = total === 1 ? W / 2 : (idx / (total - 1)) * W
      const y = H - Math.min((valueOf(d) / 100) * H, H)
      return `${x.toFixed(1)},${y.toFixed(1)}`
    })
    .join(' ')
}

function dotX(d: WeeklyDay, W: number): number {
  const total = props.days.length || 7
  const idx = props.days.indexOf(d)
  return total === 1 ? W / 2 : (idx / (total - 1)) * W
}

function dotY(val: number, H: number): number {
  return H - Math.min((val / 100) * H, H)
}

const weekScoreDisplay = computed(() =>
  props.weekScore !== null ? Math.round(props.weekScore) : null
)
</script>

<template>
  <Card variant="surface" radius="lg" class="flex flex-col gap-4 p-5 md:p-6">
    <SectionHeader label="이번 주 추이" />

    <!-- 로딩 -->
    <div v-if="loading" class="h-20 animate-pulse rounded-[var(--radius-md)] bg-[var(--color-bg-muted)]" />

    <!-- 에러 -->
    <p
      v-else-if="error"
      class="py-4 text-center text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
    >
      추이를 불러오지 못했습니다.
    </p>

    <!-- 데이터 없음 -->
    <p
      v-else-if="!days.length"
      class="py-4 text-center text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
    >
      아직 기록이 없어요.
    </p>

    <!-- 정상 -->
    <div v-else class="flex flex-col gap-3">
      <!-- 이번 주 영양 균형 점수 헤드라인 -->
      <div
        v-if="weekScoreDisplay !== null"
        class="flex items-baseline gap-2"
      >
        <span
          class="text-[length:var(--font-size-display)] font-extrabold leading-none text-[color:var(--color-brand-deep)]"
        >
          {{ weekScoreDisplay }}
        </span>
        <span class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
          / 100 점 — 이번 주 영양 균형
        </span>
      </div>

      <!-- 범례 -->
      <div class="flex gap-4 text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
        <span class="flex items-center gap-1.5">
          <span class="inline-block h-2 w-5 rounded-full bg-[var(--color-accent)]" />칼로리 달성률
        </span>
        <span class="flex items-center gap-1.5">
          <span class="inline-block h-2 w-5 rounded-full bg-[var(--color-brand-deep)]" />영양 균형 점수
        </span>
      </div>

      <!-- 2계열 라인차트 -->
      <svg
        viewBox="0 0 280 72"
        class="w-full overflow-visible"
        aria-label="이번 주 칼로리 달성률 및 영양 균형 점수 추이"
        role="img"
      >
        <line x1="0" y1="36" x2="280" y2="36" stroke="var(--color-border)" stroke-width="1" />
        <!-- 칼로리 달성률 라인 -->
        <polyline
          v-if="pastWeekDays.length"
          :points="polyPoints(pastWeekDays, kcalPct, 280, 72)"
          fill="none"
          stroke="var(--color-accent)"
          stroke-width="2"
          stroke-linecap="round"
          stroke-linejoin="round"
        />
        <!-- 영양 균형 점수 라인 -->
        <polyline
          v-if="pastWeekDays.length"
          :points="polyPoints(pastWeekDays, balanceScore, 280, 72)"
          fill="none"
          stroke="var(--color-brand-deep)"
          stroke-width="2"
          stroke-linecap="round"
          stroke-linejoin="round"
        />
        <!-- 과거 점 (칼로리 달성률) -->
        <circle
          v-for="d in pastWeekDays"
          :key="'k' + d.date"
          :cx="dotX(d, 280).toFixed(1)"
          :cy="dotY(kcalPct(d), 72).toFixed(1)"
          r="3"
          fill="var(--color-accent)"
        />
        <!-- 과거 점 (영양 균형 점수) -->
        <circle
          v-for="d in pastWeekDays"
          :key="'b' + d.date"
          :cx="dotX(d, 280).toFixed(1)"
          :cy="dotY(balanceScore(d), 72).toFixed(1)"
          r="3"
          fill="var(--color-brand-deep)"
        />
      </svg>

      <!-- 요일 레이블 + 요일별 정확 점수 (균형 점수) -->
      <div class="grid grid-cols-7 text-center">
        <div
          v-for="d in days"
          :key="d.date"
          class="flex flex-col gap-0.5"
        >
          <span class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
            {{ dayLabel(d.date) }}
          </span>
          <!-- 점수: 기록 있는 날만, 과거 날짜만 -->
          <span
            v-if="pastWeekDays.includes(d) && d.balance_score !== null"
            class="text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-brand-deep)]"
          >
            {{ Math.round(d.balance_score) }}
          </span>
          <span
            v-else
            class="text-[length:var(--font-size-caption)] text-[color:var(--color-border)]"
          >
            —
          </span>
        </div>
      </div>
    </div>
  </Card>
</template>
