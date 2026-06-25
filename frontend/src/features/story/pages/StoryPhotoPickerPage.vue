<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Button, Icon } from '@/shared/design-system'
import { useDeviceLayout } from '@/shared/composables/useDeviceLayout'
import StoryPhotoGrid from '../components/StoryPhotoGrid.vue'
import { useStoryDraft } from '../composables/useStoryDraft'

const router = useRouter()
const { isDesktop } = useDeviceLayout()
const draftStore = useStoryDraft()
const selectedCount = computed(() => draftStore.draft.value.selectedPhotoIds.length)
const selectedItems = computed(() => draftStore.selectedPhotoSources.value)

function close() {
  void router.push({ name: 'story-create' })
}

onMounted(() => {
  if (isDesktop.value) void router.replace({ name: 'story-create' })
})
</script>

<template>
  <section class="fixed inset-0 z-40 flex flex-col bg-[var(--color-bg-surface)] text-[color:var(--color-text)] md:hidden">
    <header
      class="flex h-[52px] shrink-0 items-center gap-2.5 border-b border-[var(--color-border-soft)] px-3.5"
    >
      <button
        type="button"
        class="grid h-9 w-9 place-items-center rounded-[var(--radius-sm)] transition-colors hover:bg-[var(--color-bg-muted)]"
        aria-label="닫기"
        @click="close"
      >
        <Icon name="close" class="text-[length:var(--font-size-h2)]" />
      </button>
      <h1 class="flex-1 text-center text-[length:var(--font-size-label)] font-bold">사진 선택</h1>
      <button
        type="button"
        class="flex items-center gap-0.5 text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-accent)] disabled:opacity-40"
        :disabled="selectedCount === 0"
        @click="close"
      >
        다음 <Icon name="arrow-right" aria-hidden="true" />
      </button>
    </header>

    <div class="story-scroll min-h-0 flex-1 overflow-y-auto pb-24">
      <div class="px-[18px] pt-3">
        <h2 class="text-[length:var(--font-size-label)] font-bold">스토리에 넣을 사진</h2>
        <p class="mt-0.5 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
          오늘 내가 올린 식단 사진 중 <b class="text-[color:var(--color-accent)]">최대 3장</b>
        </p>
      </div>

      <div class="px-[18px] pt-2.5">
        <div
          class="flex items-center gap-2 rounded-[var(--radius-sm)] border border-[var(--color-accent)] bg-[var(--color-accent-tint)] px-2.5 py-2 text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-accent)]"
        >
          <Icon name="sparkle" aria-hidden="true" />
          <span>선택한 순서대로 스토리에 배치됩니다</span>
        </div>
      </div>

      <div class="px-[18px] pt-3">
        <div class="mb-1.5 flex items-center justify-between text-[length:var(--font-size-caption)]">
          <span class="text-[color:var(--color-text-muted)]">선택 순서</span>
          <strong class="text-[color:var(--color-accent)]">{{ selectedCount }} / 3</strong>
        </div>
        <div v-if="selectedItems.length" class="grid grid-cols-3 gap-1.5">
          <button
            v-for="(item, index) in selectedItems"
            :key="item.mealEntryId"
            type="button"
            class="relative overflow-hidden rounded-[var(--radius-sm)] border-2 border-[var(--color-accent)]"
            @click="draftStore.togglePhotoSelection(item.mealEntryId)"
          >
            <img :src="item.photoUrl" alt="" class="aspect-[4/3] w-full object-cover" />
            <span
              class="absolute left-1 top-1 flex h-[18px] w-[18px] items-center justify-center rounded-full bg-[var(--color-accent)] text-[length:var(--font-size-caption)] font-bold text-white"
              >{{ index + 1 }}</span
            >
            <span
              class="absolute right-1 top-1 grid h-4 w-4 place-items-center rounded-full bg-black/50 text-white"
            >
              <Icon name="close" class="text-[length:var(--font-size-caption)]" aria-hidden="true" />
            </span>
            <span
              class="absolute bottom-1 left-1 rounded-[var(--radius-xs)] bg-black/60 px-1.5 py-0.5 text-[length:var(--font-size-caption)] text-white"
              >{{ item.slotLabel || ({ breakfast: '아침', lunch: '점심', dinner: '저녁', snack: '간식', late_night: '야식' } as Record<string, string>)[item.slot] || item.slot }}</span
            >
          </button>
        </div>
        <div
          v-else
          class="flex h-[72px] items-center justify-center rounded-[var(--radius-sm)] border border-dashed border-[var(--color-border-soft)] text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
        >
          사진을 선택해주세요
        </div>
      </div>

      <div class="px-[18px] pt-[18px]">
        <h3 class="mb-2 text-[length:var(--font-size-caption)] font-bold">{{ draftStore.draft.value.date }}</h3>
        <p v-if="draftStore.loadingSources.value" class="py-12 text-center text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
          사진을 불러오는 중...
        </p>
        <div
          v-else-if="draftStore.photoSources.value.length === 0"
          class="rounded-[var(--radius-md)] bg-[var(--color-bg-tint)] px-5 py-12 text-center"
        >
          <p class="text-[length:var(--font-size-label)] font-bold">선택할 수 있는 사진이 없어요</p>
          <p class="mt-1 text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">먼저 식단 사진을 기록해주세요.</p>
        </div>
        <StoryPhotoGrid
          v-else
          :items="draftStore.photoSources.value"
          :selected-photo-ids="draftStore.draft.value.selectedPhotoIds"
          :columns="3"
          @toggle="draftStore.togglePhotoSelection"
        />
        <p
          v-if="selectedCount >= 3"
          class="mt-3 text-center text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-accent)]"
        >
          최대 3장까지 선택할 수 있어요.
        </p>
      </div>
    </div>

    <footer
      class="absolute inset-x-0 bottom-0 border-t border-[var(--color-border-soft)] bg-[var(--color-bg-surface)] px-[18px] pb-4 pt-3"
    >
      <Button
        variant="accent"
        size="lg"
        class="w-full"
        :disabled="selectedCount === 0"
        @click="close"
      >
        스토리 만들기 <Icon name="arrow-right" aria-hidden="true" class="ml-0.5" />
      </Button>
    </footer>
  </section>
</template>

<style scoped>
.story-scroll::-webkit-scrollbar {
  display: none;
}
.story-scroll {
  scrollbar-width: none;
}
</style>
