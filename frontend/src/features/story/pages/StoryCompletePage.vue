<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Button, Card } from '@/shared/design-system'
import { storyApi } from '../api'
import StoryCanvas from '../components/StoryCanvas.vue'
import type { Story } from '../types'

const route = useRoute()
const router = useRouter()
const story = ref<Story | null>(null)
const loading = ref(false)
const error = ref<string | null>(null)

const storyId = computed(() => Number(route.params.id))

async function hydrateStory(): Promise<void> {
  if (!Number.isFinite(storyId.value)) {
    error.value = '올바른 스토리 ID가 아닙니다.'
    return
  }

  loading.value = true
  error.value = null

  try {
    story.value = await storyApi.getStory(storyId.value)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '스토리를 불러오지 못했습니다.'
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void hydrateStory()
})
</script>

<template>
  <div class="mx-auto flex w-full max-w-3xl flex-col gap-5 px-4 py-5 md:px-6">
    <Card radius="lg" class="space-y-4 p-5">
      <div class="space-y-1">
        <p class="text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-brand-deep)]">
          STORY COMPLETE
        </p>
        <h1 class="text-[length:var(--font-size-h1)] font-bold text-[color:var(--color-text)]">
          스토리 생성이 완료되었습니다.
        </h1>
      </div>

      <p v-if="loading" class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
        완성된 스토리를 불러오는 중입니다.
      </p>

      <p v-else-if="error" class="text-[length:var(--font-size-body)] text-red-500">
        {{ error }}
      </p>

      <StoryCanvas
        v-else-if="story"
        :photos="story.photos"
        :date-label="story.date"
        :total-kcal="story.nutrition.totalKcal"
        carb-label="CARB"
        protein-label="PROTEIN"
        fat-label="FAT"
      />

      <div class="grid gap-3 md:grid-cols-2">
        <Button size="lg" @click="router.push({ name: 'story-create' })">새 스토리 만들기</Button>
        <Button variant="secondary" size="lg" @click="router.push('/me/stories')">내 스토리 보기</Button>
      </div>
    </Card>
  </div>
</template>
