import { describe, it, expect, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { createRouter, createWebHistory, type Router } from 'vue-router'
import { server } from '@/mocks/server'
import { http, HttpResponse } from 'msw'
import ImportVideoPage from '../ImportVideoPage.vue'

const BASE = 'http://localhost:3000'

// MSW(node fetch)는 매크로태스크 후 해소되므로 setTimeout 으로 플러시한다(RecipeDetailPage.spec 패턴).
const flush = () => new Promise((r) => setTimeout(r, 50))

function makeRouter(): Router {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/me/videos/import', name: 'me-video-import', component: ImportVideoPage },
      { path: '/me/videos/import/:id', name: 'me-video-import-progress', component: { template: '<div/>' }, props: true },
    ],
  })
}

async function mountPage(router: Router) {
  await router.push('/me/videos/import')
  const wrapper = mount(ImportVideoPage, { global: { plugins: [router], stubs: { Teleport: true } } })
  await flush()
  return wrapper
}

const urlInput = (w: Awaited<ReturnType<typeof mountPage>>) => w.find('#import-url')
const submitBtn = (w: Awaited<ReturnType<typeof mountPage>>) =>
  w.findAll('button').find((b) => b.text().includes('등록하기'))!

describe('ImportVideoPage', () => {
  beforeEach(() => setActivePinia(createPinia()))

  it('유효하지 않은 링크면 등록 버튼이 비활성', async () => {
    const w = await mountPage(makeRouter())
    await urlInput(w).setValue('그냥 텍스트')
    expect(submitBtn(w).attributes('disabled')).toBeDefined()
  })

  it('유튜브 링크 등록 → 진행 화면으로 이동한다', async () => {
    const router = makeRouter()
    const w = await mountPage(router)
    await urlInput(w).setValue('https://youtu.be/abcdefghijk')
    expect(submitBtn(w).attributes('disabled')).toBeUndefined()
    await w.find('form').trigger('submit')
    await flush()
    expect(router.currentRoute.value.path).toMatch(/^\/me\/videos\/import\/\d+$/)
  })

  it('중복 URL(409) 이면 안내 메시지를 보여준다', async () => {
    server.use(
      http.post(`${BASE}/my-recipes/import`, () =>
        HttpResponse.json({ code: 'RECIPE_URL_DUPLICATE', detail: '중복' }, { status: 409 }),
      ),
    )
    const w = await mountPage(makeRouter())
    await urlInput(w).setValue('https://youtu.be/abcdefghijk')
    await w.find('form').trigger('submit')
    await flush()
    expect(w.text()).toContain('이미 등록한 영상이에요.')
  })

  it('Instagram 탭은 준비중 비활성으로 표시한다', async () => {
    const w = await mountPage(makeRouter())
    expect(w.text()).toContain('준비중')
    expect(w.text()).toContain('Instagram')
  })
})
