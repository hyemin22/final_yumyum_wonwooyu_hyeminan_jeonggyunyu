<script setup lang="ts">
/**
 * 영속 셸 (#9). 헤더 + 하단 TabBar 를 RouterView 바깥에서 1회 mount 해
 * 네비게이션마다 언마운트되지 않게 한다.
 *
 * **flow-only wrapper**: viewport height(min-h-dvh) 만 소유하고, 내부에 overflow
 * 스크롤 컨테이너를 만들지 않는다 — window 가 스크롤 엘리먼트로 남아야 라우터
 * scrollBehavior 의 savedPosition 복원이 계속 동작한다.
 *
 * 크롬은 opt-in: meta.chrome 일 때만 헤더, meta.tab 이 있을 때만 TabBar.
 * meta 가 모두 unset(오늘의 모든 실 라우트)이면 wrapper div + RouterView 만 렌더 →
 * bare <RouterView/> 와 구조적으로 동일(가시 변화 0).
 */
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter, RouterView } from 'vue-router'
import { BottomSheet, TabBar, Fab, Icon } from '@/shared/design-system'
import AppHeader from '@/shared/design-system/AppHeader.vue'
import { provideAppHeader } from '@/shared/composables/useAppHeader'
import { useDeviceLayout } from '@/shared/composables/useDeviceLayout'

const route = useRoute()
const router = useRouter()
const fabPickerOpen = ref(false)
const { isDesktop } = useDeviceLayout()

// useAppHeader provider 를 셸에 구성 — 안에서는 실 provider, 밖에서는 noop 으로 해석.
const appHeader = provideAppHeader()

const showHeader = computed(() => route.meta.chrome === true)
const tab = computed(() => route.meta.tab)
const showTabBar = computed(() => tab.value != null)

// TabBar active 는 'home' | 'feed' | 'recommend' | 'mypage' 를 받는다.
// meta.tab 의 'mypage' 는 그대로 매핑.
const tabBarActive = computed<'home' | 'feed' | 'recommend' | 'mypage'>(() => tab.value ?? 'home')

// TabBar 노출 시 콘텐츠 하단 여백 = tabbar-height + safe-area. TabBar 는 md:hidden(모바일 전용)
// 이므로 클리어런스도 모바일에서만(md:pb-0) — 데스크톱 죽은 여백 방지.
const contentClass = computed(() =>
  showTabBar.value
    ? 'pb-[calc(var(--tabbar-height)+max(var(--safe-area-bottom),8px))] md:pb-0'
    : '',
)

// 라우트 변경 시 헤더 동적 상태 초기화 — 페이지 간 stale title/action 누수 방지.
const isInternalMeRoute = ref(false)

watch(
  () => route.fullPath,
  (newFullPath, oldFullPath) => {
    appHeader.reset()
    fabPickerOpen.value = false
    isInternalMeRoute.value = newFullPath.startsWith('/me') && (oldFullPath ? oldFullPath.startsWith('/me') : false)
  },
)

watch(isDesktop, (desktop) => {
  if (desktop) fabPickerOpen.value = false
})

function goToCapture() {
  fabPickerOpen.value = false
  router.push('/capture')
}

function goToStoryCreate() {
  fabPickerOpen.value = false
  router.push('/stories/new')
}
</script>

<template>
  <div class="min-h-dvh">
    <AppHeader v-if="showHeader" />

    <div :class="contentClass">
      <!-- AppHeader teleport 슬롯이 라우트 메타에 맞춰 먼저 바뀌어도 본문이 비지 않도록
           이전/다음 페이지를 동시에 전환한다. key=name??path: query-only 변경(필터 등)엔 전환 미발동. -->
      <RouterView v-slot="{ Component, route: matchedRoute }">
        <Transition
          :css="!isInternalMeRoute"
          enter-active-class="transition duration-[var(--duration-base)] ease-[var(--ease-standard)] motion-reduce:transition-none"
          enter-from-class="translate-y-2 opacity-0 motion-reduce:translate-y-0 motion-reduce:opacity-100"
          leave-active-class="transition duration-[var(--duration-fast)] ease-[var(--ease-standard)] motion-reduce:transition-none"
          leave-to-class="translate-y-1 opacity-0 motion-reduce:translate-y-0 motion-reduce:opacity-100"
        >
          <component :is="Component" :key="matchedRoute.name ?? matchedRoute.path" />
        </Transition>
      </RouterView>
    </div>

    <!-- 고정은 래퍼 div 가 담당 — TabBar 루트는 자체 position:relative(FAB 의 absolute -top-7 기준)라
         fixed 를 TabBar 에 직접 주면 클래스 병합에서 relative 가 이겨 고정이 풀린다. -->
    <div
      v-if="showTabBar"
      class="md:hidden fixed inset-x-0 bottom-0 z-[var(--z-tabbar)]"
    >
      <TabBar :active="tabBarActive">
        <template #fab>
          <Fab
            variant="accent"
            size="lg"
            :ariaLabel="'기록 메뉴 열기'"
            @click="fabPickerOpen = true"
          />
        </template>
      </TabBar>
    </div>

    <BottomSheet
      :open="fabPickerOpen"
      title="무엇을 만들까요?"
      size="sm"
      @close="fabPickerOpen = false"
    >
      <div class="flex flex-col gap-4 pt-1">
        <button
          type="button"
          class="flex min-h-[72px] w-full items-center justify-between rounded-[20px] bg-[var(--color-accent)] px-5 py-4 text-left text-[color:var(--color-text-on-accent)] transition-colors hover:bg-[var(--color-accent-hover)] focus-visible:outline-none focus-visible:shadow-[var(--ring-brand)]"
          @click="goToCapture"
        >
          <div class="flex flex-col gap-1">
            <span class="text-[16px] font-extrabold">끼니 기록</span>
            <span class="text-[12px] font-medium text-white/80">사진 등록 후 AI 분석으로 바로 기록해요</span>
          </div>
          <Icon name="camera-fill" />
        </button>

        <button
          type="button"
          class="flex min-h-[72px] w-full items-center justify-between rounded-[20px] border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-5 py-4 text-left text-[color:var(--color-text)] transition-colors hover:bg-[var(--color-bg-muted)] focus-visible:outline-none focus-visible:shadow-[var(--ring-brand)]"
          @click="goToStoryCreate"
        >
          <div class="flex flex-col gap-1">
            <span class="text-[16px] font-extrabold">스토리 만들기</span>
            <span class="text-[12px] font-medium text-[color:var(--color-text-soft)]">오늘 식단을 짧은 기록으로 묶어볼 수 있어요</span>
          </div>
          <span class="text-[length:var(--font-size-caption)]">바로 만들기</span>
        </button>
      </div>
    </BottomSheet>
  </div>
</template>
