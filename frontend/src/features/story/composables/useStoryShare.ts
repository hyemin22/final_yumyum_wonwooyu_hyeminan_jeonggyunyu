import { computed } from 'vue'

interface NativeBridgeSharePayload {
  fileName: string
  mimeType: string
  base64Data: string
}

interface NativeStoryShareBridge {
  shareStoryFile?: (payload: NativeBridgeSharePayload) => Promise<void> | void
}

declare global {
  interface Window {
    __APP_BRIDGE__?: NativeStoryShareBridge
  }
}

export interface ShareStoryBlobOptions {
  fileName?: string
  mimeType?: string
  title?: string
  text?: string
}

function blobToFile(blob: Blob, fileName: string): File {
  return new File([blob], fileName, {
    type: blob.type || 'image/png',
    lastModified: Date.now(),
  })
}

function blobToDataUrl(blob: Blob): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => {
      if (typeof reader.result !== 'string') {
        reject(new Error('Failed to read story Blob as data URL.'))
        return
      }

      resolve(reader.result)
    }
    reader.onerror = () => reject(new Error('Failed to read story Blob for native share.'))
    reader.readAsDataURL(blob)
  })
}

function triggerDownload(blob: Blob, fileName: string): void {
  if (typeof document === 'undefined') {
    throw new Error('Story download is unavailable in this environment.')
  }

  const objectUrl = URL.createObjectURL(blob)
  const anchor = document.createElement('a')

  anchor.href = objectUrl
  anchor.download = fileName
  anchor.rel = 'noopener'
  document.body.appendChild(anchor)
  anchor.click()
  anchor.remove()

  URL.revokeObjectURL(objectUrl)
}

async function shareViaNativeBridge(
  bridge: NativeStoryShareBridge,
  blob: Blob,
  fileName: string,
  mimeType: string,
): Promise<boolean> {
  if (!bridge.shareStoryFile) return false

  const dataUrl = await blobToDataUrl(blob)
  const base64Data = dataUrl.includes(',') ? (dataUrl.split(',')[1] ?? '') : dataUrl

  await bridge.shareStoryFile({
    fileName,
    mimeType,
    base64Data,
  })

  return true
}

export function useStoryShare() {
  const bridgeAvailable = computed(
    () => typeof window !== 'undefined' && Boolean(window.__APP_BRIDGE__?.shareStoryFile),
  )
  const webShareAvailable = computed(
    () => typeof navigator !== 'undefined' && typeof navigator.share === 'function',
  )

  async function downloadStoryBlob(blob: Blob, options: ShareStoryBlobOptions = {}): Promise<void> {
    const fileName = options.fileName ?? 'story.png'
    triggerDownload(blob, fileName)
  }

  async function shareStoryBlob(blob: Blob, options: ShareStoryBlobOptions = {}): Promise<'bridge' | 'web-share' | 'download'> {
    const fileName = options.fileName ?? 'story.png'
    const mimeType = options.mimeType ?? blob.type ?? 'image/png'

    if (typeof window !== 'undefined' && bridgeAvailable.value && window.__APP_BRIDGE__) {
      const shared = await shareViaNativeBridge(window.__APP_BRIDGE__, blob, fileName, mimeType)
      if (shared) return 'bridge'
    }

    if (webShareAvailable.value) {
      const file = blobToFile(blob, fileName)
      const shareData: ShareData = {
        files: [file],
        ...(options.title ? { title: options.title } : {}),
        ...(options.text ? { text: options.text } : {}),
      }

      if (typeof navigator.canShare === 'function' && !navigator.canShare({ files: [file] })) {
        await downloadStoryBlob(blob, options)
        return 'download'
      }

      await navigator.share(shareData)
      return 'web-share'
    }

    await downloadStoryBlob(blob, options)
    return 'download'
  }

  return {
    bridgeAvailable,
    webShareAvailable,
    downloadStoryBlob,
    shareStoryBlob,
  }
}
