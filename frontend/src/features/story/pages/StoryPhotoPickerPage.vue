<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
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
  <section class="fixed inset-0 z-40 flex flex-col bg-white text-[#23301a] md:hidden">
    <header
      class="flex h-[52px] shrink-0 items-center gap-2.5 border-b border-[#23301a]/[.07] px-3.5"
    >
      <button type="button" class="text-[20px]" aria-label="닫기" @click="close">×</button>
      <h1 class="flex-1 text-center text-[13px] font-bold">사진 선택</h1>
      <button
        type="button"
        class="text-[11px] font-bold text-[#f5821f] disabled:opacity-40"
        :disabled="selectedCount === 0"
        @click="close"
      >
        다음 →
      </button>
    </header>

    <div class="story-scroll min-h-0 flex-1 overflow-y-auto pb-24">
      <div class="px-[18px] pt-3">
        <h2 class="text-[13px] font-bold">스토리에 넣을 사진</h2>
        <p class="mt-0.5 text-[10px] text-[#a7ad9c]">
          오늘 내가 올린 식단 사진 중 <b class="text-[#f5821f]">최대 3장</b>
        </p>
      </div>

      <div class="px-[18px] pt-2.5">
        <div
          class="flex items-center gap-2 rounded-[8px] border border-[#f5821f] bg-[#ffe8d0] px-2.5 py-2 text-[11px] font-bold text-[#f5821f]"
        >
          <span>💡</span><span>선택한 순서대로 스토리에 배치됩니다</span>
        </div>
      </div>

      <div class="px-[18px] pt-3">
        <div class="mb-1.5 flex items-center justify-between text-[10px]">
          <span class="text-[#a7ad9c]">선택 순서</span
          ><strong class="text-[#f5821f]">{{ selectedCount }} / 3</strong>
        </div>
        <div v-if="selectedItems.length" class="grid grid-cols-3 gap-1.5">
          <button
            v-for="(item, index) in selectedItems"
            :key="item.mealEntryId"
            type="button"
            class="relative overflow-hidden rounded-[8px] border-2 border-[#f5821f]"
            @click="draftStore.togglePhotoSelection(item.mealEntryId)"
          >
            <img :src="item.photoUrl" alt="" class="aspect-[4/3] w-full object-cover" />
            <span
              class="absolute left-1 top-1 flex h-[18px] w-[18px] items-center justify-center rounded-full bg-[#f5821f] text-[10px] font-bold text-white"
              >{{ index + 1 }}</span
            >
            <span
              class="absolute right-1 top-1 flex h-4 w-4 items-center justify-center rounded-full bg-black/50 text-[11px] text-white"
              >×</span
            >
            <span
              class="absolute bottom-1 left-1 rounded-[4px] bg-black/60 px-1.5 py-0.5 text-[9px] text-white"
              >{{ item.slotLabel || item.slot }}</span
            >
          </button>
        </div>
        <div
          v-else
          class="flex h-[72px] items-center justify-center rounded-[8px] border border-dashed border-[#23301a]/15 text-[10px] text-[#a7ad9c]"
        >
          사진을 선택해주세요
        </div>
      </div>

      <div class="px-[18px] pt-[18px]">
        <h3 class="mb-2 text-[11px] font-bold">{{ draftStore.draft.value.date }}</h3>
        <p v-if="draftStore.loadingSources.value" class="py-12 text-center text-xs text-[#a7ad9c]">
          사진을 불러오는 중...
        </p>
        <div
          v-else-if="draftStore.photoSources.value.length === 0"
          class="rounded-[12px] bg-[#eef2e6] px-5 py-12 text-center"
        >
          <p class="text-[14px] font-bold">선택할 수 있는 사진이 없어요</p>
          <p class="mt-1 text-[11px] text-[#6a7360]">먼저 식단 사진을 기록해주세요.</p>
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
          class="mt-3 text-center text-[11px] font-semibold text-[#f5821f]"
        >
          최대 3장까지 선택할 수 있어요.
        </p>
      </div>
    </div>

    <footer
      class="absolute inset-x-0 bottom-0 border-t border-[#23301a]/[.07] bg-white px-[18px] pb-4 pt-3"
    >
      <button
        type="button"
        class="h-11 w-full rounded-[8px] bg-[#f5821f] text-[13px] font-bold text-white disabled:bg-[#d8d8d2]"
        :disabled="selectedCount === 0"
        @click="close"
      >
        스토리 만들기 →
      </button>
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
