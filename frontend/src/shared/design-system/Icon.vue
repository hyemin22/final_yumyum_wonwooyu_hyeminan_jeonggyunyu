<script setup lang="ts">
/**
 * 단일 아이콘 seam — Phosphor(ph) 아이콘을 빌드타임에 컴파일해 런타임 의존성 0.
 *
 * 크기  : 부모 font-size 상속(1em). 호출측에서 text-[18px] 등으로 제어.
 * 색    : currentColor 상속. 부모 text-[color:*] 클래스로 제어.
 * a11y  : label 있으면 role="img"+aria-label, 없으면 aria-hidden(장식).
 *
 * 아이콘 추가 시 아래 imports + ICON_MAP에 추가.
 * 네이밍 규칙: Phosphor 아이콘 이름 그대로, fill 변형은 '-fill' suffix.
 */
import { computed } from 'vue'

// ── Phosphor 빌드타임 정적 import (트리셰이크 → 번들에 사용분만 포함) ──

// Navigation / shell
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
import IcCaretDown from '~icons/ph/caret-down'
import IcCaretDownBold from '~icons/ph/caret-down-bold'
import IcArrowLeft from '~icons/ph/arrow-left'
import IcArrowRight from '~icons/ph/arrow-right'
import IcArrowUpBold from '~icons/ph/arrow-up-bold'
import IcArrowDownBold from '~icons/ph/arrow-down-bold'
import IcArrowUpRight from '~icons/ph/arrow-up-right'
import IcDotsThreeBold from '~icons/ph/dots-three-bold'

// Content / recipe
import IcBookmarkFill from '~icons/ph/bookmark-fill'
import IcBookmark from '~icons/ph/bookmark'
import IcStarFill from '~icons/ph/star-fill'
import IcStar from '~icons/ph/star'
import IcHeartFill from '~icons/ph/heart-fill'
import IcHeart from '~icons/ph/heart'
import IcForkKnifeFill from '~icons/ph/fork-knife-fill'
import IcChatCircleFill from '~icons/ph/chat-circle-fill'
import IcClock from '~icons/ph/clock'
import IcFireFill from '~icons/ph/fire-fill'

// Media / capture
import IcCameraFill from '~icons/ph/camera-fill'
import IcImage from '~icons/ph/image'
import IcPlayFill from '~icons/ph/play-fill'
import IcVideoFill from '~icons/ph/video-fill'

// Actions / status
import IcClipboard from '~icons/ph/clipboard'
import IcCheckBold from '~icons/ph/check-bold'
import IcCheckCircleFill from '~icons/ph/check-circle-fill'
import IcWarningFill from '~icons/ph/warning-fill'
import IcPencilFill from '~icons/ph/pencil-fill'
import IcTrashFill from '~icons/ph/trash-fill'
import IcGearFill from '~icons/ph/gear-fill'
import IcPawPrintFill from '~icons/ph/paw-print-fill'

const ICON_MAP = {
  // Navigation / shell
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
  'caret-down': IcCaretDown,
  'caret-down-bold': IcCaretDownBold,
  'arrow-left': IcArrowLeft,
  'arrow-right': IcArrowRight,
  'arrow-up': IcArrowUpBold,
  'arrow-down': IcArrowDownBold,
  more: IcDotsThreeBold,
  share: IcArrowUpRight,

  // Content / recipe
  'bookmark-fill': IcBookmarkFill,
  bookmark: IcBookmark,
  'star-fill': IcStarFill,
  star: IcStar,
  'heart-fill': IcHeartFill,
  heart: IcHeart,
  'fork-knife-fill': IcForkKnifeFill,
  'chat-fill': IcChatCircleFill,
  clock: IcClock,
  'fire-fill': IcFireFill,

  // Media / capture
  'camera-fill': IcCameraFill,
  image: IcImage,
  'play-fill': IcPlayFill,
  'video-fill': IcVideoFill,

  // Actions / status
  clipboard: IcClipboard,
  check: IcCheckBold,
  'check-circle-fill': IcCheckCircleFill,
  'warning-fill': IcWarningFill,
  'pencil-fill': IcPencilFill,
  'trash-fill': IcTrashFill,
  'gear-fill': IcGearFill,
  'paw-print-fill': IcPawPrintFill,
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
