<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useIntersectionObserver } from '@vueuse/core'
import { Button } from '@/shared/design-system'
import { meService, type MyVideoListItem } from '../api'
import { useCursorList } from '@/shared/composables/useCursorList'
import MyProfileTabs from '@/features/me/components/MyProfileTabs.vue'
import MyHubSidebar from '@/features/me/components/MyHubSidebar.vue'
import { createMySidebarStats } from '@/features/me/components/mySidebarStats'
import MyBreadcrumb from '@/features/me/components/MyBreadcrumb.vue'

const router = useRouter()
const { items, nextCursor, loading, error, initialized, reload, loadMore } =
  useCursorList<MyVideoListItem>((cursor) => meService.getMyRecipes({ cursor }))

const sentinel = ref<HTMLElement | null>(null)
const sidebarStats = createMySidebarStats({ videos: 12 })
const skeletonItems = Array.from({ length: 8 }, (_, index) => index)

const MOBILE_SUBTITLE = '내 영상 12편 · 총 조회 412'
const WEB_SUBTITLE = '총 12편 · 분석중 2편'

onMounted(reload)

useIntersectionObserver(sentinel, (entries) => {
  if (entries.some((entry) => entry.isIntersecting)) loadMore()
})

function openVideo(video: MyVideoListItem) {
  if (video.status === 'live' || video.status === 'review') {
    router.push(`/recipes/${video.id}`)
  }
}

function goImport() {
  router.push('/me/videos/import')
}
</script>

