<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Button, Card } from '@/shared/design-system'
import { useDeviceLayout } from '@/shared/composables/useDeviceLayout'
import { useStoryDraft } from '../composables/useStoryDraft'

const router = useRouter()
const { isDesktop } = useDeviceLayout()
const draftStore = useStoryDraft()

const selectedIds = computed(() => new Set(draftStore.draft.value.selectedPhotoIds))

function closePicker() {
  void router.push({ name: 'story-create' })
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

    <p v-if="draftStore.loadingSources.value" class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
      사진 목록을 불러오는 중입니다.
    </p>

    <div v-else class="grid gap-3 sm:grid-cols-2">
      <Card
        v-for="source in draftStore.photoSources.value"
        :key="source.mealEntryId"
        as="button"
        interactive
        radius="lg"
        class="overflow-hidden text-left"
        @click="draftStore.togglePhotoSelection(source.mealEntryId)"
      >
        <img :src="source.photoUrl" alt="" class="aspect-[4/5] w-full object-cover" />
        <div class="space-y-2 p-3">
          <div class="flex items-center justify-between gap-2">
            <strong class="text-[length:var(--font-size-body)] text-[color:var(--color-text)]">
              {{ source.slotLabel || source.slot }}
            </strong>
            <span
              class="rounded-[var(--radius-pill)] px-2 py-1 text-[length:var(--font-size-caption)] font-semibold"
              :class="
                selectedIds.has(source.mealEntryId)
                  ? 'bg-[var(--color-brand)] text-[color:var(--color-text-on-brand)]'
                  : 'bg-[var(--color-bg-muted)] text-[color:var(--color-text-soft)]'
              "
            >
              {{
                selectedIds.has(source.mealEntryId)
                  ? draftStore.draft.value.selectedPhotoIds.indexOf(source.mealEntryId) + 1
                  : '선택'
              }}
            </span>
          </div>
          <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
            {{ source.eatenAt }}
          </p>
        </div>
      </Card>
    </div>
  </Card>
</template>
