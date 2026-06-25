<script setup lang="ts">
/**
 * FeedPage / RecommendPage 공통 본문 섹션 헤더.
 * h1 + 반응형 부제(모바일/웹 별도 텍스트) + 모바일 검색 아이콘 버튼.
 * tabLabel: 지정 시 헤더 아래 데스크톱 전용 구분선 탭 스트립을 렌더한다.
 */
import { useRouter } from 'vue-router'
import Icon from './Icon.vue'

defineProps<{
  title: string
  subtitleMobile: string
  subtitleDesktop: string
  tabLabel?: string
}>()

const router = useRouter()
</script>

<template>
  <header class="flex items-start justify-between">
    <div>
      <h1 class="text-[20px] font-bold text-[color:var(--color-text)] md:text-[22px]">
        {{ title }}
      </h1>
      <p class="mt-1 text-[11px] text-[color:var(--color-text-muted)]">
        <span class="md:hidden">{{ subtitleMobile }}</span>
        <span class="hidden md:inline">{{ subtitleDesktop }}</span>
      </p>
    </div>
    <button
      type="button"
      aria-label="레시피 검색"
      class="grid size-8 place-items-center rounded-full text-[16px] text-[color:var(--color-text-soft)] md:hidden"
      @click="router.push('/feed/search')"
    >
      <Icon name="search" />
    </button>
  </header>
  <div v-if="tabLabel" class="mt-4 hidden border-b border-[var(--color-border-soft)] md:flex">
    <div
      class="border-b-2 border-[var(--color-accent)] py-2.5 text-[13px] font-bold text-[color:var(--color-accent-hover)]"
    >
      {{ tabLabel }}
    </div>
  </div>
</template>
