<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Button, Card } from '@/shared/design-system'
import { useDeviceLayout } from '@/shared/composables/useDeviceLayout'
import StoryPhotoGrid from '../components/StoryPhotoGrid.vue'
import { useStoryDraft } from '../composables/useStoryDraft'

const router = useRouter()
const { isDesktop } = useDeviceLayout()
const draftStore = useStoryDraft()

const selectedCount = computed(() => draftStore.draft.value.selectedPhotoIds.length)
const isSelectionFull = computed(() => selectedCount.value >= 3)
const isEmpty = computed(() => draftStore.photoSources.value.length === 0)

function closePicker() {
  void router.push({ name: 'story-create' })
}

function goNext() {
  if (selectedCount.value === 0) return
  void router.push({ name: 'story-draft-share' })
}

onMounted(() => {
  if (isDesktop.value) {
    void router.replace({ name: 'story-create' })
  }
})
</script>

<template>
  <Card radius="lg" class="space-y-4 p-5">
    <div class="flex items-start justify-between gap-3">
      <div>
        <h2 class="text-[length:var(--font-size-h2)] font-bold text-[color:var(--color-text)]">
          끼니 사진 선택
        </h2>
        <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
          최대 3장까지 선택되며, 누른 순서가 스토리 배치 순서가 됩니다.
        </p>
      </div>
      <Button variant="ghost" @click="closePicker">닫기</Button>
    </div>

    <p
      v-if="draftStore.loadingSources.value"
      class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
    >
      사진 목록을 불러오는 중입니다.
    </p>

    <Card
      v-else-if="isEmpty"
      variant="muted"
      radius="lg"
      class="flex min-h-[220px] items-center justify-center p-6"
    >
      <p class="text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
        선택 가능한 사진이 아직 없습니다. 날짜를 바꾸거나 분석 완료된 끼니를 먼저 확인해 주세요.
      </p>
    </Card>

    <template v-else>
      <div class="rounded-[var(--radius-md)] bg-[var(--color-bg-muted)] px-4 py-3">
        <p class="text-[length:var(--font-size-body)] font-semibold text-[color:var(--color-text)]">
          {{ selectedCount }}장 선택됨
        </p>
        <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
          선택 순서가 그대로 스토리 상단부터 배치됩니다.
        </p>
        <p
          v-if="selectedCount === 0"
          class="mt-2 text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]"
        >
          아직 선택한 사진이 없습니다.
        </p>
        <p
          v-else-if="isSelectionFull"
          class="mt-2 text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-brand-deep)]"
        >
          최대 3장까지 선택되었습니다. 다른 사진을 고르려면 먼저 하나를 해제해 주세요.
        </p>
      </div>

      <StoryPhotoGrid
        :items="draftStore.photoSources.value"
        :selected-photo-ids="draftStore.draft.value.selectedPhotoIds"
        @toggle="draftStore.togglePhotoSelection"
      />

      <div class="grid gap-3 md:grid-cols-2">
        <Button variant="secondary" size="lg" @click="draftStore.clearSelection()">선택 초기화</Button>
        <Button size="lg" :disabled="selectedCount === 0" @click="goNext">
          공유 화면으로 이동
        </Button>
      </div>
    </template>
  </Card>
</template>
