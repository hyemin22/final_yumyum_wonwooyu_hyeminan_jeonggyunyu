import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { createRouter, createWebHistory, type Router } from 'vue-router'
import ImportProgressPage from '../ImportProgressPage.vue'
import { meService } from '@/features/me/api'

// 폴링은 fake timer 로 진행. MSW(real fetch)는 fake timer 와 충돌하므로
// getImportStatus 를 직접 spy 해 결정적 상태 시퀀스를 준다.

function makeRouter(): Router {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/me/videos/import/:id', name: 'me-video-import-progress', component: ImportProgressPage, props: true },
      { path: '/me/videos/:id/edit', name: 'me-video-edit', component: { template: '<div/>' }, props: true },
      { path: '/me/recipes', name: 'me-recipes', component: { template: '<div/>' } },
    ],
  })
}

async function mountProgress(router: Router, id = '9001') {
  await router.push(`/me/videos/import/${id}`)
  return mount(ImportProgressPage, { props: { id }, global: { plugins: [router] } })
}

describe('ImportProgressPage', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.useFakeTimers()
  })
  afterEach(() => {
    vi.useRealTimers()
    vi.restoreAllMocks()
  })

  it('진행 중 단계 체크리스트를 렌더한다', async () => {
    vi.spyOn(meService, 'getImportStatus').mockResolvedValue({ status: 'processing', stage: 'transcript' })
    const w = await mountProgress(makeRouter())
    expect(w.text()).toContain('등록 중입니다')
    expect(w.text()).toContain('영상 다운로드')
    expect(w.text()).toContain('AI 레시피 분석')
    expect(w.text()).toContain('게시')
    w.unmount()
  })

  it('review 도달 시 수정 허브로 replace 한다', async () => {
    vi.spyOn(meService, 'getImportStatus').mockResolvedValue({ status: 'review' })
    const router = makeRouter()
    const w = await mountProgress(router)
    await vi.advanceTimersByTimeAsync(2000) // 첫 폴링 → review → done
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/me/videos/9001/edit')
    w.unmount()
  })

  it('라우트 id 가 바뀌면 새 id 로 재폴링하고 완료 시 그 id 편집 화면으로 간다 (param 재사용 회귀)', async () => {
    // 9001 은 계속 processing, 9002 는 review.
    vi.spyOn(meService, 'getImportStatus').mockImplementation(async (id: number) =>
      id === 9002 ? { status: 'review' } : { status: 'processing' },
    )
    const router = makeRouter()
    const w = await mountProgress(router, '9001')
    await vi.advanceTimersByTimeAsync(2000) // 9001 폴링 — processing 유지(이동 없음)
    expect(router.currentRoute.value.path).toBe('/me/videos/import/9001')

    // 같은 컴포넌트 인스턴스로 id 만 9002 로 전환
    await router.replace('/me/videos/import/9002')
    await w.setProps({ id: '9002' })
    await vi.advanceTimersByTimeAsync(2000) // 9002 폴링 → review → done
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/me/videos/9002/edit')
    w.unmount()
  })

  it('failed 면 실패 안내와 다시 시도를 보여준다', async () => {
    vi.spyOn(meService, 'getImportStatus').mockResolvedValue({ status: 'failed' })
    const w = await mountProgress(makeRouter())
    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()
    expect(w.text()).toContain('등록에 실패했어요')
    expect(w.findAll('button').some((b) => b.text().includes('다시 시도'))).toBe(true)
    w.unmount()
  })
})
