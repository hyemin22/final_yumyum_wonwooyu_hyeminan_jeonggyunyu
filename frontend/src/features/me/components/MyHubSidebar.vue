<script setup lang="ts">
import { storeToRefs } from 'pinia'
import { useMeStore } from '@/features/me/store'
import UserAvatar from '@/features/me/components/UserAvatar.vue'
import { MY_NAV_TABS } from './myNav'
import type { MySidebarStats } from './mySidebarStats'

defineProps<{ stats?: MySidebarStats; settingsActive?: boolean }>()

const meStore = useMeStore()
const { nickname, avatarUrl } = storeToRefs(meStore)
</script>

<template>
  <aside class="sticky top-16 flex h-[calc(100dvh-4rem)] flex-col overflow-y-auto border-r border-[var(--color-border-soft)] bg-white px-6 py-8 transform-gpu">
    <section class="flex flex-col items-center text-center">
      <UserAvatar :nickname="nickname" :avatar-url="avatarUrl" size="lg" />
      <p class="mt-4 text-[length:var(--font-size-h2)] font-extrabold text-[color:var(--color-text)]">
        {{ nickname ?? '남냠러' }}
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
        custom
        v-slot="{ isExactActive, href, navigate }"
      >
        <a
          :href="href"
          @click="navigate"
          class="flex items-center justify-between rounded-[var(--radius-sm)] px-3 py-2.5 text-[color:var(--color-text-soft)] hover:bg-[var(--color-bg-muted)]"
          :class="isExactActive && !settingsActive ? 'bg-[var(--color-accent-tint)] font-bold text-[color:var(--color-accent-hover)]' : ''"
        >
          <span>{{ tab.label }}</span>
          <span
            v-if="stats?.counts?.[tab.key] != null"
            class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
          >
            {{ stats.counts[tab.key] }}
          </span>
        </a>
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
