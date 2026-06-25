<script setup lang="ts">
/**
 * AuthSplitLayout — auth 웹 split-hero 패턴 A 셸 (#42)
 *
 * 레이아웃:
 *   < lg (< 1024px): 기존 단일 컬럼 (우측 폼 패널만 표시)
 *   ≥ lg (≥ 1024px): 좌 히어로(다크그린, 50%) + 우 폼 패널(크림, 50%)
 *
 * 슬롯:
 *   #hero-eyebrow  — 히어로 중단 eyebrow 텍스트
 *   #hero-heading  — 히어로 중단 헤드라인 (대형 타이포)
 *   #hero-body     — 히어로 중단 본문 카피
 *   default        — 우측 폼 패널 콘텐츠 (항상 표시)
 *   #mobile-top    — 모바일 전용 상단 영역 (lg:hidden, 뒤로가기·브랜드 등)
 *
 * 주의: teleport 미사용 (셸 teleport 함정 회피 — 단일 컴포넌트 CSS 분기)
 */
import { computed, useSlots } from 'vue'
import BrandMark from '@/shared/design-system/BrandMark.vue'

const props = withDefaults(
  defineProps<{
    heroImageUrl?: string | null
  }>(),
  {
    heroImageUrl: null,
  },
)

const slots = useSlots()
const hasMobileTop = computed(() => !!slots['mobile-top'])
</script>

<template>
  <div class="min-h-dvh lg:grid lg:grid-cols-2">
    <!-- ── 좌측 히어로 패널 (lg 이상에서만 표시) ── -->
    <aside
      class="relative hidden overflow-hidden lg:flex lg:flex-col lg:justify-between lg:px-12 lg:py-10 bg-[var(--color-bg-hero)]"
    >
      <img
        v-if="props.heroImageUrl"
        :src="props.heroImageUrl"
        alt=""
        class="absolute inset-0 h-full w-full object-cover"
      />
      <div
        v-if="props.heroImageUrl"
        class="absolute inset-0 bg-[linear-gradient(90deg,rgba(8,12,8,0.82)_0%,rgba(11,17,11,0.68)_36%,rgba(15,22,15,0.4)_100%)]"
      />

      <!-- 히어로 상단: SnapEat 브랜드 -->
      <div class="relative z-10">
        <BrandMark variant="hero" />
      </div>

      <!-- 히어로 중단: eyebrow + 헤드라인 + 카피 -->
      <div class="relative z-10 flex flex-col gap-4">
        <!-- eyebrow 슬롯 -->
        <slot name="hero-eyebrow" />

        <h2 class="text-[length:var(--font-size-hero)] font-extrabold leading-tight text-[color:var(--color-text-on-hero)]">
          <slot name="hero-heading" />
        </h2>

        <p class="max-w-xs text-[length:var(--font-size-body)] leading-relaxed text-[color:var(--color-text-on-hero-soft)]">
          <slot name="hero-body" />
        </p>

      </div>

      <!-- 히어로 하단: SNAPEAT · 2026 -->
      <p
        class="relative z-10 text-[length:var(--font-size-caption)] tracking-widest text-[color:var(--color-text-on-hero-soft)]"
      >
        SNAPEAT · 2026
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
