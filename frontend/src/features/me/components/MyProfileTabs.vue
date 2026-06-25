<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { useMeStore } from '@/features/me/store'
import UserAvatar from '@/features/me/components/UserAvatar.vue'
import { useAppHeader } from '@/shared/composables/useAppHeader'
import { MY_NAV_TABS } from './myNav'

defineProps<{ subtitle?: string; actionLabel?: string; actionTo?: string }>()

const meStore = useMeStore()
const { nickname, avatarUrl, sidebarStats } = storeToRefs(meStore)
const appHeader = useAppHeader()
const teleportReady = ref(false)

onMounted(async () => {
  await nextTick()
  teleportReady.value = true
})
</script>

<template>
  <Teleport v-if="teleportReady" :to="appHeader.teleportTarget" :disabled="!appHeader.teleportTarget">
    <RouterLink
      to="/me/settings"
      aria-label="설정"
      class="rounded-full p-1 text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
    >
      ⚙
    </RouterLink>
  </Teleport>

  <section class="mt-5 flex items-center gap-3">
    <UserAvatar :nickname="nickname" :avatar-url="avatarUrl" size="lg" />
    <div class="min-w-0">
      <p class="text-[length:var(--font-size-h2)] font-extrabold text-[color:var(--color-text)]">
        {{ nickname ?? '남냠러' }}
      </p>
      <p
        v-if="subtitle || sidebarStats.streak"
        class="text-[length:var(--font-size-label)] text-[color:var(--color-accent)]"
      >
        {{ subtitle ?? `🔥 ${sidebarStats.streak}일 연속 기록` }}
      </p>
    </div>
    <RouterLink
      v-if="actionLabel && actionTo"
      :to="actionTo"
      class="ml-auto rounded-[var(--radius-pill)] bg-[var(--color-brand-tint)] px-3 py-1.5 text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-brand-deep)]"
    >
      {{ actionLabel }}
    </RouterLink>
  </section>

  <nav
    aria-label="마이 메뉴"
    class="mt-5 flex gap-4 overflow-x-auto border-b border-[var(--color-border-soft)] text-[length:var(--font-size-label)]"
  >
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
        class="shrink-0 border-b-2 border-transparent pb-2 text-[color:var(--color-text-muted)]"
        :class="isExactActive ? 'border-[var(--color-accent)] font-bold text-[color:var(--color-accent-hover)]' : ''"
      >
        {{ tab.label }}
      </a>
    </RouterLink>
  </nav>
</template>
