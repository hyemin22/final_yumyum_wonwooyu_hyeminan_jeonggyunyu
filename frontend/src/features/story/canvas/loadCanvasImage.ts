export async function loadCanvasImage(url: string): Promise<HTMLImageElement> {
  if (!url) {
    throw new Error('Story image URL is required.')
  }

  return new Promise((resolve, reject) => {
    const image = new Image()

    // cross-origin presigned URLs must set CORS mode before src assignment.
    image.crossOrigin = 'anonymous'
    image.decoding = 'async'

    image.onload = () => resolve(image)
    image.onerror = () => reject(new Error(`Failed to load story image: ${url}`))

    image.src = url
  })
}
