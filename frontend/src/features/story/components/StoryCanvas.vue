<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import type { StoryPhoto } from '../types'
import {
  renderStoryCanvas,
  storyCanvasToBlob,
  STORY_CANVAS_HEIGHT,
  STORY_CANVAS_WIDTH,
  STORY_THUMBNAIL_HEIGHT,
  STORY_THUMBNAIL_WIDTH,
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
    resolutionBadge?: boolean
    thumbnail?: boolean
    exportable?: boolean
  }>(),
  {
    dateLabel: '',
    brandLabel: 'NYAMNYAM',
    totalKcal: null,
    carbLabel: '탄수',
    proteinLabel: '단백',
    fatLabel: '지방',
    resolutionBadge: false,
    thumbnail: false,
    exportable: true,
  },
)

const emit = defineEmits<{
  rendered: [payload: { canvas: HTMLCanvasElement; blob: Blob }]
  error: [error: Error]
}>()

const canvasRef = ref<HTMLCanvasElement | null>(null)
const rendering = ref(false)
const canvasWidth = computed(() => (props.thumbnail ? STORY_THUMBNAIL_WIDTH : STORY_CANVAS_WIDTH))
const canvasHeight = computed(() => (props.thumbnail ? STORY_THUMBNAIL_HEIGHT : STORY_CANVAS_HEIGHT))
const totalKcalLabel = computed(() =>
  props.totalKcal == null ? '0' : Math.round(props.totalKcal).toLocaleString('ko-KR'),
)

async function drawStory(): Promise<void> {
  if (!canvasRef.value || props.photos.length === 0) return
  rendering.value = true
  try {
    let rendered: HTMLCanvasElement
    try {
      rendered = await renderStoryCanvas(props.photos, {
        dateLabel: props.dateLabel,
        brandLabel: props.brandLabel,
        totalKcalLabel: totalKcalLabel.value,
        canvasWidth: canvasWidth.value,
        canvasHeight: canvasHeight.value,
        ...(props.exportable ? { imageCrossOrigin: 'anonymous' as const } : {}),
        macroLabels: { carb: props.carbLabel, protein: props.proteinLabel, fat: props.fatLabel },
      })
    } catch (error) {
      if (!props.exportable) throw error
      rendered = await renderStoryCanvas(props.photos, {
        dateLabel: props.dateLabel,
        brandLabel: props.brandLabel,
        totalKcalLabel: totalKcalLabel.value,
        canvasWidth: canvasWidth.value,
        canvasHeight: canvasHeight.value,
        macroLabels: { carb: props.carbLabel, protein: props.proteinLabel, fat: props.fatLabel },
      })
    }
    const ctx = canvasRef.value.getContext('2d')
    if (!ctx) throw new Error('스토리 미리보기 화면을 준비하지 못했습니다.')
    ctx.clearRect(0, 0, canvasWidth.value, canvasHeight.value)
    ctx.drawImage(rendered, 0, 0)
    if (props.exportable) {
      emit('rendered', { canvas: rendered, blob: await storyCanvasToBlob(rendered) })
    }
  } catch (error) {
    emit('error', error instanceof Error ? error : new Error('스토리 이미지를 만들지 못했습니다.'))
  } finally {
    rendering.value = false
  }
}

onMounted(() => void drawStory())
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
  () => void drawStory(),
  { deep: true },
)
</script>

<template>
  <div
    class="relative aspect-[9/16] h-full max-h-full overflow-hidden rounded-[12px] bg-[#23301a] shadow-[0_16px_48px_rgba(0,0,0,0.3)]"
  >
    <canvas
      ref="canvasRef"
      :width="canvasWidth"
      :height="canvasHeight"
      class="h-full w-full"
    />
    <span
      v-if="resolutionBadge"
      class="absolute left-2 top-2 rounded-[4px] bg-black/35 px-1.5 py-0.5 text-[8px] tracking-wider text-white/60"
      >720×1280</span
    >
    <div v-if="rendering" class="absolute inset-0 flex items-center justify-center bg-black/25">
      <span class="rounded-full bg-white/90 px-3 py-1.5 text-xs font-semibold text-[#23301a]"
        >렌더링 중...</span
      >
    </div>
  </div>
</template>
