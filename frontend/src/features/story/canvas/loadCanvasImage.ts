export interface LoadCanvasImageOptions {
  crossOrigin?: 'anonymous'
}

export async function loadCanvasImage(
  url: string,
  options: LoadCanvasImageOptions = {},
): Promise<HTMLImageElement> {
  if (!url) {
    throw new Error('Story image URL is required.')
  }

  return new Promise((resolve, reject) => {
    const image = new Image()

    if (options.crossOrigin) {
      image.crossOrigin = options.crossOrigin
    }
    image.decoding = 'async'

    image.onload = () => resolve(image)
    image.onerror = () => reject(new Error(`Failed to load story image: ${url}`))

    image.src = url
  })
}
