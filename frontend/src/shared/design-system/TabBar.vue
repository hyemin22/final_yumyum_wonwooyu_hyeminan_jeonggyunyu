<script setup lang="ts">
import Icon from './Icon.vue'
import type { IconName } from './Icon.vue'

type TabKey = 'home' | 'feed' | 'recommend' | 'mypage'

interface Tab {
  key: TabKey
  label: string
  to: string
}

// key → Phosphor 아이콘 이름(비활성). 활성 탭은 fill 변형(-fill)으로 weight 모핑.
const ICON_MAP: Record<TabKey, IconName> = {
  home: 'home',
  feed: 'book',
  recommend: 'sparkle',
  mypage: 'user',
}

withDefaults(
  defineProps<{
    active: TabKey
    tabs?: readonly Tab[]
  }>(),
  {
    tabs: () =>
      [
        { key: 'home', label: '홈', to: '/home' },
        { key: 'feed', label: '레시피', to: '/feed' },
        { key: 'recommend', label: '추천', to: '/recommend' },
        { key: 'mypage', label: '마이', to: '/me' },
      ] as const,
  },
)
</script>

<template>
  <nav
    aria-label="주요 탭"
    class="relative flex h-16 items-center justify-around border-t border-[var(--color-border)] bg-[var(--color-bg-surface)] px-4 pt-1 pb-[max(env(safe-area-inset-bottom),8px)]"
  >
    <RouterLink
      v-for="tab in tabs"
      :key="tab.key"
      :to="tab.to"
      :aria-current="active === tab.key ? 'page' : undefined"
      :class="[
        'flex flex-1 flex-col items-center justify-center gap-1 text-[length:var(--font-size-caption)] font-semibold',
        'transition-colors duration-[var(--duration-base)] ease-[var(--ease-standard)]',
        'active:scale-95 motion-reduce:active:scale-100',
        active === tab.key ? 'text-[color:var(--color-brand-deep)]' : 'text-[color:var(--color-text-muted)]',
      ]"
    >
      <!-- 활성 탭: fill weight → 라인→면 color 모핑이 상태를 인코딩 -->
      <Icon
        :name="active === tab.key ? (`${ICON_MAP[tab.key]}-fill` as IconName) : ICON_MAP[tab.key]"
        class="text-[18px]"
      />
      <span>{{ tab.label }}</span>
      <!-- 활성 탭 인디케이터 dot — flex-col 흐름 내 inline, 바 높이·grid 불변 -->
      <span
        v-if="active === tab.key"
        aria-hidden="true"
        class="h-1 w-1 rounded-full bg-[var(--color-brand-deep)] motion-safe:animate-f5-fade-in"
      />
    </RouterLink>

    <!-- 중앙 FAB 슬롯 (호출 측이 <Fab /> 배치) -->
    <div class="pointer-events-none absolute -top-7 left-1/2 -translate-x-1/2">
      <div class="pointer-events-auto">
        <slot name="fab" />
      </div>
    </div>
  </nav>
</template>
