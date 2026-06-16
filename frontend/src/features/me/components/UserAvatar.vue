<script setup lang="ts">
/**
 * 사용자 아바타 — 원형.
 *
 * avatarUrl 있으면 <img>, 없으면 닉네임 첫 글자 이니셜을 브랜드 톤 원에 표시.
 * nickname도 null이면 중립 회색 원(placeholder).
 *
 * 마이 허브(모바일 프로필·웹 사이드바)에서 사용. 다음 커밋에서 웹 헤더 우측에도 재사용.
 */
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    nickname: string | null
    avatarUrl: string | null
    size?: 'sm' | 'md' | 'lg'
  }>(),
  {
    size: 'md',
  },
)

// 크기별 원 지름(px). Tailwind size-N 스케일과 분리해 var 없이 임의값으로 명시.
const sizeClass: Record<NonNullable<typeof props.size>, string> = {
  sm: 'size-9',
  md: 'size-12',
  lg: 'size-20',
}

const initial = computed(() => props.nickname?.trim().charAt(0).toUpperCase() ?? '')
</script>

<template>
  <img
    v-if="avatarUrl"
    :src="avatarUrl"
    :alt="nickname ?? ''"
    :class="[sizeClass[size], 'shrink-0 rounded-full object-cover']"
  />
  <div
    v-else-if="initial"
    aria-hidden="true"
    :class="[
      sizeClass[size],
      'grid shrink-0 place-items-center rounded-full bg-[var(--color-brand-tint)] text-[length:var(--font-size-h1)] font-bold text-[color:var(--color-brand-deep)]',
    ]"
  >
    {{ initial }}
  </div>
  <div
    v-else
    aria-hidden="true"
    :class="[sizeClass[size], 'shrink-0 rounded-full bg-[var(--color-bg-muted)]']"
  />
</template>
