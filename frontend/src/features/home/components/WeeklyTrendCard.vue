<script setup lang="ts">
import { computed } from 'vue'
import { Card } from '@/shared/design-system'
import type { WeeklyDay } from '@/features/home/api'

const LABELS = {
  title: '\uC774\uBC88 \uC8FC \uCD94\uC774',
  kcalRate: '\uCE7C\uB85C\uB9AC \uB2EC\uC131\uB960',
  balance: '\uC601\uC591 \uADE0\uD615 \uC810\uC218',
  loadError: '\uCD94\uC774\uB97C \uBD88\uB7EC\uC624\uC9C0 \uBABB\uD588\uC2B5\uB2C8\uB2E4.',
  empty: '\uC544\uC9C1 \uAE30\uB85D\uC774 \uC5C6\uC2B5\uB2C8\uB2E4.',
  pointSuffix: '\uC810',
} as const

const CHART_WIDTH = 280
const CHART_HEIGHT = 96
const X_PAD = 12
const Y_GUIDES = [100, 75, 50, 25, 0]

const props = defineProps<{
  days: WeeklyDay[]
  weekScore: number | null
  weekKcalTotal: number
  today: Date
  goalKcal: number
  loading: boolean
  error: boolean
}>()

const KO_WEEKDAY = ['\uC77C', '\uC6D4', '\uD654', '\uC218', '\uBAA9', '\uAE08', '\uD1A0']

function dayLabel(dateStr: string): string {
  return KO_WEEKDAY[new Date(dateStr).getDay()] ?? ''
}

const pastWeekDays = computed(() =>
  props.days.filter((d) => {
    const parts = d.date.split('-').map(Number)
    const [y, m, day] = [parts[0] ?? 0, parts[1] ?? 1, parts[2] ?? 1]
    const t = props.today
    return new Date(y, m - 1, day) <= new Date(t.getFullYear(), t.getMonth(), t.getDate())
  }),
)

function kcalPct(d: WeeklyDay): number {
  return props.goalKcal > 0 ? (d.nutrition.kcal_total / props.goalKcal) * 100 : 0
}

function balanceScore(d: WeeklyDay): number {
  return d.balance_score ?? 0
}

function polyPoints(
  days: WeeklyDay[],
  valueOf: (d: WeeklyDay) => number,
  width: number,
  height: number,
): string {
  if (!days.length) return ''
  const total = props.days.length || 7
  const slotWidth = total > 0 ? (width - X_PAD * 2) / total : 0
  return days
    .map((d) => {
      const idx = props.days.indexOf(d)
      const x =
        total === 1
          ? width / 2
          : X_PAD + slotWidth * idx + slotWidth / 2
      const y = height - Math.min((valueOf(d) / 100) * height, height)
      return `${x.toFixed(1)},${y.toFixed(1)}`
    })
    .join(' ')
}

function dotX(d: WeeklyDay, width: number): number {
  const total = props.days.length || 7
  const idx = props.days.indexOf(d)
  const slotWidth = total > 0 ? (width - X_PAD * 2) / total : 0
  return total === 1 ? width / 2 : X_PAD + slotWidth * idx + slotWidth / 2
}

function dotY(val: number, height: number): number {
  return height - Math.min((val / 100) * height, height)
}

const weekScoreDisplay = computed(() =>
  props.weekScore !== null ? Math.round(props.weekScore) : null,
)

const kcalRate = computed(() => {
  const daysCount = Math.max(pastWeekDays.value.length, 1)
  if (props.goalKcal <= 0) return 0
  return Math.round((props.weekKcalTotal / (props.goalKcal * daysCount)) * 100)
})
</script>

