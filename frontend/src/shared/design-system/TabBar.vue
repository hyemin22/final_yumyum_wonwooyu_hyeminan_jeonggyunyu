<script setup lang="ts">
type TabKey = 'home' | 'feed' | 'recommend' | 'mypage'

interface Tab {
  key: TabKey
  label: string
  icon: string // emoji placeholder; 추후 아이콘 컴포넌트로 교체
  to: string
}

withDefaults(
  defineProps<{
    active: TabKey
    tabs?: readonly Tab[]
  }>(),
  {
    tabs: () =>
      [
        { key: 'home', label: '홈', icon: '🏠', to: '/home' },
        { key: 'feed', label: '레시피', icon: '📖', to: '/feed' },
        { key: 'recommend', label: '추천', icon: '✨', to: '/recommend' },
        { key: 'mypage', label: '마이', icon: '👤', to: '/mypage' },
      ] as const,
  },
)
</script>

<template>
  <nav
    role="tablist"
    aria-label="주요 탭"
    class="relative flex h-16 items-center justify-around border-t border-[var(--color-border)] bg-[var(--color-bg-surface)] px-4 pt-1 pb-[max(env(safe-area-inset-bottom),8px)]"
  >
    <RouterLink
      v-for="tab in tabs"
      :key="tab.key"
      :to="tab.to"
      role="tab"
      :aria-selected="active === tab.key"
      :class="[
        'flex flex-1 flex-col items-center justify-center gap-1 text-[length:var(--font-size-caption)] font-semibold transition-colors',
        active === tab.key ? 'text-[color:var(--color-brand-deep)]' : 'text-[color:var(--color-text-muted)]',
      ]"
    >
      <span class="text-[18px] leading-none" aria-hidden="true">{{ tab.icon }}</span>
      <span>{{ tab.label }}</span>
    </RouterLink>

    <!-- 중앙 FAB 슬롯 (호출 측이 <Fab /> 배치) -->
    <div class="pointer-events-none absolute -top-7 left-1/2 -translate-x-1/2">
      <div class="pointer-events-auto">
        <slot name="fab" />
      </div>
    </div>
  </nav>
</template>
