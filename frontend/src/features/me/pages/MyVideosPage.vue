<script setup lang="ts">
/**
 * 내 영상 (MyVideosV1 / WebMyVideosV1) — 라우트: /me/recipes
 *
 * 명세(my.md#myVideos): 마이 허브 탭 화면(프로필 헤더 + 가로 탭/웹 사이드바 크롬 동거).
 * 모바일 = 가로 카드 1열, 웹 = 사이드바 + 카드 그리드. cursor 무한 스크롤.
 * 정렬 미지원(API.md §8은 cursor·limit만) → "최근 저장순" 단일·비활성.
 * GET /me/recipes는 BE 미구현 → MSW 모킹. live/review 카드만 상세(/recipes/:id) 진입,
 * processing/failed는 진입 불가. "＋ 영상 가져오기"는 #23(import) → 준비중.
 * 프로필 집계(12편·총 저장 412·🔥32일·카운트·분석중 N)는 BE 미보유 → 프로토타입 더미.
 */
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useIntersectionObserver } from '@vueuse/core'
import { meService, type MyVideoListItem } from '../api'
import { useCursorList } from '@/shared/composables/useCursorList'
import { Button } from '@/shared/design-system'
import RecipeCard from '@/features/recipe/components/RecipeCard.vue'
import MyProfileTabs from '@/features/me/components/MyProfileTabs.vue'
import MyHubSidebar from '@/features/me/components/MyHubSidebar.vue'

const router = useRouter()

const { items, nextCursor, loading, error, initialized, reload, loadMore } =
  useCursorList<MyVideoListItem>((cursor) => meService.getMyRecipes({ cursor }))

onMounted(reload)

// live/review만 게시된 레시피 → 상세 진입. processing/failed는 아직 진입 대상 아님.
function openVideo(video: MyVideoListItem) {
  if (video.status === 'live' || video.status === 'review') {
    router.push(`/recipes/${video.id}`)
  }
}

const sentinel = ref<HTMLElement | null>(null)
useIntersectionObserver(sentinel, (entries) => {
  if (entries.some((e) => e.isIntersecting)) loadMore()
})

// BE 미보유 프로필 집계 — 프로토타입 더미(캡쳐 픽셀 일치, my.md#myVideos).
const MOBILE_SUBTITLE = '내 영상 12편 · 총 저장 412'
const WEB_SUBTITLE = '총 12편 · 분석중 2편'
const SIDEBAR_STATS = {
  handle: '@nyamnyam_lover',
  streak: 32,
  counts: { photos: 96, saved: 48, videos: 12, story: 24 },
  showProfileEdit: true,
  showSettings: true,
}
</script>

<template>
  <!-- ─────────────────────────── 모바일 ─────────────────────────── -->
  <div class="md:hidden bg-[var(--color-bg)]">
    <main class="px-5 pt-6">
      <MyProfileTabs active="videos" :subtitle="MOBILE_SUBTITLE" />

      <!-- 영상 가져오기 진입점 — import 플로우(#23) 미구현이라 준비중 placeholder. -->
      <Button
        variant="primary"
        size="lg"
        disabled
        aria-disabled="true"
        title="준비중"
        class="mt-5 w-full"
      >
        ＋ 영상 가져오기 (링크)
      </Button>

      <!-- 정렬: API 미지원 → 최근 저장순 단일·비활성. -->
      <div class="mt-3 flex justify-end">
        <button
          type="button"
          disabled
          title="정렬은 준비 중이에요"
          aria-label="정렬: 최근 저장순 (준비중)"
          class="inline-flex items-center gap-1.5 rounded-full border border-[var(--color-border)] px-3 py-1.5 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]"
        >
          정렬 <span class="font-semibold text-[color:var(--color-text)]">최근 저장순</span>
          <span aria-hidden="true">▾</span>
        </button>
      </div>

      <div v-if="items.length" class="mt-4 flex flex-col gap-3">
        <RecipeCard
          v-for="video in items"
          :key="video.id"
          layout="list"
          :recipe="video"
          :status="video.status"
          @click="openVideo(video)"
        />
      </div>
    </main>
  </div>

  <!-- ─────────────────────────── 웹 ─────────────────────────── -->
  <div class="hidden md:block bg-[var(--color-bg)]">
    <main class="px-8 py-8">
      <div class="mx-auto grid max-w-screen-xl grid-cols-[260px_minmax(0,1fr)] gap-6">
        <MyHubSidebar active="videos" :stats="SIDEBAR_STATS" />

        <div>
          <header class="flex flex-wrap items-end justify-between gap-3">
            <div>
              <h1 class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
                내 영상
              </h1>
              <p class="mt-0.5 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
                {{ WEB_SUBTITLE }}
              </p>
            </div>
            <div class="flex items-center gap-2">
              <button
                type="button"
                disabled
                title="정렬은 준비 중이에요"
                aria-label="정렬: 최근 저장순 (준비중)"
                class="inline-flex items-center gap-1.5 rounded-full border border-[var(--color-border)] px-3 py-1.5 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]"
              >
                정렬 <span class="font-semibold text-[color:var(--color-text)]">최근 저장순</span>
                <span aria-hidden="true">▾</span>
              </button>
              <Button variant="primary" size="sm" disabled aria-disabled="true" title="준비중">
                ＋ 영상 가져오기
              </Button>
            </div>
          </header>

          <div v-if="items.length" class="mt-4 grid grid-cols-2 gap-4 lg:grid-cols-3">
            <RecipeCard
              v-for="video in items"
              :key="video.id"
              :recipe="video"
              :status="video.status"
              @click="openVideo(video)"
            />
          </div>
        </div>
      </div>
    </main>
  </div>

  <!-- ─────────────────────── 공통 상태 + 무한 스크롤 ─────────────────────── -->
  <div aria-live="polite" class="px-5 md:px-8">
    <p
      v-if="error && !items.length"
      class="mt-10 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
    >
      내 영상을 불러오지 못했습니다.
    </p>
    <template v-else-if="initialized && !loading && !items.length">
      <p class="mt-10 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
        아직 가져온 영상이 없어요.
      </p>
      <p class="mt-1 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
        영상 가져오기는 곧 추가될 예정이에요.
      </p>
    </template>
    <p
      v-else-if="loading && !items.length"
      class="mt-10 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
    >
      불러오는 중…
    </p>
  </div>

  <div v-if="error && !items.length" class="mt-3 flex justify-center">
    <Button variant="secondary" size="sm" @click="reload()">다시 시도</Button>
  </div>

  <div v-if="nextCursor" ref="sentinel" class="h-px" aria-hidden="true" />
  <p
    v-if="loading && items.length"
    aria-live="polite"
    class="py-4 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
  >
    더 불러오는 중…
  </p>
</template>
