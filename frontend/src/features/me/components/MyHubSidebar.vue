<script setup lang="ts">
import { storeToRefs } from 'pinia'
import { useMeStore } from '@/features/me/store'
import UserAvatar from '@/features/me/components/UserAvatar.vue'
import { MY_NAV_TABS, type MyNavKey } from './myNav'
import type { MySidebarStats } from './mySidebarStats'

defineProps<{ active: MyNavKey; stats?: MySidebarStats; settingsActive?: boolean }>()

const meStore = useMeStore()
const { nickname, avatarUrl } = storeToRefs(meStore)
</script>

<template>
  <aside class="flex min-h-[calc(100dvh-88px)] flex-col border-r border-[var(--color-border-soft)] bg-white px-6 py-8">
    <section class="flex flex-col items-center text-center">
      <UserAvatar :nickname="nickname" :avatar-url="avatarUrl" size="lg" />
      <p class="mt-4 text-[length:var(--font-size-h2)] font-extrabold text-[color:var(--color-text)]">
        {{ nickname ?? '남냠러' }}
      </p>
      <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
        {{ stats?.handle ?? '@nyamnyam_lover' }}
      </p>
      <p
        v-if="stats?.streak"
        class="mt-1 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-accent)]"
      >
        🔥 {{ stats.streak }}일 연속 기록
      </p>
      <RouterLink
        to="/me/settings/account"
        class="mt-4 w-full rounded-[var(--radius-pill)] border border-[var(--color-border)] py-2 text-center text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)] hover:bg-[var(--color-bg-muted)]"
      >
        프로필 편집
      </RouterLink>
    </section>

    <nav aria-label="마이 메뉴" class="mt-8 flex flex-col gap-1 text-[length:var(--font-size-label)]">
      <RouterLink
        v-for="tab in MY_NAV_TABS"
        :key="tab.key"
        :to="tab.to ?? '/me'"
        class="flex items-center justify-between rounded-[var(--radius-sm)] px-3 py-2.5 text-[color:var(--color-text-soft)] hover:bg-[var(--color-bg-muted)]"
        :class="tab.key === active && !settingsActive ? 'bg-[var(--color-accent-tint)] font-bold text-[color:var(--color-accent-hover)]' : ''"
      >
        <span>{{ tab.label }}</span>
        <span
          v-if="stats?.counts?.[tab.key] != null"
          class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
        >
          {{ stats.counts[tab.key] }}
        </span>
      </RouterLink>
    </nav>

    <RouterLink
      to="/me/settings"
      class="mt-auto rounded-[var(--radius-sm)] px-3 py-2.5 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)] hover:bg-[var(--color-bg-muted)]"
      :class="settingsActive ? 'bg-[var(--color-accent-tint)] font-bold text-[color:var(--color-accent-hover)]' : ''"
    >
      설정
    </RouterLink>
  </aside>
</template>
