<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { BottomSheet, Button, Icon } from '@/shared/design-system'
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
    fileName: 'snapeat-story.png',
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
const dialogRef = ref<HTMLElement | null>(null)

function handleEsc(e: KeyboardEvent) {
  if (e.key === 'Escape') emit('close')
}

watch(
  () => props.open,
  (isOpen) => {
    if (!isDesktop.value) return
    if (isOpen) {
      document.body.style.overflow = 'hidden'
      window.addEventListener('keydown', handleEsc)
      void nextTick(() => {
        const first = dialogRef.value?.querySelector<HTMLElement>('button, [tabindex]')
        first?.focus()
      })
    } else {
      document.body.style.overflow = ''
      window.removeEventListener('keydown', handleEsc)
    }
  },
)

onBeforeUnmount(() => {
  document.body.style.overflow = ''
  window.removeEventListener('keydown', handleEsc)
})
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
    <div class="overflow-hidden rounded-[var(--radius-lg)] border border-[var(--color-border-soft)] bg-[var(--color-bg-surface)]">
      <p class="border-b border-[var(--color-border-soft)] px-5 pb-3 text-center text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
        {{ description }}
      </p>
      <button
        type="button"
        :disabled="!blob || busy"
        class="flex w-full items-center gap-3.5 border-b border-[var(--color-border-soft)] px-5 py-3.5 text-left transition-colors hover:bg-[var(--color-bg-muted)] disabled:opacity-50"
        @click="share"
      >
        <span
          class="flex h-10 w-10 items-center justify-center rounded-[var(--radius-sm)] bg-gradient-to-br from-[#f58529] via-[#dd2a7b] to-[#8134af] text-white"
        >
          <Icon name="arrow-up" class="text-[length:var(--font-size-body)]" aria-hidden="true" />
        </span>
        <span class="flex-1">
          <strong class="block text-[length:var(--font-size-label)] text-[color:var(--color-accent)]">{{ shareLabel }}</strong>
          <small class="mt-0.5 block text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">카카오톡·채팅방으로 전송</small>
        </span>
        <span class="text-[color:var(--color-text-muted)]">›</span>
      </button>
      <button
        type="button"
        :disabled="!blob || busy"
        class="flex w-full items-center gap-3.5 px-5 py-3.5 text-left transition-colors hover:bg-[var(--color-bg-muted)] disabled:opacity-50"
        @click="download"
      >
        <span
          class="flex h-10 w-10 items-center justify-center rounded-[var(--radius-sm)] bg-[var(--color-bg-tint)] text-[color:var(--color-text)]"
        >
          <Icon name="arrow-down" class="text-[length:var(--font-size-body)]" aria-hidden="true" />
        </span>
        <span class="flex-1">
          <strong class="block text-[length:var(--font-size-label)] text-[color:var(--color-text)]">기기에 저장</strong>
          <small class="mt-0.5 block text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">기기에 이미지 저장</small>
        </span>
        <span class="text-[color:var(--color-text-muted)]">›</span>
      </button>
    </div>
  </BottomSheet>

  <Teleport v-else to="body">
    <div
      v-if="open"
      class="fixed inset-0 z-[var(--z-modal)] flex items-center justify-center bg-[var(--color-bg-overlay)] p-6"
    >
      <button
        type="button"
        class="absolute inset-0 cursor-default"
        aria-label="공유 창 닫기"
        @click="emit('close')"
      />
      <section
        ref="dialogRef"
        role="dialog"
        aria-modal="true"
        :aria-label="title"
        class="relative w-full max-w-[440px] overflow-hidden rounded-[var(--radius-lg)] border border-[var(--color-border-soft)] bg-[var(--color-bg-surface)] shadow-[var(--shadow-md)]"
      >
        <header class="border-b border-[var(--color-border-soft)] px-5 py-4">
          <h2 class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">{{ title }}</h2>
          <p class="mt-1 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">{{ description }}</p>
        </header>
        <div class="space-y-2 p-4">
          <Button
            variant="kakao"
            size="md"
            class="w-full justify-start gap-3"
            :disabled="!blob || busy"
            @click="share"
          >
            <span class="flex h-7 w-7 items-center justify-center rounded-[var(--radius-xs)] bg-[var(--color-kakao-ink)] font-black text-[var(--color-kakao)]">K</span>
            {{ shareLabel }}
          </Button>
          <button
            type="button"
            :disabled="!blob || busy"
            class="flex w-full items-center gap-3 rounded-[var(--radius-md)] border border-[var(--color-border-soft)] px-4 py-3 text-left transition-colors hover:bg-[var(--color-bg-muted)] disabled:opacity-50"
            @click="download"
          >
            <span
              class="flex h-8 w-8 items-center justify-center rounded-[var(--radius-sm)] bg-[var(--color-bg-tint)]"
            >
              <Icon name="arrow-down" aria-hidden="true" />
            </span>
            <span class="flex-1 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">기기에 저장</span>
            <span class="text-[color:var(--color-text-muted)]">›</span>
          </button>
        </div>
        <button
          type="button"
          class="w-full border-t border-[var(--color-border-soft)] py-3 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)] transition-colors hover:bg-[var(--color-bg-muted)]"
          @click="emit('close')"
        >
          닫기
        </button>
      </section>
    </div>
  </Teleport>
</template>
