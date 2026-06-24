<script setup lang="ts">
/**
 * 식사 타임라인 — 수직 레일 디자인.
 *
 * 레일 구조:
 *   - 좌측 수직선: 연속 타임라인 뼈대 (--color-border)
 *   - 노드 점: 각 끼니마다 수직선 위 brand 채움 원
 *   - 지금 마커: accent 색상 라이브 마커 (prefers-reduced-motion 시 펄스 off)
 *   - 미기록 고스트 노드: 속 빈 점선 원 — 미래는 비어 있음
 *   - 완료 노드: 🎉 + 인사이트 텍스트
 *
 * mock 저녁 추천 카드는 제거. 실 API 일일 인사이트는 유지.
 */
import { useRouter } from 'vue-router'
import { Card, Icon } from '@/shared/design-system'
import SectionHeader from './SectionHeader.vue'
import type { MealListItem } from '@/features/home/types'
import type { MealSlot } from '@/features/capture/types'

const props = defineProps<{
  meals: MealListItem[]
  nowLabel: string
  nextUnrecordedSlot: MealSlot | null
  dailyInsight: string | null
  insightLoading: boolean
  insightError: boolean
  isLoading: boolean
  error: boolean | Error | null
}>()

const emit = defineEmits<{
  (e: 'reload-insight'): void
}>()

const router = useRouter()

const SLOT_KO: Record<string, string> = { breakfast: '아침', lunch: '점심', dinner: '저녁' }
</script>

