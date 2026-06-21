<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { BottomSheet, Button } from '@/shared/design-system'
import { storyApi } from '../api'

const route = useRoute()
const router = useRouter()
const deleting = ref(false)
const error = ref<string | null>(null)

const storyId = computed(() => Number(route.params.id))

function closeSheet() {
  void router.push({ name: 'story-library' })
}

function openShare() {
  void router.push(`/me/stories/${storyId.value}/share`)
}

async function handleDelete() {
  if (!Number.isFinite(storyId.value) || deleting.value) return

  const confirmed = window.confirm('이 스토리를 삭제할까요? 삭제 후에는 다시 복구할 수 없습니다.')
  if (!confirmed) return

  deleting.value = true
  error.value = null

  try {
    await storyApi.deleteStory(storyId.value)
    void router.push({ name: 'story-library', query: { refresh: String(Date.now()) } })
  } catch (err) {
    error.value = err instanceof Error ? err.message : '스토리를 삭제하지 못했습니다.'
  } finally {
    deleting.value = false
  }
}
</script>

<template>
  <BottomSheet :open="true" title="스토리 관리" size="sm" @close="closeSheet">
    <div class="flex flex-col gap-3 pt-1">
      <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
        공유하거나 삭제할 작업을 선택하세요.
      </p>

      <p v-if="error" class="text-[length:var(--font-size-caption)] text-red-500">
        {{ error }}
      </p>

      <Button size="lg" @click="openShare">다시 공유</Button>
      <Button variant="secondary" size="lg" :loading="deleting" @click="handleDelete">
        삭제
      </Button>
      <Button variant="ghost" size="lg" :disabled="deleting" @click="closeSheet">닫기</Button>
    </div>
  </BottomSheet>
</template>
