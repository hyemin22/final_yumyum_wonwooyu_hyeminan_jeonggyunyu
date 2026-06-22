<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import MyProfileTabs from '@/features/me/components/MyProfileTabs.vue'
import MyHubSidebar from '@/features/me/components/MyHubSidebar.vue'
import { createMySidebarStats } from '@/features/me/components/mySidebarStats'
import { getHomeMeals } from '@/features/home/api'
import type { Meal } from '@/features/capture/types'

const isLoading = ref(true)
const error = ref<string | null>(null)
const meals = ref<Meal[]>([])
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
const totalCount = computed(() => photos.value.length)
const sidebarStats = computed(() => createMySidebarStats({ photos: totalCount.value || 96 }))

function todayDateStr(): string {
  const d = new Date()
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

async function loadPhotos() {
  isLoading.value = true
  error.value = null
  try {
    meals.value = await getHomeMeals(todayDateStr())
  } catch (err) {
    error.value = err instanceof Error ? err.message : '사진을 불러오지 못했습니다.'
  } finally {
    isLoading.value = false
  }
}

onMounted(loadPhotos)
</script>

<template>
  <div class="bg-[var(--color-bg)] md:hidden">
    <main class="px-4 pt-6 pb-24">
      <MyProfileTabs active="photos" />
      <div class="mt-4 flex items-center justify-between text-[length:var(--font-size-label)]">
        <span class="text-[color:var(--color-text-soft)]">최근순</span>
        <span class="font-bold text-[color:var(--color-accent-hover)]">{{ totalCount || 96 }}장</span>
      </div>

      <p v-if="error" class="mt-6 text-[length:var(--font-size-label)] text-red-500">{{ error }}</p>
      <section class="mt-3 grid grid-cols-3 gap-1.5">
        <article
          v-for="photo in photos"
          :key="photo.id"
          class="overflow-hidden rounded-[var(--radius-sm)] bg-[#d7c89f]"
        >
          <img :src="photo.image" :alt="photo.title" class="aspect-square w-full object-cover" />
        </article>
        <template v-if="isLoading || !photos.length">
          <article
            v-for="item in skeletonItems"
            :key="item"
            class="aspect-square rounded-[var(--radius-sm)] bg-[#d7c89f]"
          />
        </template>
      </section>
    </main>
  </div>

  <div class="hidden bg-[var(--color-bg)] md:block">
    <main class="mx-auto grid max-w-screen-xl grid-cols-[220px_minmax(0,1fr)]">
      <MyHubSidebar active="photos" :stats="sidebarStats" />

      <section class="px-8 py-8">
        <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
          마이 · 내 사진
        </p>
        <h1 class="mt-1 text-[28px] font-extrabold text-[color:var(--color-text)]">내 사진</h1>
        <p class="mt-1 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
          총 {{ totalCount || 96 }}장 · 최근순
        </p>

        <p v-if="error" class="mt-6 text-[length:var(--font-size-label)] text-red-500">{{ error }}</p>
        <section class="mt-5 grid grid-cols-4 gap-3 lg:grid-cols-5 xl:grid-cols-6">
          <article
            v-for="photo in photos"
            :key="photo.id"
            class="group overflow-hidden rounded-[var(--radius-md)] bg-[#d7c89f]"
          >
            <img
              :src="photo.image"
              :alt="photo.title"
              class="aspect-square w-full object-cover transition duration-300 group-hover:scale-105"
            />
          </article>
          <template v-if="isLoading || !photos.length">
            <article
              v-for="item in skeletonItems"
              :key="item"
              class="aspect-square rounded-[var(--radius-md)] bg-[#d7c89f]"
            />
          </template>
        </section>
      </section>
    </main>
  </div>
</template>
