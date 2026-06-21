<script setup lang="ts">
/**
 * 마이 허브 모바일 크롬 — 프로필 헤더 + 가로 탭 스트립 + ⚙ 설정 teleport.
 * MyHubPage(통계)·MyVideosPage(내 영상) 등 마이 탭 화면이 공유(active prop 으로 활성 탭 지정).
 * 데이터는 useMeStore 의 nickname/avatarUrl ref 만 읽음 — 단독 mount 안전.
 */
import { onMounted, nextTick, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { useMeStore } from '@/features/me/store'
import UserAvatar from '@/features/me/components/UserAvatar.vue'
import { useAppHeader } from '@/shared/composables/useAppHeader'
import { MY_NAV_TABS, type MyNavKey } from './myNav'

defineProps<{ active: MyNavKey; subtitle?: string }>()

const meStore = useMeStore()
const { nickname, avatarUrl } = storeToRefs(meStore)

// ⚙ 설정 → 셸 헤더(모바일) 우측 액션 슬롯으로 teleport.
// 단독 mount(테스트·AppLayout 밖)에서는 teleportTarget null → :disabled 로 안전 무동작.
// 딥링크 초기 마운트 시 슬롯 미부착 레이스를 피해 onMounted+nextTick 후 v-if 로 fresh-mount.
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

  <!-- 프로필 헤더 -->
  <div class="mt-5 flex items-center gap-4">
    <UserAvatar :nickname="nickname" :avatar-url="avatarUrl" size="lg" />
    <div class="min-w-0">
      <p class="text-[length:var(--font-size-display)] font-extrabold text-[color:var(--color-text)]">
        {{ nickname ?? '냠냠 회원' }}
      </p>
      <p
        v-if="subtitle"
        class="mt-0.5 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]"
      >
        {{ subtitle }}
      </p>
    </div>
  </div>

  <!-- 가로 탭 스트립: 통계·내 사진·저장·내 영상·스토리 -->
  <nav
    aria-label="마이 메뉴"
    class="mt-6 flex gap-2 overflow-x-auto pb-1 text-[length:var(--font-size-label)] font-semibold"
  >
    <template v-for="tab in MY_NAV_TABS" :key="tab.key">
      <span
        v-if="tab.key === active"
        aria-current="page"
        class="shrink-0 rounded-full bg-[var(--color-brand-tint)] px-3 py-1.5 text-[color:var(--color-brand-deep)]"
      >
        {{ tab.label }}
      </span>
      <RouterLink
        v-else-if="tab.to"
        :to="tab.to"
        class="shrink-0 rounded-full bg-[var(--color-bg-muted)] px-3 py-1.5 text-[color:var(--color-text-soft)]"
      >
        {{ tab.label }}
      </RouterLink>
      <span
        v-else
        aria-disabled="true"
        class="shrink-0 rounded-full bg-[var(--color-bg-muted)] px-3 py-1.5 text-[color:var(--color-text-muted)]"
      >
        {{ tab.label }}
      </span>
    </template>
  </nav>
</template>
