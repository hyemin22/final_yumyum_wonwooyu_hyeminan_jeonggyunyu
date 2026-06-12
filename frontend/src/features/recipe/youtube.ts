/** watch?v= · youtu.be/ · /embed/ · /shorts/ 형태에서 11자 video ID를 추출한다. */
export function extractYoutubeId(url: string): string | null {
  const m = url.match(
    /(?:youtube(?:-nocookie)?\.com\/(?:watch\?(?:.*&)?v=|embed\/|shorts\/)|youtu\.be\/)([A-Za-z0-9_-]{11})/,
  )
  return m?.[1] ?? null
}

/**
 * youtube-nocookie embed URL을 만든다.
 * startSec이 있으면 해당 시점부터 자동재생 — 챕터 seek는 iframe src 교체로 구현한다
 * (IFrame Player API 대비 의존성 0 · 재로드 깜빡임은 챕터 점프 UX에서 수용).
 */
export function embedUrl(id: string, startSec?: number): string {
  const params = new URLSearchParams({ rel: '0' })
  if (startSec !== undefined && startSec > 0) {
    params.set('start', String(Math.floor(startSec)))
    params.set('autoplay', '1')
  }
  return `https://www.youtube-nocookie.com/embed/${id}?${params.toString()}`
}
