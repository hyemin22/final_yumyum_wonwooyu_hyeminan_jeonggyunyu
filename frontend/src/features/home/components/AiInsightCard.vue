<script setup lang="ts">
/**
 * AI 영양 분석 카드 — 일일 인사이트 전용 컴포넌트.
 *
 * MealTimeline에서 분리된 역할: "AI가 오늘 식단을 분석해줬다"는 사실을 명시적으로 전달.
 * 시각 신호: 브랜드 딥 컬러 sparkle-fill 아바타 + 'AI 영양 분석' 라벨 + 생성 시각 + 분석중 시머.
 *
 * 상태:
 *   loaded   — 인사이트 본문 + 생성 시각
 *   error    — "분석을 불러오지 못했어요." + "다시 분석" 버튼
 *   analyzing — sparkle 펄스 + 시머 스켈레톤 (loading 중 + 초기 null 포함)
 */
import { computed } from 'vue'
import { Card, Icon } from '@/shared/design-system'

const props = defineProps<{
  insight: string | null
  loading: boolean
  error: boolean
  generatedAt: string | null
}>()

const emit = defineEmits<{
  (e: 'reload'): void
}>()

/**
 * 생성 시각 포맷.
 * 오늘이면 "오늘 HH:MM 분석", 아니면 "M월 D일 HH:MM 분석".
 * 파싱 실패(NaN) 시 null → 라벨만 표시.
 */
const formattedTime = computed((): string | null => {
  if (!props.generatedAt) return null
  const d = new Date(props.generatedAt)
  if (isNaN(d.getTime())) return null
  const now = new Date()
  const hh = String(d.getHours()).padStart(2, '0')
  const mm = String(d.getMinutes()).padStart(2, '0')
  const isToday =
    d.getFullYear() === now.getFullYear() &&
    d.getMonth() === now.getMonth() &&
    d.getDate() === now.getDate()
  return isToday
    ? `오늘 ${hh}:${mm} 분석`
    : `${d.getMonth() + 1}월 ${d.getDate()}일 ${hh}:${mm} 분석`
})
</script>

<template>
  <Card variant="brand-tint" radius="lg" class="flex items-start gap-4 p-5 md:p-6">
    <!-- AI 아바타 — brand-deep 라운드 스퀘어 + sparkle-fill 아이콘 -->
    <div
      class="flex shrink-0 items-center justify-center size-10 rounded-[var(--radius-md)] bg-[var(--color-brand-deep)]"
      :class="loading ? 'motion-safe:animate-pulse' : ''"
      aria-hidden="true"
    >
      <Icon name="sparkle-fill" class="text-[20px] text-white" />
    </div>

    <!-- 우측 콘텐츠 -->
    <div class="min-w-0 flex-1 flex flex-col gap-2">
      <!-- eyebrow: 라벨 + 생성 시각 -->
      <div class="flex flex-wrap items-center gap-2">
        <span
          class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-brand-deep)]"
        >
          AI 영양 분석
        </span>
        <span
          v-if="!loading && !error && formattedTime"
          class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
        >
          · {{ formattedTime }}
        </span>
      </div>

      <!-- loaded: 인사이트 본문 -->
      <p
        v-if="!loading && !error && insight"
        class="text-[length:var(--font-size-body)] leading-relaxed text-[color:var(--color-text)]"
      >
        {{ insight }}
      </p>

      <!-- error: 에러 메시지 + 재시도 버튼 -->
      <div v-else-if="!loading && error" class="flex flex-col gap-1.5">
        <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
          분석을 불러오지 못했어요.
        </p>
        <button
          type="button"
          class="self-start text-left text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-brand-deep)] hover:underline"
          @click="emit('reload')"
        >
          다시 분석
        </button>
      </div>

      <!-- analyzing: 분석중 메시지 + 시머 스켈레톤 -->
      <div v-else class="flex flex-col gap-2">
        <p
          class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
        >
          오늘 식단을 분석하고 있어요
        </p>
        <div class="flex flex-col gap-1.5">
          <div
            class="h-4 w-full rounded-[var(--radius-sm)] bg-[var(--color-bg-muted)] motion-safe:animate-pulse"
          />
          <div
            class="h-4 w-3/4 rounded-[var(--radius-sm)] bg-[var(--color-bg-muted)] motion-safe:animate-pulse"
          />
        </div>
      </div>
    </div>
  </Card>
</template>
