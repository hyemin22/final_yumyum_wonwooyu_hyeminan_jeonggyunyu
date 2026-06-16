import { describe, it, expect, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia, type Pinia } from 'pinia'
import { createRouter, createMemoryHistory, type Router } from 'vue-router'
import { defineComponent, h } from 'vue'
import AppLayout from '../AppLayout.vue'

// 합성 페이지 — 실 라우트와 독립. 식별용 텍스트만 렌더.
const PageA = defineComponent({ render: () => h('div', { class: 'page-a' }, 'PAGE_A') })
const PageB = defineComponent({ render: () => h('div', { class: 'page-b' }, 'PAGE_B') })
const Plain = defineComponent({ render: () => h('div', { class: 'plain' }, 'PLAIN') })

// 합성 라우트 — meta 를 인라인으로 정의해 크롬 동작을 독립적으로 검증.
function makeRouter(): Router {
  return createRouter({
    history: createMemoryHistory(),
    routes: [
      // 두 크롬 라우트 — 헤더 영속성 검증용
      {
        path: '/a',
        name: 'a',
        component: PageA,
        meta: { chrome: true, variant: 'home', title: '에이', tab: 'home' },
      },
      {
        path: '/b',
        name: 'b',
        component: PageB,
        meta: { chrome: true, variant: 'home', title: '비', tab: 'feed' },
      },
      // chrome:true 인데 variant 없음 — Home 케이스(데스크톱 웹 바 O, 모바일 헤더 X)
      {
        path: '/c',
        name: 'c',
        component: PageA,
        meta: { chrome: true, tab: 'home' },
      },
      // meta 없는 라우트 — bare 검증용
      { path: '/plain', name: 'plain', component: Plain },
      // tab-only / variant 검증용
      {
        path: '/back',
        name: 'back',
        component: PageA,
        meta: { chrome: true, variant: 'back', title: '뒤로', backTo: '/plain' },
      },
      // 검색 페이지(C7 FeedSearch) — variant:'back' + search:true → 모바일 바가 폼 teleport 영역.
      {
        path: '/search',
        name: 'search',
        component: PageB,
        meta: { chrome: true, variant: 'back', search: true },
      },
      { path: '/capture', name: 'capture', component: { template: '<div/>' } },
      { path: '/me', name: 'me', component: { template: '<div/>' } },
      { path: '/feed/search', name: 'feed-search', component: { template: '<div/>' } },
    ],
  })
}

async function mountLayout(router: Router, pinia: Pinia, path = '/plain') {
  await router.push(path)
  await router.isReady()
  const wrapper = mount(AppLayout, { global: { plugins: [router, pinia] } })
  await wrapper.vm.$nextTick()
  return wrapper
}

