<script setup lang="ts">
/**
 * SnapEat 브랜드 마크.
 * variant:
 *   hero    — 히어로 패널 상단 (h1·extrabold·text-on-hero, 흰 칩 마크+워드마크 row)
 *   header  — 웹 헤더바 (h2·extrabold·text, 마크+워드마크 row)
 *   eyebrow — 모바일 top eyebrow (label·bold·brand-deep, 마크+워드마크 row)
 *   nav     — 앱 셸 웹바 (body·extrabold·image+text·RouterLink)
 */
import { RouterLink } from 'vue-router'
import snapeatMark from '@/assets/brand/snapeat-mark.png'

defineProps<{
  variant: 'hero' | 'header' | 'eyebrow' | 'nav'
}>()
</script>

<template>
  <RouterLink
    v-if="variant === 'nav'"
    to="/home"
    aria-label="홈으로"
    class="flex items-center gap-2"
  >
    <img :src="snapeatMark" alt="" aria-hidden="true" class="size-7 rounded-[var(--radius-sm)]" />
    <span class="text-[length:var(--font-size-body)] font-extrabold leading-none text-[color:var(--color-text)]">SnapEat</span>
  </RouterLink>
  <div
    v-else-if="variant === 'hero'"
    class="flex items-center gap-3"
  >
    <div class="grid place-items-center size-12 rounded-[var(--radius-md)] bg-[color:var(--color-bg-surface)]">
      <img :src="snapeatMark" alt="" aria-hidden="true" class="size-9" />
    </div>
    <p class="text-[length:var(--font-size-h1)] font-extrabold tracking-wide text-[color:var(--color-text-on-hero)]">SnapEat</p>
  </div>
  <div
    v-else-if="variant === 'header'"
    class="flex items-center gap-2"
  >
    <img :src="snapeatMark" alt="" aria-hidden="true" class="size-8 rounded-[var(--radius-sm)]" />
    <p class="text-[length:var(--font-size-h2)] font-extrabold tracking-wide text-[color:var(--color-text)]">SnapEat</p>
  </div>
  <div
    v-else-if="variant === 'eyebrow'"
    class="flex items-center gap-1.5"
  >
    <img :src="snapeatMark" alt="" aria-hidden="true" class="size-5 rounded-[var(--radius-xs)]" />
    <p class="text-[length:var(--font-size-label)] font-bold tracking-widest text-[color:var(--color-brand-deep)]">SnapEat</p>
  </div>
</template>
