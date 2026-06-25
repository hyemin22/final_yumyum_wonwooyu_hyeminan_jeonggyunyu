import type { StoryPhoto } from '../types'
import { loadCanvasImage } from './loadCanvasImage'

export const STORY_CANVAS_WIDTH = 720
export const STORY_CANVAS_HEIGHT = 1280
export const STORY_THUMBNAIL_WIDTH = 270
export const STORY_THUMBNAIL_HEIGHT = 480

export interface StoryCanvasOverlayOptions {
  dateLabel?: string
  brandLabel?: string
  totalKcalLabel?: string
  canvasWidth?: number
  canvasHeight?: number
  imageCrossOrigin?: 'anonymous'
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

function createStoryCanvas(width: number, height: number): HTMLCanvasElement {
  const canvas = document.createElement('canvas')
  canvas.width = width
  canvas.height = height
  return canvas
}

function getPhotoRects(count: number, canvasWidth: number, canvasHeight: number): Rect[] {
  const sliceHeight = canvasHeight / count

  return Array.from({ length: count }, (_, index) => ({
    x: 0,
    y: Math.round(index * sliceHeight),
    width: canvasWidth,
    height:
      index === count - 1
        ? canvasHeight - Math.round(index * sliceHeight)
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
  const canvasWidth = options.canvasWidth ?? STORY_CANVAS_WIDTH
  const canvasHeight = options.canvasHeight ?? STORY_CANVAS_HEIGHT
  const scale = canvasWidth / STORY_CANVAS_WIDTH
  const topInset = 56
  const sideInset = 56
  const bottomInset = 60
  const dateLabel = options.dateLabel ?? 'DATE'
  const brandLabel = options.brandLabel ?? 'SNAPEAT'
  const totalKcalLabel = options.totalKcalLabel ?? '0'
  const carbLabel = options.macroLabels?.carb ?? '0g 탄수'
  const proteinLabel = options.macroLabels?.protein ?? '0g 단백'
  const fatLabel = options.macroLabels?.fat ?? '0g 지방'

  ctx.save()

  const gradient = ctx.createLinearGradient(0, 0, 0, canvasHeight)
  gradient.addColorStop(0, 'rgba(0, 0, 0, 0.60)')
  gradient.addColorStop(0.25, 'rgba(0, 0, 0, 0.10)')
  gradient.addColorStop(0.55, 'rgba(0, 0, 0, 0.15)')
  gradient.addColorStop(1, 'rgba(0, 0, 0, 0.88)')
  ctx.fillStyle = gradient
  ctx.fillRect(0, 0, canvasWidth, canvasHeight)

  ctx.scale(scale, scale)
  ctx.fillStyle = 'rgba(255, 255, 255, 0.96)'
  ctx.font = '600 24px Pretendard, sans-serif'
  ctx.textBaseline = 'top'
  ctx.fillText(dateLabel, sideInset, topInset)

  const kcalTop = STORY_CANVAS_HEIGHT - 340
  const numberY = kcalTop + 124
  ctx.textBaseline = 'alphabetic'
  ctx.font = '900 132px "Helvetica Neue", Arial, sans-serif'
  ctx.fillText(totalKcalLabel, sideInset, numberY)
  const kcalWidth = ctx.measureText(totalKcalLabel).width
  
  ctx.font = '800 24px Pretendard, sans-serif'
  ctx.fillStyle = 'rgba(255,255,255,.72)'
  ctx.fillText('KCAL · TODAY', sideInset + kcalWidth + 12, numberY)
  ctx.textBaseline = 'top'

  const macroTop = kcalTop + 222
  const macroWidth = STORY_CANVAS_WIDTH - sideInset * 2
  const segmentWidth = macroWidth / 3
  const labels = [carbLabel, proteinLabel, fatLabel]
  labels.forEach((label, index) => {
    const match = label.match(/^([^ ]+)\s*(.*)$/)
    const value = match?.[1] ?? label
    const name = match?.[2] ?? ''
    const x = sideInset + segmentWidth * index
    ctx.font = '800 42px Pretendard, sans-serif'
    ctx.fillStyle = index === 1 ? '#f5821f' : 'rgba(255,255,255,.96)'
    ctx.fillText(value, x, macroTop)
    ctx.font = '500 18px Pretendard, sans-serif'
    ctx.fillStyle = 'rgba(255,255,255,.65)'
    ctx.fillText(name, x, macroTop + 52)
  })

  ctx.textAlign = 'right'
  ctx.font = '500 18px Pretendard, sans-serif'
  ctx.fillStyle = 'rgba(255,255,255,.48)'
  ctx.fillText(brandLabel, STORY_CANVAS_WIDTH - sideInset, STORY_CANVAS_HEIGHT - bottomInset)

  ctx.restore()
}

export async function renderStoryCanvas(
  photos: StoryPhoto[],
  options: StoryCanvasOverlayOptions = {},
): Promise<HTMLCanvasElement> {
  assertPhotoCount(photos)
  const canvasWidth = options.canvasWidth ?? STORY_CANVAS_WIDTH
  const canvasHeight = options.canvasHeight ?? STORY_CANVAS_HEIGHT

  const canvas = createStoryCanvas(canvasWidth, canvasHeight)
  const ctx = canvas.getContext('2d')

  if (!ctx) {
    throw new Error('Failed to acquire 2D canvas context.')
  }

  const sortedPhotos = sortPhotos(photos)
  const loadedImages = await Promise.all(
    sortedPhotos.map(async (photo) => ({
      photo,
      image: await loadCanvasImage(photo.photoUrl, (options.imageCrossOrigin ? { crossOrigin: options.imageCrossOrigin } : {})),
    })),
  )

  ctx.clearRect(0, 0, canvasWidth, canvasHeight)

  const rects = getPhotoRects(loadedImages.length, canvasWidth, canvasHeight)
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
