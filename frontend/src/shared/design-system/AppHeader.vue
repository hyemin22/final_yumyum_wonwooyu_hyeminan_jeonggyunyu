<script setup lang="ts">
/**
 * 영속 앱 헤더 (#9). AppLayout 안에서 1회 mount 되어 네비게이션마다 언마운트되지 않는다.
 *
 * - 반응형은 CSS `md:` 만 사용(JS 분기 금지 — 첫 페인트 깜빡임 방지).
 * - 모바일: meta.variant(home/back/title) 로 구성.
 * - 데스크톱: HomePage 웹 헤더를 그대로 포팅(로고/네비/검색필/액션버튼/아바타). nav active 는
 *   하드코딩(홈) 대신 현재 라우트에서 파생.
 * - useAppHeader teleport 타겟을 항상 DOM 에 유지(가시성은 CSS 로 제어, v-if 금지).
 * - useAppHeader 의 동적 title 이 meta.title 을 override(C6 RecipeDetail 대비).
 */
import { computed } from 'vue'
import { storeToRefs } from 'pinia'
import { useRoute, useRouter } from 'vue-router'
import snapeatMark from '@/assets/brand/snapeat-mark.png'
import { useMeStore } from '@/features/me/store'
import UserAvatar from '@/features/me/components/UserAvatar.vue'
import Icon from './Icon.vue'
import {
  useAppHeader,
  APP_HEADER_SLOT_ID,
  APP_HEADER_SEARCH_SLOT_ID,
  APP_HEADER_SEARCH_SLOT_DESKTOP_ID,
} from '@/shared/composables/useAppHeader'

const route = useRoute()
const router = useRouter()

// 웹 헤더 우측 아바타 — HomePage 와 동일 소스(me store). 추가 fetch 없음.
const { nickname, avatarUrl } = storeToRefs(useMeStore())

const { title: dynamicTitle } = useAppHeader()

// 동적 title(useAppHeader) 이 meta.title 을 override.
const title = computed(() => dynamicTitle.value ?? route.meta.title ?? '')
// 모바일 헤더 바는 meta.variant 가 있을 때만 렌더(opt-in). 데스크톱 웹 바는 chrome:true 면 항상.
// Home: chrome:true(웹 바) + variant 없음(모바일 헤더 없음, 프로토타입 준수).
const hasVariant = computed(() => route.meta.variant != null)
const variant = computed(() => route.meta.variant ?? 'title')
const showSearch = computed(() => route.meta.search === true)
// 검색 페이지(C7 FeedSearch): 모바일 바를 검색 폼 teleport 영역으로 대체.
// 페이지가 자체 뒤로/입력/검색을 폼으로 주입하므로 셸 뒤로·제목·🔍 네비는 미렌더.
const isSearchPage = computed(() => variant.value === 'back' && route.meta.search === true)

// nav active — HomePage 의 하드코딩(홈) 대신 현재 라우트의 meta.tab 에서 파생.
const activeTab = computed(() => route.meta.tab)

function onBack() {
  if (route.meta.backTo) router.push(route.meta.backTo)
  else router.back()
}
</script>

