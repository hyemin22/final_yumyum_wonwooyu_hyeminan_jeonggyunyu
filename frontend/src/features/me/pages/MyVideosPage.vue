<script setup lang="ts">
/**
 * 내 영상 (MyVideosV1 / WebMyVideosV1) — 라우트: /me/recipes
 *
 * 명세(my.md#myVideos): 내가 가져온 영상 카드 목록 + import status 배지.
 * saved와 동형 — 독립 back 페이지(허브에서 push) + cursor 무한 스크롤.
 * 정렬 미지원(API.md §8은 cursor·limit만), 최신순 고정.
 * GET /me/recipes는 BE 미구현 → MSW 모킹. live/review 카드만 상세(/recipes/:id) 진입,
 * processing/failed는 진입 불가(아직 게시 전·실패). "＋ 영상 가져오기"는 #23(import) → 준비중.
 */
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useIntersectionObserver } from '@vueuse/core'
import { meService, type MyVideoListItem } from '../api'
import { useCursorList } from '@/shared/composables/useCursorList'
import { Button } from '@/shared/design-system'
import RecipeCard from '@/features/recipe/components/RecipeCard.vue'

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
</script>

<template>
  <main class="w-full bg-[var(--color-bg)] px-5 pt-4 md:mx-auto md:max-w-screen-xl md:px-8">
    <!-- 영상 가져오기 진입점 — import 플로우(#23) 미구현이라 준비중 placeholder. -->
    <div class="flex">
      <Button
        variant="secondary"
        size="sm"
        disabled
        aria-disabled="true"
        title="준비중"
        class="ml-auto"
      >
        ＋ 영상 가져오기 (준비중)
      </Button>
    </div>

    <div aria-live="polite">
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

    <div v-if="items.length" class="mt-4 grid grid-cols-2 gap-3 md:grid-cols-3 lg:grid-cols-4">
      <RecipeCard
        v-for="video in items"
        :key="video.id"
        :recipe="video"
        :status="video.status"
        @click="openVideo(video)"
      />
    </div>

    <div v-if="nextCursor" ref="sentinel" class="h-px" aria-hidden="true" />
    <p
      v-if="loading && items.length"
      aria-live="polite"
      class="py-4 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
    >
      더 불러오는 중…
    </p>
  </main>
</template>
