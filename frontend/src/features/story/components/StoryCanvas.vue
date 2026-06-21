<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import type { StoryPhoto } from '../types'
import {
  renderStoryCanvas,
  storyCanvasToBlob,
  STORY_CANVAS_HEIGHT,
  STORY_CANVAS_WIDTH,
} from '../canvas/renderStoryCanvas'

const props = withDefaults(
  defineProps<{
    photos: StoryPhoto[]
    dateLabel?: string
    brandLabel?: string
    totalKcal?: number | null
    carbLabel?: string
    proteinLabel?: string
    fatLabel?: string
  }>(),
  {
    dateLabel: '',
    brandLabel: 'YUMYUM',
    totalKcal: null,
    carbLabel: 'C',
    proteinLabel: 'P',
    fatLabel: 'F',
  },
)

const emit = defineEmits<{
  rendered: [payload: { canvas: HTMLCanvasElement; blob: Blob }]
  error: [error: Error]
}>()

const canvasRef = ref<HTMLCanvasElement | null>(null)
const rendering = ref(false)

const totalKcalLabel = computed(() =>
  props.totalKcal == null ? '0 kcal' : `${Math.round(props.totalKcal)} kcal`,
)

async function drawStory(): Promise<void> {
  if (!canvasRef.value || props.photos.length === 0) return

  rendering.value = true

  try {
    const rendered = await renderStoryCanvas(props.photos, {
      dateLabel: props.dateLabel,
      brandLabel: props.brandLabel,
      totalKcalLabel: totalKcalLabel.value,
      macroLabels: {
        carb: props.carbLabel,
        protein: props.proteinLabel,
        fat: props.fatLabel,
      },
    })

    canvasRef.value.width = STORY_CANVAS_WIDTH
    canvasRef.value.height = STORY_CANVAS_HEIGHT

    const ctx = canvasRef.value.getContext('2d')
    if (!ctx) {
      throw new Error('Story canvas context is unavailable.')
    }

    ctx.clearRect(0, 0, STORY_CANVAS_WIDTH, STORY_CANVAS_HEIGHT)
    ctx.drawImage(rendered, 0, 0)

    const blob = await storyCanvasToBlob(rendered)
    emit('rendered', { canvas: rendered, blob })
  } catch (error) {
    emit('error', error instanceof Error ? error : new Error('Failed to render story canvas.'))
  } finally {
    rendering.value = false
  }
}

onMounted(() => {
  void drawStory()
})

watch(
  () => [
    props.photos,
    props.dateLabel,
    props.brandLabel,
    props.totalKcal,
    props.carbLabel,
    props.proteinLabel,
    props.fatLabel,
  ],
  () => {
    void drawStory()
  },
  { deep: true },
)
</script>

<template>
  <div
    class="relative overflow-hidden rounded-[var(--radius-lg)] bg-[var(--color-bg-muted)]"
    :style="{ aspectRatio: `${STORY_CANVAS_WIDTH} / ${STORY_CANVAS_HEIGHT}` }"
  >
    <canvas
      ref="canvasRef"
      :width="STORY_CANVAS_WIDTH"
      :height="STORY_CANVAS_HEIGHT"
      class="h-full w-full object-cover"
    />
    <div
      v-if="rendering"
      class="absolute inset-0 flex items-center justify-center bg-[color:var(--color-bg-overlay)]/40"
    >
      <span class="text-[length:var(--font-size-body)] font-semibold text-white">렌더링 중...</span>
    </div>
  </div>
</template>