<template>
  <header class="sticky top-0 z-[var(--z-header)] bg-[var(--color-bg-surface)]">
    <!-- ─────────────────────────── 모바일 ─────────────────────────── -->
    <!-- teleport 타겟 슬롯(검색·⚙)이 라우트 전환 중 먼저 사라지면 target-not-found/
         moveTeleport 크래시가 난다. 두 모바일 바를 항상 DOM 에 두고 가시성만 v-show 로
         제어 — AppHeader 가 마운트된 동안 슬롯은 절대 제거되지 않는다(불변식 6: v-if 금지). -->
    <!-- 검색 바(C7 FeedSearch): 바 전체가 페이지 폼 teleport 영역. 셸 뒤로·제목·🔍 미렌더
         — 페이지가 자체 뒤로/입력/검색을 폼으로 주입한다. -->
    <div
      v-show="isSearchPage"
      class="md:hidden flex h-14 items-center gap-2 border-b border-[var(--color-border)] px-4"
    >
      <div :id="APP_HEADER_SEARCH_SLOT_ID" class="flex-1 min-w-0" />
    </div>

    <!-- 일반 바: meta.variant 가 있고 검색 페이지가 아닐 때 표시(Home 처럼 variant 없으면 숨김). -->
    <div
      v-show="hasVariant && !isSearchPage"
      class="md:hidden flex h-14 items-center gap-2 border-b border-[var(--color-border)] px-4"
    >
      <!-- back: 뒤로가기 버튼 (meta.backTo || router.back()) -->
      <button
        v-if="variant === 'back'"
        type="button"
        aria-label="뒤로"
        class="-ml-1 shrink-0 rounded-full p-1 text-[color:var(--color-text)] transition-all duration-150 hover:bg-[var(--color-bg-muted)] active:scale-90"
        @click="onBack"
      >
        <Icon name="back" class="text-[20px]" />
      </button>

      <h1
        class="min-w-0 flex-1 truncate text-[length:var(--font-size-body)] font-extrabold text-[color:var(--color-text)]"
        :class="variant === 'title' ? 'text-center' : ''"
      >
        {{ title }}
      </h1>

      <!-- 우측 액션 영역: 검색 아이콘(meta.search) + 페이지 주입 teleport 슬롯(MyHub ⚙). -->
      <div class="flex shrink-0 items-center gap-1">
        <button
          v-if="showSearch && !isSearchPage"
          type="button"
          aria-label="검색"
          class="rounded-full p-1 text-[color:var(--color-text)] transition-all duration-150 hover:bg-[var(--color-bg-muted)] active:scale-90"
          @click="router.push('/feed/search')"
        >
          <Icon name="search" class="text-[20px]" />
        </button>
        <div :id="APP_HEADER_SLOT_ID" class="contents" />
      </div>
    </div>

    <!-- ─────────────────────────── 웹 ─────────────────────────── -->
    <div
      class="hidden md:flex h-16 items-center gap-6 border-b border-[var(--color-border)] px-8"
    >
      <RouterLink to="/home" aria-label="홈으로" class="flex items-center gap-2">
        <img
          :src="snapeatMark"
          alt=""
          aria-hidden="true"
          class="size-7 rounded-[var(--radius-sm)]"
        />
        <span class="text-[length:var(--font-size-body)] font-extrabold leading-none text-[color:var(--color-text)]">SnapEat</span>
      </RouterLink>
      <nav class="flex gap-5 text-[length:var(--font-size-label)] font-semibold">
        <RouterLink
          to="/feed"
          class="transition-colors duration-150"
          :class="
            activeTab === 'feed'
              ? 'text-[color:var(--color-brand-deep)]'
              : 'text-[color:var(--color-text-soft)] hover:text-[color:var(--color-text)]'
          "
          >레시피</RouterLink
        >
        <RouterLink
          to="/recommend"
          class="transition-colors duration-150"
          :class="
            activeTab === 'recommend'
              ? 'text-[color:var(--color-brand-deep)]'
              : 'text-[color:var(--color-text-soft)] hover:text-[color:var(--color-text)]'
          "
          >추천</RouterLink
        >
      </nav>
      <!-- 비검색 페이지: 검색 진입점 pill 버튼. 검색 페이지에서는 숨기고 실제 슬롯이 자리를 차지.
           teleport 타겟 슬롯은 항상 DOM 에 존재해야 하므로 v-if 금지(불변식 6). -->
      <button
        v-show="!isSearchPage"
        type="button"
        aria-label="레시피 검색"
        class="ml-4 flex flex-1 items-center gap-2 rounded-[var(--radius-pill)] bg-[var(--color-bg-muted)] px-4 py-2 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)] transition-colors hover:bg-[var(--color-border-soft)] focus-visible:outline-none focus-visible:shadow-[var(--ring-brand)] cursor-text"
        @click="router.push('/feed/search')"
      >
        <Icon name="search" />
        <span>레시피 검색</span>
      </button>
      <!-- 검색 페이지(C7 FeedSearch): FeedSearchPage 가 검색 폼을 여기로 teleport.
           v-show 로 비검색 페이지에서 collapse — 슬롯은 항상 DOM 에 유지(불변식 6). -->
      <div
        v-show="isSearchPage"
        :id="APP_HEADER_SEARCH_SLOT_DESKTOP_ID"
        class="ml-4 flex-1 min-w-0"
      />
      <div class="flex items-center gap-2">
        <button
          type="button"
          class="inline-flex items-center gap-1 rounded-[var(--radius-pill)] bg-[var(--color-accent)] px-3 py-2 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-on-accent)] shadow-[var(--shadow-accent)] transition-all duration-150 hover:bg-[var(--color-accent-hover)] hover:-translate-y-0.5 active:scale-95 focus-visible:outline-none focus-visible:shadow-[var(--ring-brand)]"
          @click="router.push('/capture')"
        >
          <Icon name="plus" /><span>끼니 기록</span>
        </button>
        <button
          type="button"
          class="inline-flex items-center gap-1 rounded-[var(--radius-pill)] border border-[var(--color-border)] px-3 py-2 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)] transition-all duration-150 hover:bg-[var(--color-bg-muted)] hover:-translate-y-0.5 active:scale-95 focus-visible:outline-none focus-visible:shadow-[var(--ring-brand)]"
          @click="router.push('/me/videos/import')"
        >
          <Icon name="plus" /><span>레시피 영상</span>
        </button>
        <button
          type="button"
          class="inline-flex items-center gap-1 rounded-[var(--radius-pill)] border border-[var(--color-border)] px-3 py-2 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)] transition-all duration-150 hover:bg-[var(--color-bg-muted)] hover:-translate-y-0.5 active:scale-95 focus-visible:outline-none focus-visible:shadow-[var(--ring-brand)]"
          @click="router.push('/stories/new')"
        >
          <Icon name="sparkle" /><span>스토리 만들기</span>
        </button>
      </div>

      <!-- 우측 끝 프로필 아바타 → 마이 허브(/me) 진입점 (프로토타입 WebV4 공통 헤더) -->
      <RouterLink
        to="/me"
        aria-label="마이"
        class="shrink-0 rounded-full transition-shadow hover:ring-2 hover:ring-[var(--color-border)]"
      >
        <UserAvatar :nickname="nickname" :avatar-url="avatarUrl" size="sm" />
      </RouterLink>
    </div>
  </header>
</template>