<template>
  <div class="bg-[var(--color-bg)] md:hidden">
    <main class="px-5 pt-6 pb-24">
      <MyProfileTabs active="videos" :subtitle="MOBILE_SUBTITLE" />

      <Button variant="primary" size="lg" class="mt-5 w-full" @click="goImport">
        + 영상 가져오기(링크)
      </Button>

      <div class="mt-3 flex justify-end">
        <button
          type="button"
          disabled
          class="rounded-[var(--radius-pill)] border border-[var(--color-border)] bg-white px-4 py-2 text-[length:var(--font-size-label)] font-bold"
        >
          정렬 최근 저장순
        </button>
      </div>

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
          유튜브 링크로 영상을 가져와 레시피를 만들어 보세요.
        </p>
      </template>

      <p
        v-else-if="loading && !items.length"
        class="mt-10 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
      >
        불러오는 중...
      </p>

      <section v-else class="mt-4 space-y-4">
        <article
          v-for="video in items"
          :key="video.id"
          class="flex gap-3"
          @click="openVideo(video)"
        >
          <div class="relative size-24 shrink-0 overflow-hidden rounded-[var(--radius-sm)] bg-[#d7c89f]">
            <img
              v-if="video.thumbnail_url"
              :src="video.thumbnail_url"
              :alt="video.title"
              class="size-full object-cover"
            />
            <span
              class="absolute bottom-1 right-1 rounded bg-black/70 px-1.5 py-0.5 text-[10px] font-bold text-white"
            >
              --
            </span>
          </div>
          <div class="min-w-0 py-1">
            <p class="truncate font-bold text-[color:var(--color-text)]">{{ video.title }}</p>
            <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
              {{ video.source }} · {{ video.kcal ?? '-' }}kcal · {{ video.cook_minutes ?? '-' }}분
            </p>
          </div>
        </article>
      </section>

      <div v-if="error && !items.length" class="mt-3 flex justify-center">
        <Button variant="secondary" size="sm" @click="reload()">다시 시도</Button>
      </div>

      <div v-if="nextCursor" ref="sentinel" class="h-px" aria-hidden="true" />

      <p
        v-if="loading && items.length"
        aria-live="polite"
        class="py-4 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
      >
        더 불러오는 중...
      </p>
    </main>
  </div>

  <div class="hidden bg-[var(--color-bg)] md:block">
    <main class="mx-auto grid max-w-screen-xl grid-cols-[220px_minmax(0,1fr)]">
      <MyHubSidebar active="videos" :stats="sidebarStats" />

      <section class="px-8 py-8">
        <header class="mb-5 flex items-start justify-between gap-4">
          <div>
            <MyBreadcrumb :crumbs="[{ label: '마이', to: '/me' }, { label: '내 영상' }]" class="hidden mb-3 md:block" />
            <h1 class="text-[28px] font-extrabold text-[color:var(--color-text)]">내 영상</h1>
            <p class="mt-1 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
              {{ initialized ? `총 ${items.length}편` : WEB_SUBTITLE }}
            </p>
          </div>

          <div class="flex items-center gap-2">
            <button
              type="button"
              disabled
              class="inline-flex items-center gap-1.5 rounded-full border border-[var(--color-border)] px-3 py-1.5 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]"
            >
              정렬 <span class="font-semibold text-[color:var(--color-text)]">최근 저장순</span>
              <span aria-hidden="true">⌄</span>
            </button>
            <Button variant="secondary" size="sm" disabled>편집</Button>
            <Button variant="primary" size="sm" @click="goImport">+ 영상 가져오기</Button>
          </div>
        </header>

        <p
          v-if="error && !items.length"
          class="mt-10 text-center text-[color:var(--color-text-soft)]"
        >
          내 영상을 불러오지 못했습니다.
        </p>

        <p
          v-else-if="loading && !items.length"
          class="mt-10 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
        >
          불러오는 중...
        </p>

        <template v-else-if="initialized && !loading && !items.length">
          <p class="mt-10 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
            아직 가져온 영상이 없어요.
          </p>
          <p class="mt-1 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
            유튜브 링크로 영상을 가져와 레시피를 만들어 보세요.
          </p>
        </template>

        <section v-else class="grid grid-cols-2 gap-4 lg:grid-cols-3 xl:grid-cols-4">
          <article
            v-for="video in items"
            :key="video.id"
            class="relative overflow-hidden rounded-[var(--radius-md)] bg-white shadow-sm"
            @click="openVideo(video)"
          >
            <div
              class="relative aspect-[4/3] bg-[#d7c89f]"
              :class="video.status === 'processing' ? 'bg-[#858277]' : ''"
            >
              <img
                v-if="video.thumbnail_url"
                :src="video.thumbnail_url"
                :alt="video.title"
                class="size-full object-cover"
              />
              <span
                v-if="video.status === 'processing'"
                class="absolute left-2 top-2 rounded-[var(--radius-xs)] bg-[var(--color-accent)] px-2 py-1 text-[10px] font-bold text-white"
              >
                AI 분석중
              </span>
              <span
                class="absolute bottom-2 right-2 rounded bg-black/70 px-2 py-1 text-[length:var(--font-size-caption)] font-bold text-white"
              >
                --
              </span>
              <button
                v-if="video.status === 'live' || video.status === 'review'"
                type="button"
                class="absolute right-2 top-2 rounded bg-black/60 px-2 py-1 text-xs text-white hover:bg-black/80"
                :aria-label="`${video.title} 편집`"
                @click.stop="router.push(`/me/videos/${video.id}/edit`)"
              >
                ✎ 편집
              </button>
            </div>
            <div class="p-4">
              <p class="truncate font-bold text-[color:var(--color-text)]">{{ video.title }}</p>
              <p class="mt-1 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
                {{ video.source }} · {{ video.kcal ?? '-' }}kcal · {{ video.cook_minutes ?? '-' }}분
              </p>
            </div>
          </article>

          <template v-if="loading && !items.length">
            <article
              v-for="item in skeletonItems"
              :key="item"
              class="aspect-[4/5] rounded-[var(--radius-md)] bg-[#d7c89f]"
            />
          </template>
        </section>

        <div v-if="error && !items.length" class="mt-3 flex justify-center">
          <Button variant="secondary" size="sm" @click="reload()">다시 시도</Button>
        </div>

        <div v-if="nextCursor" ref="sentinel" class="h-px" aria-hidden="true" />

        <p
          v-if="loading && items.length"
          aria-live="polite"
          class="py-4 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
        >
          더 불러오는 중...
        </p>
      </section>
    </main>
  </div>
</template>
