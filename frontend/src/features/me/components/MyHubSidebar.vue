<script setup lang="ts">
/**
 * 마이 허브 웹 사이드바 — 프로필 카드 + 세로 메뉴.
 * MyHubPage(통계)·MyVideosPage(내 영상) 등 마이 탭 화면이 공유(active prop 으로 활성 탭 지정).
 * stats 는 BE 미보유 더미 표시(핸들·연속기록·카운트·프로필편집·설정) — 미전달 시 최소 구성(MyHubPage).
 */
import { storeToRefs } from 'pinia'
import { Card } from '@/shared/design-system'
import { useMeStore } from '@/features/me/store'
import UserAvatar from '@/features/me/components/UserAvatar.vue'
import { MY_NAV_TABS, type MyNavKey } from './myNav'

interface SidebarStats {
  handle?: string
  streak?: number
  counts?: Partial<Record<MyNavKey, number>>
  showProfileEdit?: boolean
  showSettings?: boolean
}

defineProps<{ active: MyNavKey; stats?: SidebarStats }>()

const meStore = useMeStore()
const { nickname, avatarUrl } = storeToRefs(meStore)
</script>

<template>
  <aside class="flex flex-col gap-4">
    <Card variant="surface" radius="lg" class="flex flex-col items-center gap-3 p-6 text-center">
      <UserAvatar :nickname="nickname" :avatar-url="avatarUrl" size="lg" />
      <div>
        <p class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
          {{ nickname ?? '냠냠 회원' }}
        </p>
        <p
          v-if="stats?.handle"
          class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]"
        >
          {{ stats.handle }}
        </p>
      </div>
      <p
        v-if="stats?.streak"
        class="rounded-full bg-[var(--color-accent-tint)] px-3 py-1 text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-accent)]"
      >
        🔥 {{ stats.streak }}일 연속 기록
      </p>
      <RouterLink
        v-if="stats?.showProfileEdit"
        to="/me/settings/account"
        class="w-full rounded-[var(--radius-md)] border border-[var(--color-border)] py-2 text-center text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)] hover:bg-[var(--color-bg-muted)]"
      >
        프로필 편집
      </RouterLink>
    </Card>

    <nav
      aria-label="마이 메뉴"
      class="flex flex-col gap-1 text-[length:var(--font-size-label)] font-semibold"
    >
      <template v-for="tab in MY_NAV_TABS" :key="tab.key">
        <span
          v-if="tab.key === active"
          aria-current="page"
          class="flex items-center justify-between rounded-[var(--radius-sm)] bg-[var(--color-brand-tint)] px-3 py-2 text-[color:var(--color-brand-deep)]"
        >
          {{ tab.label }}
          <span v-if="stats?.counts?.[tab.key] != null" class="text-[length:var(--font-size-caption)]">
            {{ stats.counts[tab.key] }}
          </span>
        </span>
        <RouterLink
          v-else-if="tab.to"
          :to="tab.to"
          class="flex items-center justify-between rounded-[var(--radius-sm)] px-3 py-2 text-[color:var(--color-text-soft)] hover:bg-[var(--color-bg-muted)]"
        >
          {{ tab.label }}
          <span
            v-if="stats?.counts?.[tab.key] != null"
            class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
          >
            {{ stats.counts[tab.key] }}
          </span>
        </RouterLink>
        <span
          v-else
          aria-disabled="true"
          class="flex items-center justify-between rounded-[var(--radius-sm)] px-3 py-2 text-[color:var(--color-text-muted)]"
        >
          {{ tab.label }}
          <span v-if="stats?.counts?.[tab.key] != null" class="text-[length:var(--font-size-caption)]">
            {{ stats.counts[tab.key] }}
          </span>
        </span>
      </template>
      <RouterLink
        v-if="stats?.showSettings"
        to="/me/settings"
        class="rounded-[var(--radius-sm)] px-3 py-2 text-[color:var(--color-text-soft)] hover:bg-[var(--color-bg-muted)]"
      >
        설정
      </RouterLink>
    </nav>
  </aside>
</template>
