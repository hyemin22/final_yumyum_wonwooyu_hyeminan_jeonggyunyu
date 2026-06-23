<script setup lang="ts">
/**
 * AuthSplitLayout — auth 웹 split-hero 패턴 A 셸 (#42)
 *
 * 레이아웃:
 *   < lg (< 1024px): 기존 단일 컬럼 (우측 폼 패널만 표시)
 *   ≥ lg (≥ 1024px): 좌 히어로(다크그린, 50%) + 우 폼 패널(크림, 50%)
 *
 * 슬롯:
 *   #hero-eyebrow  — 히어로 중단 eyebrow 텍스트 (예: "TODAY · MAY 15", "ACCOUNT · RECOVERY")
 *   #hero-heading  — 히어로 중단 헤드라인 (대형 타이포)
 *   #hero-body     — 히어로 중단 본문 카피
 *   default        — 우측 폼 패널 콘텐츠 (항상 표시)
 *   #mobile-top    — 모바일 전용 상단 영역 (lg:hidden, 뒤로가기·브랜드 등)
 *
 * props:
 *   thumbnails: boolean — 히어로 하단 썸네일 3개 표시 여부 (auth/authLogin 에만 true)
 *   todayBadge:  string — TODAY · {월일} 뱃지 (thumbnails=true 시 표시)
 *
 * 주의: teleport 미사용 (셸 teleport 함정 회피 — 단일 컴포넌트 CSS 분기)
 */
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    thumbnails?: boolean
    todayBadge?: string
  }>(),
  {
    thumbnails: false,
    todayBadge: '',
  },
)

const hasMobileTop = computed(() => !!useSlots()['mobile-top'])

import { useSlots } from 'vue'
</script>

<template>
  <div class="min-h-dvh lg:grid lg:grid-cols-2">
    <!-- ── 좌측 히어로 패널 (lg 이상에서만 표시) ── -->
    <aside
      class="hidden lg:flex lg:flex-col lg:justify-between lg:px-12 lg:py-10"
      :class="'bg-[var(--color-bg-hero)]'"
    >
      <!-- 히어로 상단: 냠냠 브랜드 -->
      <p
        class="text-[length:var(--font-size-h1)] font-extrabold tracking-wide text-[color:var(--color-text-on-hero)]"
      >
        냠냠
      </p>

      <!-- 히어로 중단: eyebrow + 헤드라인 + 카피 -->
      <div class="flex flex-col gap-4">
        <!-- TODAY 뱃지 (thumbnails 모드) 또는 eyebrow 슬롯 -->
        <p
          v-if="thumbnails && todayBadge"
          class="text-[length:var(--font-size-label)] font-semibold tracking-widest text-[color:var(--color-text-on-hero-soft)]"
        >
          {{ todayBadge }}
        </p>
        <slot v-else name="hero-eyebrow" />

        <h2 class="text-[length:var(--font-size-hero)] font-extrabold leading-tight text-[color:var(--color-text-on-hero)]">
          <slot name="hero-heading" />
        </h2>

        <p class="max-w-xs text-[length:var(--font-size-body)] leading-relaxed text-[color:var(--color-text-on-hero-soft)]">
          <slot name="hero-body" />
        </p>

        <!-- 썸네일 3개 (auth / authLogin 히어로에만) -->
        <div v-if="thumbnails" class="mt-4 flex gap-3">
          <div
            v-for="n in 3"
            :key="n"
            aria-hidden="true"
            class="h-16 w-20 rounded-[var(--radius-md)] bg-[var(--color-hero-tile)]"
          />
        </div>
      </div>

      <!-- 히어로 하단: NYAMNYAM · 2026 -->
      <p
        class="text-[length:var(--font-size-caption)] tracking-widest text-[color:var(--color-text-on-hero-soft)]"
      >
        NYAMNYAM · 2026
      </p>
    </aside>

    <!-- ── 우측 폼 패널 (항상 표시, 모바일에서 전체 폭) ── -->
    <main class="flex flex-col bg-[var(--color-bg)] lg:overflow-y-auto">
      <!-- 모바일 전용 상단 (lg 이상에서 숨김) -->
      <div v-if="hasMobileTop" class="lg:hidden">
        <slot name="mobile-top" />
      </div>

      <!-- 폼 콘텐츠 — 중앙 정렬 -->
      <div class="mx-auto flex w-full max-w-md flex-1 flex-col justify-center px-8 py-12">
        <slot />
      </div>
    </main>
  </div>
</template>
