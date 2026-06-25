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
import { http } from '@/shared/services/http'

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
    brandLabel: 'SNAPEAT',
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
  // exportable 렌더에서만 blob URL로 pre-fetch (thumbnail은 toBlob 불필요)
  const blobUrls: string[] = []
  try {
    // exportable: axios(Authorization 헤더 포함)로 API 프록시를 통해 사진을 가져와
    // blob: URL(same-origin)로 변환 — crossOrigin 없이 canvas taint 방지
    const photosToRender: StoryPhoto[] = props.exportable
      ? await Promise.all(
          props.photos.map(async (photo) => {
            const resp = await http.get<Blob>(`/meals/${photo.mealEntryId}/photo`, {
              responseType: 'blob',
            })
            const blobUrl = URL.createObjectURL(resp.data)
            blobUrls.push(blobUrl)
            return { ...photo, photoUrl: blobUrl }
          }),
        )
      : props.photos

    const rendered = await renderStoryCanvas(photosToRender, {
      dateLabel: props.dateLabel,
      brandLabel: props.brandLabel,
      totalKcalLabel: totalKcalLabel.value,
      canvasWidth: canvasWidth.value,
      canvasHeight: canvasHeight.value,
      macroLabels: { carb: props.carbLabel, protein: props.proteinLabel, fat: props.fatLabel },
    })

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
    blobUrls.forEach((u) => URL.revokeObjectURL(u))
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
    class="relative aspect-[9/16] h-full max-h-full overflow-hidden rounded-[var(--radius-md)] bg-[var(--color-bg-hero)] shadow-[var(--shadow-md)]"
  >
    <canvas
      ref="canvasRef"
      :width="canvasWidth"
      :height="canvasHeight"
      class="h-full w-full"
    />
    <!-- eslint-disable vue/no-restricted-class -- resolution badge: 의도된 8px (canvas 오버레이, UI 아님) -->
    <span
      v-if="resolutionBadge"
      class="absolute left-2 top-2 rounded-[var(--radius-xs)] bg-black/35 px-1.5 py-0.5 text-[8px] tracking-wider text-white/60"
      >720×1280</span
    >
    <!-- eslint-enable vue/no-restricted-class -->
    <div v-if="rendering" class="absolute inset-0 flex items-center justify-center bg-black/25">
      <span class="rounded-full bg-white/90 px-3 py-1.5 text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-text)]"
        >렌더링 중...</span
      >
    </div>
  </div>
</template>