<template>
  <Card
    variant="surface"
    radius="lg"
    class="overflow-hidden border-[#e7ebdf] bg-white shadow-[0_24px_40px_rgba(53,71,31,0.08)]"
  >
    <div class="flex flex-col gap-4 p-5 md:p-6">
      <div class="flex items-center justify-between gap-3">
        <span class="inline-flex rounded-full bg-[#78c22b] px-3 py-1.5 text-[13px] font-bold text-white">
          {{ LABELS.title }}
        </span>
        <div class="flex items-center gap-3 text-[11px] font-medium text-[#9aa78f]">
          <span class="inline-flex items-center gap-1">
            <span class="h-0.5 w-3 rounded-full bg-[#ff8a1f]" /> {{ LABELS.kcalRate }}
          </span>
          <span class="inline-flex items-center gap-1">
            <span class="h-0.5 w-3 rounded-full bg-[#78c22b]" /> {{ LABELS.balance }}
          </span>
        </div>
      </div>

      <div v-if="loading" class="h-20 animate-pulse rounded-[24px] bg-[#f4f6ed]" />

      <p
        v-else-if="error"
        class="py-4 text-center text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
      >
        {{ LABELS.loadError }}
      </p>

      <p
        v-else-if="!days.length"
        class="py-4 text-center text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
      >
        {{ LABELS.empty }}
      </p>

      <div v-else class="flex flex-col gap-4">
        <div class="grid grid-cols-2 gap-4 rounded-[24px] bg-[#fbfcf7] p-4">
          <div class="border-r border-[#e8eddd] pr-4">
            <p class="text-[14px] font-bold text-[#4f612c]">{{ LABELS.kcalRate }}</p>
            <div class="mt-2 flex items-end gap-2">
              <span class="text-[20px] font-extrabold text-[#202d17] md:text-[28px]">
                {{ kcalRate }}%
              </span>
            </div>
          </div>
          <div class="pl-1">
            <p class="text-[14px] font-bold text-[#4f612c]">{{ LABELS.balance }}</p>
            <div class="mt-2 flex items-end gap-2">
              <span class="text-[20px] font-extrabold text-[#202d17] md:text-[28px]">
                {{ (weekScoreDisplay ?? 0) + LABELS.pointSuffix }}
              </span>
            </div>
          </div>
        </div>

        <div class="grid grid-cols-[30px_minmax(0,1fr)] gap-3 rounded-[24px] bg-[#fbfcf7] px-3 py-3">
          <div class="flex flex-col justify-between pb-5 pt-1 text-right text-[10px] font-medium text-[#bac4ad]">
            <span v-for="guide in Y_GUIDES" :key="guide">
              {{ guide }}
            </span>
          </div>

          <div class="min-w-0">
            <svg
              :viewBox="`0 0 ${CHART_WIDTH} ${CHART_HEIGHT}`"
              class="w-full overflow-visible"
              :aria-label="LABELS.title"
              role="img"
            >
              <g v-for="guide in Y_GUIDES" :key="guide">
                <line
                  :x1="X_PAD"
                  :y1="dotY(guide, CHART_HEIGHT).toFixed(1)"
                  :x2="CHART_WIDTH - X_PAD"
                  :y2="dotY(guide, CHART_HEIGHT).toFixed(1)"
                  stroke="#e2e7d7"
                  stroke-width="1"
                />
              </g>
              <polyline
                v-if="pastWeekDays.length"
                :points="polyPoints(pastWeekDays, kcalPct, CHART_WIDTH, CHART_HEIGHT)"
                fill="none"
                stroke="#ff8a1f"
                stroke-width="2.5"
                stroke-linecap="round"
                stroke-linejoin="round"
              />
              <polyline
                v-if="pastWeekDays.length"
                :points="polyPoints(pastWeekDays, balanceScore, CHART_WIDTH, CHART_HEIGHT)"
                fill="none"
                stroke="#78c22b"
                stroke-width="2.5"
                stroke-linecap="round"
                stroke-linejoin="round"
              />
              <circle
                v-for="d in pastWeekDays"
                :key="'k' + d.date"
                :cx="dotX(d, CHART_WIDTH).toFixed(1)"
                :cy="dotY(kcalPct(d), CHART_HEIGHT).toFixed(1)"
                r="3.5"
                fill="#ff8a1f"
              />
              <circle
                v-for="d in pastWeekDays"
                :key="'b' + d.date"
                :cx="dotX(d, CHART_WIDTH).toFixed(1)"
                :cy="dotY(balanceScore(d), CHART_HEIGHT).toFixed(1)"
                r="3.5"
                fill="#78c22b"
              />
            </svg>

            <div class="mt-2 grid grid-cols-7 px-[12px] text-center">
              <div
                v-for="d in days"
                :key="d.date"
                class="flex justify-center"
              >
                <span class="text-[12px] text-[#a1ad95]">
                  {{ dayLabel(d.date) }}
                </span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </Card>
</template>