<template>
  <Card variant="surface" radius="lg" class="flex flex-col gap-4 p-5 md:p-6">
    <!-- 헤더 -->
    <SectionHeader label="식사 타임라인">
      <template #action>
        <span class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-muted)]">
          {{ meals.length }} / 3 끼
        </span>
      </template>
    </SectionHeader>

    <!-- 로딩 -->
    <div
      v-if="isLoading"
      class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
    >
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

    <!-- 수직 레일 타임라인 -->
    <ol v-else class="relative flex flex-col gap-0">
      <!-- 수직선 — 레일 뼈대 -->
      <div
        class="absolute bottom-0 left-[11px] top-0 w-px bg-[var(--color-border)]"
        aria-hidden="true"
      />

      <!-- 과거 끼니 노드 -->
      <li
        v-for="meal in meals"
        :key="meal.id"
        class="relative flex items-start gap-4 pb-5"
      >
        <!-- 노드 점 (brand 채움) -->
        <div
          class="relative z-10 mt-1 size-[22px] shrink-0 rounded-full border-2 border-[var(--color-brand)] bg-[var(--color-brand)]"
          aria-hidden="true"
        />
        <!-- 카드 -->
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
              class="size-14 shrink-0 rounded-[var(--radius-sm)] object-cover"
            />
            <div class="min-w-0 flex-1">
              <!-- 슬롯 배지 + 시간 -->
              <div class="flex items-center gap-1.5">
                <span
                  class="rounded-full bg-[var(--color-brand)] px-2 py-0.5 text-[10px] font-bold text-white"
                >
                  {{ meal.slotLabelKo }}
                </span>
                <span
                  class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
                >
                  {{ meal.eatenAtHHMM }}
                </span>
              </div>
              <!-- 음식명 -->
              <p
                v-if="meal.foodNames.length"
                class="mt-1 truncate text-[length:var(--font-size-body)] font-semibold text-[color:var(--color-text)]"
              >
                {{ [...new Set(meal.foodNames)].join(' & ') }}
              </p>
              <!-- 매크로 도트 칩 -->
              <div
                class="mt-1.5 flex flex-wrap gap-2 text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]"
              >
                <span class="flex items-center gap-1">
                  <span class="inline-block size-2 rounded-full bg-[var(--color-brand)]" />
                  탄 {{ meal.nutrition.carbG ?? 0 }}<span class="text-[color:var(--color-text-muted)]">g</span>
                </span>
                <span class="flex items-center gap-1">
                  <span class="inline-block size-2 rounded-full bg-[var(--color-accent)]" />
                  단 {{ meal.nutrition.proteinG ?? 0 }}<span class="text-[color:var(--color-text-muted)]">g</span>
                </span>
                <span class="flex items-center gap-1">
                  <span class="inline-block size-2 rounded-full bg-[var(--color-brand-deep)]" />
                  지 {{ meal.nutrition.fatG ?? 0 }}<span class="text-[color:var(--color-text-muted)]">g</span>
                </span>
              </div>
            </div>
            <!-- kcal 우측 -->
            <div class="shrink-0 text-right">
              <span
                class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]"
              >
                {{ meal.nutrition.kcal ?? 0 }}
              </span>
              <span class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">kcal</span>
            </div>
          </div>
        </Card>
      </li>

      <!-- 지금 마커 노드 -->
      <li class="relative flex items-center gap-4 pb-5">
        <!-- accent 라이브 마커 점 (motion-reduce 존중) -->
        <div
          class="relative z-10 size-[22px] shrink-0"
          aria-hidden="true"
        >
          <span
            class="absolute inset-0 rounded-full bg-[var(--color-accent)] motion-safe:animate-ping opacity-60"
          />
          <span class="absolute inset-[3px] rounded-full bg-[var(--color-accent)]" />
        </div>
        <span
          class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-accent-hover)]"
        >
          {{ nowLabel }} · 지금
        </span>
      </li>

      <!-- 미기록 고스트 노드 (다음 슬롯) -->
      <li v-if="nextUnrecordedSlot" class="relative flex items-start gap-4">
        <!-- 속 빈 점선 고스트 원 -->
        <div
          class="relative z-10 mt-1 size-[22px] shrink-0 rounded-full border-2 border-dashed border-[var(--color-accent)]"
          aria-hidden="true"
        />
        <Card variant="accent-tint" radius="lg" class="flex-1 flex flex-col gap-3 p-4">
          <!-- 미기록 슬롯 배지 + 기록 버튼 -->
          <div class="flex items-center justify-between">
            <span
              class="rounded-full bg-[var(--color-accent)] px-2.5 py-1 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-on-accent)]"
            >
              {{ SLOT_KO[nextUnrecordedSlot] }} · 미기록
            </span>
            <button
              type="button"
              class="rounded-full bg-[var(--color-accent)] px-3 py-1 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-on-accent)]"
              @click="router.push('/capture')"
            >
              <Icon name="plus" /> 기록
            </button>
          </div>
          <!-- 일일 인사이트 -->
          <p
            v-if="!insightLoading && !insightError && dailyInsight"
            class="text-[length:var(--font-size-label)] leading-relaxed text-[color:var(--color-text)]"
          >
            {{ dailyInsight }}
          </p>
          <p
            v-else-if="insightLoading"
            class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
          >
            식단 분석 중...
          </p>
          <button
            v-else-if="insightError"
            type="button"
            class="text-left text-[length:var(--font-size-label)] text-[color:var(--color-brand-deep)] hover:underline"
            @click="emit('reload-insight')"
          >
            인사이트 다시 불러오기
          </button>
        </Card>
      </li>

      <!-- 완료 노드 (모든 주요 끼니 기록) -->
      <li v-else class="relative flex items-start gap-4">
        <!-- 완료 채움 점 (brand-deep) -->
        <div
          class="relative z-10 mt-1 size-[22px] shrink-0 rounded-full border-2 border-[var(--color-brand-deep)] bg-[var(--color-brand-deep)]"
          aria-hidden="true"
        />
        <Card variant="brand-tint" radius="lg" class="flex-1 flex flex-col gap-2 p-4">
          <p class="text-[length:var(--font-size-body)] font-bold text-[color:var(--color-brand-deep)]">
            오늘 주요 끼니를 모두 기록했어요 🎉
          </p>
          <p
            v-if="!insightLoading && !insightError && dailyInsight"
            class="text-[length:var(--font-size-label)] leading-relaxed text-[color:var(--color-text)]"
          >
            {{ dailyInsight }}
          </p>
          <p
            v-else-if="insightLoading"
            class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
          >
            식단 분석 중...
          </p>
          <button
            v-else-if="insightError"
            type="button"
            class="text-left text-[length:var(--font-size-label)] text-[color:var(--color-brand-deep)] hover:underline"
            @click="emit('reload-insight')"
          >
            인사이트 다시 불러오기
          </button>
        </Card>
      </li>
    </ol>
  </Card>
</template>
