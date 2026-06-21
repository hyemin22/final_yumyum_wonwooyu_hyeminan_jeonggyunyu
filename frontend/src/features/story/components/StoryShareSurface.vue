<script setup lang="ts">
import { computed, ref } from 'vue'
import { BottomSheet, Button } from '@/shared/design-system'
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
    fileName: 'story.png',
    title: '스토리 공유',
    description: '공유하거나 이미지로 저장할 수 있어요.',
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

const shareButtonLabel = computed(() => {
  if (bridgeAvailable.value) return '앱으로 공유'
  if (webShareAvailable.value) return '공유하기'
  return '이미지 저장'
})

async function handleShare(): Promise<void> {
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
    emit('error', error instanceof Error ? error : new Error('스토리 공유에 실패했습니다.'))
  } finally {
    busy.value = false
  }
}

async function handleDownload(): Promise<void> {
  if (!props.blob || busy.value) return

  busy.value = true

  try {
    await downloadStoryBlob(props.blob, { fileName: props.fileName })
    emit('shared', 'download')
    emit('close')
  } catch (error) {
    emit('error', error instanceof Error ? error : new Error('스토리 저장에 실패했습니다.'))
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <BottomSheet v-if="!isDesktop" :open="open" :title="title" size="sm" @close="emit('close')">
    <div class="flex flex-col gap-3 pt-1">
      <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
        {{ description }}
      </p>
      <Button :loading="busy" :disabled="!blob" size="lg" @click="handleShare">
        {{ shareButtonLabel }}
      </Button>
      <Button variant="secondary" :disabled="!blob || busy" size="lg" @click="handleDownload">
        이미지 저장
      </Button>
      <Button variant="ghost" :disabled="busy" size="lg" @click="emit('close')">닫기</Button>
    </div>
  </BottomSheet>

  <Teleport v-else to="body">
    <div
      v-if="open"
      class="fixed inset-0 z-[var(--z-modal)] flex items-center justify-center bg-[var(--color-bg-overlay)] px-4"
      @click.self="emit('close')"
    >
      <section
        role="dialog"
        aria-modal="true"
        :aria-label="title"
        class="w-full max-w-md rounded-[var(--radius-lg)] bg-[var(--color-bg-surface)] p-6 shadow-[var(--shadow-md)]"
      >
        <div class="flex flex-col gap-4">
          <div class="space-y-1">
            <h2 class="text-[length:var(--font-size-h2)] font-bold text-[color:var(--color-text)]">
              {{ title }}
            </h2>
            <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
              {{ description }}
            </p>
          </div>

          <div class="grid grid-cols-1 gap-3">
            <Button :loading="busy" :disabled="!blob" size="lg" @click="handleShare">
              {{ shareButtonLabel }}
            </Button>
            <Button variant="secondary" :disabled="!blob || busy" size="lg" @click="handleDownload">
              이미지 저장
            </Button>
            <Button variant="ghost" :disabled="busy" size="lg" @click="emit('close')">닫기</Button>
          </div>
        </div>
      </section>
    </div>
  </Teleport>
</template>
