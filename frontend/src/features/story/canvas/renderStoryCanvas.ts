import type { StoryPhoto } from '../types'
import { loadCanvasImage } from './loadCanvasImage'

export const STORY_CANVAS_WIDTH = 720
export const STORY_CANVAS_HEIGHT = 1280

export interface StoryCanvasOverlayOptions {
  dateLabel?: string
  brandLabel?: string
  totalKcalLabel?: string
  macroLabels?: {
    carb?: string
    protein?: string
    fat?: string
  }
}

interface Rect {
  x: number
  y: number
  width: number
  height: number
}

function sortPhotos(photos: StoryPhoto[]): StoryPhoto[] {
  return [...photos].sort((a, b) => a.orderIndex - b.orderIndex)
}

function assertPhotoCount(photos: StoryPhoto[]): void {
  if (photos.length < 1 || photos.length > 3) {
    throw new Error(`Story canvas requires 1 to 3 photos. Received: ${photos.length}`)
  }
}

function createStoryCanvas(): HTMLCanvasElement {
  const canvas = document.createElement('canvas')
  canvas.width = STORY_CANVAS_WIDTH
  canvas.height = STORY_CANVAS_HEIGHT
  return canvas
}

function getPhotoRects(count: number): Rect[] {
  const sliceHeight = STORY_CANVAS_HEIGHT / count

  return Array.from({ length: count }, (_, index) => ({
    x: 0,
    y: Math.round(index * sliceHeight),
    width: STORY_CANVAS_WIDTH,
    height:
      index === count - 1
        ? STORY_CANVAS_HEIGHT - Math.round(index * sliceHeight)
        : Math.round((index + 1) * sliceHeight) - Math.round(index * sliceHeight),
  }))
}

function drawCoverImage(
  ctx: CanvasRenderingContext2D,
  image: CanvasImageSource,
  target: Rect,
  sourceWidth: number,
  sourceHeight: number,
): void {
  const targetRatio = target.width / target.height
  const sourceRatio = sourceWidth / sourceHeight

  let sx = 0
  let sy = 0
  let sw = sourceWidth
  let sh = sourceHeight

  if (sourceRatio > targetRatio) {
    sw = sourceHeight * targetRatio
    sx = (sourceWidth - sw) / 2
  } else {
    sh = sourceWidth / targetRatio
    sy = (sourceHeight - sh) / 2
  }

  ctx.drawImage(image, sx, sy, sw, sh, target.x, target.y, target.width, target.height)
}

function drawOverlay(ctx: CanvasRenderingContext2D, options: StoryCanvasOverlayOptions = {}): void {
  const topInset = 56
  const sideInset = 48
  const bottomInset = 84
  const dateLabel = options.dateLabel ?? 'DATE'
  const brandLabel = options.brandLabel ?? 'YUMYUM'
  const totalKcalLabel = options.totalKcalLabel ?? '0 kcal'
  const carbLabel = options.macroLabels?.carb ?? 'C'
  const proteinLabel = options.macroLabels?.protein ?? 'P'
  const fatLabel = options.macroLabels?.fat ?? 'F'

  ctx.save()

  const gradient = ctx.createLinearGradient(0, 0, 0, STORY_CANVAS_HEIGHT)
  gradient.addColorStop(0, 'rgba(0, 0, 0, 0.18)')
  gradient.addColorStop(0.45, 'rgba(0, 0, 0, 0)')
  gradient.addColorStop(1, 'rgba(0, 0, 0, 0.5)')
  ctx.fillStyle = gradient
  ctx.fillRect(0, 0, STORY_CANVAS_WIDTH, STORY_CANVAS_HEIGHT)

  ctx.fillStyle = 'rgba(255, 255, 255, 0.96)'
  ctx.font = '700 34px sans-serif'
  ctx.textBaseline = 'top'
  ctx.fillText(dateLabel, sideInset, topInset)

  ctx.textAlign = 'right'
  ctx.fillText(brandLabel, STORY_CANVAS_WIDTH - sideInset, topInset)

  ctx.textAlign = 'left'
  ctx.font = '700 72px sans-serif'
  ctx.fillText(totalKcalLabel, sideInset, STORY_CANVAS_HEIGHT - bottomInset - 116)

  const macroTop = STORY_CANVAS_HEIGHT - bottomInset
  const macroWidth = STORY_CANVAS_WIDTH - sideInset * 2
  const segmentWidth = macroWidth / 3

  ctx.fillStyle = 'rgba(255, 255, 255, 0.24)'
  ctx.fillRect(sideInset, macroTop, macroWidth, 24)

  ctx.fillStyle = '#F6B26B'
  ctx.fillRect(sideInset, macroTop, segmentWidth, 24)
  ctx.fillStyle = '#93C47D'
  ctx.fillRect(sideInset + segmentWidth, macroTop, segmentWidth, 24)
  ctx.fillStyle = '#76A5D8'
  ctx.fillRect(sideInset + segmentWidth * 2, macroTop, segmentWidth, 24)

  ctx.font = '600 24px sans-serif'
  ctx.fillStyle = 'rgba(255, 255, 255, 0.96)'
  ctx.fillText(carbLabel, sideInset, macroTop + 36)
  ctx.fillText(proteinLabel, sideInset + segmentWidth, macroTop + 36)
  ctx.fillText(fatLabel, sideInset + segmentWidth * 2, macroTop + 36)

  ctx.restore()
}

export async function renderStoryCanvas(
  photos: StoryPhoto[],
  options: StoryCanvasOverlayOptions = {},
): Promise<HTMLCanvasElement> {
  assertPhotoCount(photos)

  const canvas = createStoryCanvas()
  const ctx = canvas.getContext('2d')

  if (!ctx) {
    throw new Error('Failed to acquire 2D canvas context.')
  }

  const sortedPhotos = sortPhotos(photos)
  const loadedImages = await Promise.all(
    sortedPhotos.map(async (photo) => ({
      photo,
      image: await loadCanvasImage(photo.photoUrl),
    })),
  )

  ctx.clearRect(0, 0, STORY_CANVAS_WIDTH, STORY_CANVAS_HEIGHT)

  const rects = getPhotoRects(loadedImages.length)
  loadedImages.forEach(({ image }, index) => {
    const rect = rects[index]
    if (!rect) {
      throw new Error('Failed to compute story canvas layout.')
    }

    drawCoverImage(ctx, image, rect, image.naturalWidth, image.naturalHeight)
  })

  drawOverlay(ctx, options)

  return canvas
}

export async function storyCanvasToBlob(canvas: HTMLCanvasElement): Promise<Blob> {
  return new Promise((resolve, reject) => {
    canvas.toBlob((blob) => {
      if (!blob) {
        reject(new Error('Failed to export story canvas as Blob.'))
        return
      }

      resolve(blob)
    }, 'image/png')
  })
}