describe('AppLayout', () => {
  let pinia: Pinia

  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('두 크롬 라우트 간 이동에도 헤더가 단일·영속 mount 로 유지된다', async () => {
    const router = makeRouter()
    const wrapper = await mountLayout(router, pinia, '/a')

    expect(wrapper.findAll('header').length).toBe(1)
    const headerBefore = wrapper.find('header').element

    await router.push('/b')
    await wrapper.vm.$nextTick()

    // 여전히 헤더는 정확히 1개 — 언마운트/리마운트 없음.
    expect(wrapper.findAll('header').length).toBe(1)
    // 동일 DOM 엘리먼트 식별자 유지 → 영속 mount 임을 보장.
    expect(wrapper.find('header').element).toBe(headerBefore)
    // 페이지(RouterView)는 교체됨.
    expect(wrapper.text()).toContain('PAGE_B')
    expect(wrapper.text()).not.toContain('PAGE_A')
  })

  it('meta.chrome 이 없는 라우트는 헤더/탭바 없이 bare 로 렌더한다', async () => {
    const wrapper = await mountLayout(makeRouter(), pinia, '/plain')

    expect(wrapper.find('header').exists()).toBe(false)
    expect(wrapper.find('[role="tablist"]').exists()).toBe(false)
    expect(wrapper.text()).toContain('PLAIN')
    // wrapper 루트는 min-h-dvh div 하나뿐.
    expect(wrapper.classes()).toContain('min-h-dvh')
  })

  it('meta.title/variant 가 헤더 콘텐츠를 결정한다', async () => {
    const wrapper = await mountLayout(makeRouter(), pinia, '/a')

    // variant=home + title=에이 → 모바일 헤더 제목 렌더.
    expect(wrapper.find('header').text()).toContain('에이')

    // variant=back + backTo → 뒤로 버튼 노출.
    await wrapper.vm.$router.push('/back')
    await wrapper.vm.$nextTick()

    expect(wrapper.find('header').text()).toContain('뒤로')
    expect(wrapper.find('header button[aria-label="뒤로"]').exists()).toBe(true)
  })

  it('chrome:true 이고 variant 가 없으면 데스크톱 웹 바만(모바일 헤더 없이) 렌더한다', async () => {
    // jsdom 은 CSS 미디어쿼리를 평가하지 않으므로 md:hidden/md:flex 양 서브트리가 모두 DOM 에 존재.
    // 가시성(CSS)이 아니라 v-if 로 제어되는 엘리먼트 '존재'로 검증한다.
    const wrapper = await mountLayout(makeRouter(), pinia, '/c')

    const header = wrapper.find('header')
    expect(header.exists()).toBe(true)

    // 데스크톱 웹 바: chrome:true 면 variant 무관하게 항상 렌더 → 로고/네비 마커 존재.
    expect(header.text()).toContain('nyamnyam')
    expect(header.find('a[href="/home"]').exists()).toBe(true)

    // 모바일 헤더: variant 가 없으므로 v-if 로 미렌더 → 제목 h1·뒤로 버튼 부재.
    expect(header.find('h1').exists()).toBe(false)
    expect(header.find('button[aria-label="뒤로"]').exists()).toBe(false)
  })

  it('variant 라우트에서 헤더 teleport 슬롯이 모바일 바 우측 액션 영역 안에 존재한다', async () => {
    // 페이지 주입 teleport 타겟(#app-header-slot)은 모바일 헤더 바 안에 위치해야 한다.
    const wrapper = await mountLayout(makeRouter(), pinia, '/a')

    const mobileBar = wrapper.find('header > div.md\\:hidden')
    expect(mobileBar.exists()).toBe(true)
    expect(mobileBar.find('#app-header-slot').exists()).toBe(true)
  })

  it('검색 페이지(variant:back + search)는 모바일 바에 검색 슬롯을 두고 제목·뒤로는 미렌더한다', async () => {
    const router = makeRouter()
    const wrapper = await mountLayout(router, pinia, '/search')

    const mobileBar = wrapper.find('header > div.md\\:hidden')
    expect(mobileBar.exists()).toBe(true)

    // 검색 폼 teleport 영역이 존재한다.
    expect(mobileBar.find('#app-header-search-slot').exists()).toBe(true)

    // 검색 모드에서는 셸 제목·뒤로 버튼·🔍 네비를 미렌더(페이지 폼이 대체).
    expect(mobileBar.find('h1').exists()).toBe(false)
    expect(mobileBar.find('button[aria-label="뒤로"]').exists()).toBe(false)
    expect(mobileBar.find('button[aria-label="검색"]').exists()).toBe(false)

    // 일반 back 라우트는 여전히 뒤로 버튼 + 제목을 렌더하고 검색 슬롯은 없다.
    await router.push('/back')
    await wrapper.vm.$nextTick()
    const backBar = wrapper.find('header > div.md\\:hidden')
    expect(backBar.find('button[aria-label="뒤로"]').exists()).toBe(true)
    expect(backBar.text()).toContain('뒤로')
    expect(backBar.find('#app-header-search-slot').exists()).toBe(false)
  })

  it('meta.tab 이 있으면 TabBar 를 올바른 active 로 노출한다', async () => {
    const router = makeRouter()
    const wrapper = await mountLayout(router, pinia, '/a')

    const tablist = wrapper.find('[role="tablist"]')
    expect(tablist.exists()).toBe(true)

    // tab='home' → 홈 탭 aria-selected.
    const selected = tablist.findAll('[role="tab"]').filter((t) => t.attributes('aria-selected') === 'true')
    expect(selected.length).toBe(1)
    expect(tablist.find('[role="tab"][aria-selected="true"]').text()).toContain('홈')

    // tab 이 없는 라우트로 이동하면 TabBar 사라짐.
    await router.push('/plain')
    await wrapper.vm.$nextTick()
    expect(wrapper.find('[role="tablist"]').exists()).toBe(false)
  })
})
