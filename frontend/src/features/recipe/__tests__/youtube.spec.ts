import { describe, it, expect } from 'vitest'
import { extractYoutubeId, embedUrl } from '../youtube'

describe('extractYoutubeId', () => {
  it('watch?v= URL에서 ID를 추출한다', () => {
    expect(extractYoutubeId('https://www.youtube.com/watch?v=JALXIHKui7U')).toBe('JALXIHKui7U')
  })

  it('추가 쿼리 파라미터가 있어도 v=를 찾는다', () => {
    expect(extractYoutubeId('https://www.youtube.com/watch?list=PL1&v=DnQ09ZZCjCs')).toBe(
      'DnQ09ZZCjCs',
    )
  })

  it('youtu.be 단축 URL을 처리한다', () => {
    expect(extractYoutubeId('https://youtu.be/a8D11umeTJw')).toBe('a8D11umeTJw')
  })

  it('embed·shorts 경로를 처리한다', () => {
    expect(extractYoutubeId('https://www.youtube.com/embed/wVE5Sw61yDE')).toBe('wVE5Sw61yDE')
    expect(extractYoutubeId('https://www.youtube.com/shorts/VYjwOhEjR50')).toBe('VYjwOhEjR50')
  })

  it('유튜브가 아니거나 ID가 없는 URL은 null', () => {
    expect(extractYoutubeId('https://www.instagram.com/p/abc/')).toBeNull()
    expect(extractYoutubeId('https://www.youtube.com/@paik_jongwon')).toBeNull()
    expect(extractYoutubeId('not a url')).toBeNull()
  })
})

describe('embedUrl', () => {
  it('기본 embed URL을 만든다(자동재생 없음)', () => {
    const url = embedUrl('JALXIHKui7U')
    expect(url).toContain('youtube-nocookie.com/embed/JALXIHKui7U')
    expect(url).not.toContain('start=')
    expect(url).not.toContain('autoplay=')
  })

  it('startSec이 있으면 start + autoplay를 붙인다', () => {
    const url = embedUrl('JALXIHKui7U', 90.7)
    expect(url).toContain('start=90')
    expect(url).toContain('autoplay=1')
  })

  it('startSec 0은 start를 붙이지 않는다', () => {
    expect(embedUrl('JALXIHKui7U', 0)).not.toContain('start=')
  })
})
