<script setup lang="ts">
import { computed, ref } from 'vue'
import { BottomSheet } from '@/shared/design-system'
import { useDeviceLayout } from '@/shared/composables/useDeviceLayout'
import { useStoryShare } from '../composables/useStoryShare'

const props = withDefaults(
  defineProps<{
    open: boolean
    blob: Blob | null
    fileName?: string
    title?: string
    description?: string
  }>(),
  {
    fileName: 'nyamnyam-story.png',
    title: '스토리 공유',
    description: '스토리 이미지를 카카오톡으로 공유하거나 기기에 저장할 수 있어요.',
  },
)

const emit = defineEmits<{
  close: []
  shared: [mode: 'bridge' | 'web-share' | 'download']
  error: [error: Error]
}>()

const { isDesktop } = useDeviceLayout()
const { bridgeAvailable, webShareAvailable, downloadStoryBlob, shareStoryBlob } = useStoryShare()
const busy = ref(false)
const shareLabel = computed(() =>
  bridgeAvailable.value ? '카카오로 공유' : webShareAvailable.value ? '공유하기' : '이미지 다운로드',
)

async function share(): Promise<void> {
  if (!props.blob || busy.value) return
  busy.value = true
  try {
    const mode = await shareStoryBlob(props.blob, {
      fileName: props.fileName,
      title: props.title,
      text: props.description,
    })
    emit('shared', mode)
    emit('close')
  } catch (error) {
    if ((error as Error | undefined)?.name === 'AbortError') return
    emit('error', error instanceof Error ? error : new Error('스토리를 공유하지 못했습니다.'))
  } finally {
    busy.value = false
  }
}

async function download(): Promise<void> {
  if (!props.blob || busy.value) return
  busy.value = true
  try {
    await downloadStoryBlob(props.blob, { fileName: props.fileName })
    emit('shared', 'download')
    emit('close')
  } catch (error) {
    emit('error', error instanceof Error ? error : new Error('이미지를 저장하지 못했습니다.'))
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <BottomSheet v-if="!isDesktop" :open="open" :title="title" size="sm" @close="emit('close')">
    <div class="overflow-hidden rounded-[16px] border border-[#23301a]/10 bg-white">
      <p class="border-b border-[#23301a]/[.07] px-5 pb-3 text-center text-[10px] text-[#a7ad9c]">
        {{ description }}
      </p>
      <button
        type="button"
        :disabled="!blob || busy"
        class="flex w-full items-center gap-3.5 border-b border-[#23301a]/[.07] px-5 py-3.5 text-left disabled:opacity-50"
        @click="share"
      >
        <span
          class="flex h-10 w-10 items-center justify-center rounded-[10px] bg-gradient-to-br from-[#f58529] via-[#dd2a7b] to-[#8134af] text-[18px] text-white"
          >↗</span
        >
        <span class="flex-1"
          ><strong class="block text-[13px] text-[#f5821f]">{{ shareLabel }}</strong
            ><small class="mt-0.5 block text-[10px] text-[#a7ad9c]"
            >카카오톡·채팅방으로 전송</small
          ></span
        >
        <span class="text-[#a7ad9c]">›</span>
      </button>
      <button
        type="button"
        :disabled="!blob || busy"
        class="flex w-full items-center gap-3.5 px-5 py-3.5 text-left disabled:opacity-50"
        @click="download"
      >
        <span
          class="flex h-10 w-10 items-center justify-center rounded-[10px] bg-[#eef2e6] text-[18px] font-black text-[#23301a]"
          >↓</span
        >
        <span class="flex-1"
          ><strong class="block text-[13px] text-[#23301a]">기기에 저장</strong
            ><small class="mt-0.5 block text-[10px] text-[#a7ad9c]"
            >기기에 이미지 저장</small
          ></span
        >
        <span class="text-[#a7ad9c]">›</span>
      </button>
    </div>
  </BottomSheet>

  <Teleport v-else to="body">
    <div
      v-if="open"
      class="fixed inset-0 z-[var(--z-modal)] flex items-center justify-center bg-[#141a0e]/55 p-6"
    >
      <button
        type="button"
        class="absolute inset-0 cursor-default"
        aria-label="공유 창 닫기"
        @click="emit('close')"
      />
      <section
        role="dialog"
        aria-modal="true"
        :aria-label="title"
        class="relative w-full max-w-[440px] overflow-hidden rounded-[16px] border border-[#23301a]/10 bg-white shadow-[0_24px_60px_rgba(0,0,0,.35)]"
      >
        <header class="border-b border-[#23301a]/[.07] px-5 py-4">
          <h2 class="text-[15px] font-extrabold text-[#23301a]">{{ title }}</h2>
          <p class="mt-1 text-[11px] text-[#a7ad9c]">{{ description }}</p>
        </header>
        <div class="space-y-2 p-4">
          <button
            type="button"
            :disabled="!blob || busy"
            class="flex w-full items-center gap-3 rounded-[12px] border border-[#f0d800] bg-[#fee500] px-4 py-3 text-left disabled:opacity-50"
            @click="share"
          >
            <span
              class="flex h-8 w-8 items-center justify-center rounded-[8px] bg-[#1a1a1a] font-black text-[#fee500]"
              >K</span
            >
            <span class="flex-1 text-[13px] font-bold text-[#1a1a1a]">{{ shareLabel }}</span
            ><span>›</span>
          </button>
          <button
            type="button"
            :disabled="!blob || busy"
            class="flex w-full items-center gap-3 rounded-[12px] border border-[#23301a]/10 px-4 py-3 text-left disabled:opacity-50"
            @click="download"
          >
            <span
              class="flex h-8 w-8 items-center justify-center rounded-[8px] bg-[#eef2e6] font-bold"
              >↓</span
            >
            <span class="flex-1 text-[13px] font-bold text-[#23301a]">기기에 저장</span
            ><span>›</span>
          </button>
        </div>
        <button
          type="button"
          class="w-full border-t border-[#23301a]/[.07] py-3 text-[14px] font-semibold text-[#6a7360]"
          @click="emit('close')"
        >
          닫기
        </button>
      </section>
    </div>
  </Teleport>
</template>
