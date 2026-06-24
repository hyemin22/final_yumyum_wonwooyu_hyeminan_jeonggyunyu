<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { useRouter } from 'vue-router'
import MyProfileTabs from '@/features/me/components/MyProfileTabs.vue'
import MyHubSidebar from '@/features/me/components/MyHubSidebar.vue'
import MyBreadcrumb from '@/features/me/components/MyBreadcrumb.vue'
import { getHomeMeals } from '@/features/home/api'
import type { MealListItem } from '@/features/home/types'
import { useMeStore } from '@/features/me/store'

const router = useRouter()
const meStore = useMeStore()
const { sidebarStats } = storeToRefs(meStore)

const LOOKBACK_DAYS = 14

const isLoading = ref(true)
const error = ref<string | null>(null)
const meals = ref<MealListItem[]>([])
const skeletonItems = Array.from({ length: 24 }, (_, index) => index)

const photos = computed(() =>
  meals.value
    .filter((meal) => meal.photoUrl)
    .map((meal) => ({
      id: meal.id,
      title: meal.slotLabelKo,
      time: meal.eatenAtHHMM,
      image: meal.photoUrl as string,
    })),
)

// 헤더 표시 카운트 — /me/summary 실제 값 우선, 로드 전에는 현재 그리드 길이로 폴백
const displayCount = computed(() => meStore.summary?.photo_count ?? photos.value.length)
const hasEmptyState = computed(() => !isLoading.value && !error.value && photos.value.length === 0)

function dateStrFromOffset(offset: number): string {
  const date = new Date()
  date.setDate(date.getDate() - offset)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

async function loadPhotos() {
  isLoading.value = true
  error.value = null

  try {
    // 전용 사진 목록 API가 없어 최근 N일의 /meals?date=YYYY-MM-DD 응답을 순회해 임시로 사진 목록을 구성한다.
    const responses = await Promise.allSettled(
      Array.from({ length: LOOKBACK_DAYS }, (_, index) => getHomeMeals(dateStrFromOffset(index))),
    )
    meals.value = responses
      .filter((result): result is PromiseFulfilledResult<MealListItem[]> => result.status === 'fulfilled')
      .flatMap((result) => result.value)

    if (meals.value.length === 0 && responses.every((result) => result.status === 'rejected')) {
      throw new Error('??? ???? ?????.')
    }
  } catch (err) {
    error.value = err instanceof Error ? err.message : '사진을 불러오지 못했습니다.'
  } finally {
    isLoading.value = false
  }
}

onMounted(() => {
  void loadPhotos()
  void meStore.loadSummary()
})
</script>

<template>
  <div class="bg-[var(--color-bg)] md:hidden">
    <main class="px-4 pt-6 pb-24">
      <MyProfileTabs active="photos" />
      <div class="mt-4 flex items-center justify-between text-[length:var(--font-size-label)]">
        <span class="text-[color:var(--color-text-soft)]">최근순</span>
        <span class="font-bold text-[color:var(--color-accent-hover)]">{{ displayCount }}장</span>
      </div>

      <p v-if="error" class="mt-6 text-[length:var(--font-size-label)] text-red-500">{{ error }}</p>

      <section v-else-if="isLoading" class="mt-3 grid grid-cols-3 gap-1.5">
        <article
          v-for="item in skeletonItems"
          :key="item"
          class="aspect-square rounded-[var(--radius-sm)] bg-[#d7c89f]"
        />
      </section>

      <section
        v-else-if="hasEmptyState"
        class="mt-6 rounded-[var(--radius-lg)] border border-[var(--color-border)] bg-white px-5 py-8 text-center"
      >
        <p class="text-[length:var(--font-size-body)] font-bold text-[color:var(--color-text)]">
          아직 불러올 사진이 없어요.
        </p>
        <p class="mt-2 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
          최근 {{ LOOKBACK_DAYS }}일 안에 기록한 끼니 사진이 여기 모여요.
        </p>
      </section>

      <section v-else class="mt-3 grid grid-cols-3 gap-1.5">
        <article
          v-for="photo in photos"
          :key="`${photo.id}-${photo.time}`"
          role="button"
          tabindex="0"
          class="cursor-pointer overflow-hidden rounded-[var(--radius-sm)] bg-[#d7c89f] hover:opacity-90 hover:scale-[1.02] transition-all duration-150"
          @click="router.push('/meals/' + photo.id)"
          @keydown.enter="router.push('/meals/' + photo.id)"
        >
          <img :src="photo.image" :alt="photo.title" class="aspect-square w-full object-cover" />
        </article>
      </section>
    </main>
  </div>

  <div class="hidden bg-[var(--color-bg)] md:block">
    <main class="mx-auto grid max-w-screen-xl grid-cols-[220px_minmax(0,1fr)]">
      <MyHubSidebar active="photos" :stats="sidebarStats" />

      <section class="px-8 py-8">
        <MyBreadcrumb :crumbs="[{ label: '마이', to: '/me' }, { label: '내 사진' }]" class="hidden mb-3 md:block" />
        <h1 class="mt-1 text-[28px] font-extrabold text-[color:var(--color-text)]">내 사진</h1>
        <p class="mt-1 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
          총 {{ displayCount }}장 · 최근순
        </p>

        <p v-if="error" class="mt-6 text-[length:var(--font-size-label)] text-red-500">{{ error }}</p>

        <section v-else-if="isLoading" class="mt-5 grid grid-cols-4 gap-3 lg:grid-cols-5 xl:grid-cols-6">
          <article
            v-for="item in skeletonItems"
            :key="item"
            class="aspect-square rounded-[var(--radius-md)] bg-[#d7c89f]"
          />
        </section>

        <section
          v-else-if="hasEmptyState"
          class="mt-6 rounded-[var(--radius-lg)] border border-[var(--color-border)] bg-white px-6 py-12 text-center"
        >
          <p class="text-[length:var(--font-size-body)] font-bold text-[color:var(--color-text)]">
            아직 불러올 사진이 없어요.
          </p>
          <p class="mt-2 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
            최근 {{ LOOKBACK_DAYS }}일의 끼니 사진을 이 화면에서 확인할 수 있어요.
          </p>
        </section>

        <section v-else class="mt-5 grid grid-cols-4 gap-3 lg:grid-cols-5 xl:grid-cols-6">
          <article
            v-for="photo in photos"
            :key="`${photo.id}-${photo.time}`"
            role="button"
            tabindex="0"
            class="group cursor-pointer overflow-hidden rounded-[var(--radius-md)] bg-[#d7c89f] hover:opacity-90 hover:scale-[1.02] transition-all duration-150"
            @click="router.push('/meals/' + photo.id)"
            @keydown.enter="router.push('/meals/' + photo.id)"
          >
            <img
              :src="photo.image"
              :alt="photo.title"
              class="aspect-square w-full object-cover transition duration-300 group-hover:scale-105"
            />
          </article>
        </section>
      </section>
    </main>
  </div>
</template>
