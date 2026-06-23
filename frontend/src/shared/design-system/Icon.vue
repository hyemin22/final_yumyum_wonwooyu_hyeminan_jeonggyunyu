<script setup lang="ts">
/**
 * 단일 아이콘 seam — Phosphor(ph) 아이콘을 빌드타임에 컴파일해 런타임 의존성 0.
 *
 * 크기  : 부모 font-size 상속(1em). 호출측에서 text-[18px] 등으로 제어.
 * 색    : currentColor 상속. 부모 text-[color:*] 클래스로 제어.
 * a11y  : label 있으면 role="img"+aria-label, 없으면 aria-hidden(장식).
 *
 * 아이콘 추가 시 아래 imports + ICON_MAP에 추가.
 */
import { computed, defineAsyncComponent } from 'vue'

// ── Phosphor 빌드타임 정적 import (트리셰이크 → 번들에 사용분만 포함) ──
import IcHouse from '~icons/ph/house'
import IcHouseFill from '~icons/ph/house-fill'
import IcBookOpen from '~icons/ph/book-open'
import IcBookOpenFill from '~icons/ph/book-open-fill'
import IcSparkle from '~icons/ph/sparkle'
import IcSparkleFill from '~icons/ph/sparkle-fill'
import IcUser from '~icons/ph/user'
import IcUserFill from '~icons/ph/user-fill'
import IcPlusBold from '~icons/ph/plus-bold'
import IcMagnifyingGlass from '~icons/ph/magnifying-glass'
import IcCaretLeft from '~icons/ph/caret-left'
import IcX from '~icons/ph/x-bold'

const ICON_MAP = {
  home: IcHouse,
  'home-fill': IcHouseFill,
  book: IcBookOpen,
  'book-fill': IcBookOpenFill,
  sparkle: IcSparkle,
  'sparkle-fill': IcSparkleFill,
  user: IcUser,
  'user-fill': IcUserFill,
  plus: IcPlusBold,
  search: IcMagnifyingGlass,
  back: IcCaretLeft,
  close: IcX,
} as const

export type IconName = keyof typeof ICON_MAP

const props = defineProps<{
  /** 아이콘 키 — ICON_MAP에 없으면 콘솔 경고 후 렌더하지 않음 */
  name: IconName
  /** 의미 있는 아이콘이면 label 전달(role="img"). 장식이면 생략(aria-hidden). */
  label?: string
}>()

const IconComponent = computed(() => ICON_MAP[props.name] ?? null)
</script>

<template>
  <component
    :is="IconComponent"
    v-if="IconComponent"
    v-bind="label ? { role: 'img', 'aria-label': label } : { 'aria-hidden': 'true' }"
    class="inline-block shrink-0 align-middle"
  />
</template>
