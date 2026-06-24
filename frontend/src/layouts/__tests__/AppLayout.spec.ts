import { describe, it, expect, beforeEach } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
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
  const wrapper = mount(AppLayout, {
    global: {
      plugins: [router, pinia],
      stubs: { Teleport: true },
    },
  })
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

  it('chrome:true 이고 variant 가 없으면 데스크톱 웹 바만 보이고 모바일 바는 v-show 로 숨긴다', async () => {
    // jsdom 은 CSS 미디어쿼리를 평가하지 않으므로 md:hidden/md:flex 서브트리가 모두 DOM 에 존재.
    // 모바일 바는 teleport 슬롯 보존을 위해 항상 DOM 에 두고 가시성만 v-show 로 제어한다.
    const wrapper = await mountLayout(makeRouter(), pinia, '/c')

    const header = wrapper.find('header')
    expect(header.exists()).toBe(true)

    // 데스크톱 웹 바: chrome:true 면 variant 무관하게 항상 렌더 → 로고/네비 마커 존재.
    expect(header.text()).toContain('SnapEat')
    expect(header.find('a[href="/home"]').exists()).toBe(true)

    // 모바일 바(검색·일반)는 DOM 에 상주하지만 variant 없으니 v-show 로 모두 숨김.
    const bars = header.findAll('div.md\\:hidden')
    const searchBar = bars[0]!
    const normalBar = bars[1]!
    expect(searchBar.isVisible()).toBe(false)
    expect(normalBar.isVisible()).toBe(false)
  })

  it('teleport 슬롯(검색·액션·데스크톱검색)은 크롬 헤더에 항상 존재하고 전환에도 제거되지 않는다', async () => {
    // 슬롯이 라우트 전환 중 먼저 사라지면 target-not-found/moveTeleport 크래시가 난다.
    // 검색→탭→variant 없는 라우트로 옮겨도 세 슬롯이 DOM 에서 제거되지 않아야 한다(불변식 6).
    const router = makeRouter()
    const wrapper = await mountLayout(router, pinia, '/search')
    const header = wrapper.find('header')
    expect(header.find('#app-header-search-slot').exists()).toBe(true)
    expect(header.find('#app-header-slot').exists()).toBe(true)
    expect(header.find('#app-header-search-slot-desktop').exists()).toBe(true)

    for (const path of ['/a', '/c', '/back']) {
      await router.push(path)
      await wrapper.vm.$nextTick()
      expect(header.find('#app-header-search-slot').exists()).toBe(true)
      expect(header.find('#app-header-slot').exists()).toBe(true)
      expect(header.find('#app-header-search-slot-desktop').exists()).toBe(true)
    }
  })

  it('검색 페이지(variant:back + search)는 검색 바를 표시하고 일반 바는 v-show 로 숨긴다', async () => {
    const wrapper = await mountLayout(makeRouter(), pinia, '/search')

    const header = wrapper.find('header')
    const bars = header.findAll('div.md\\:hidden')
    const searchBar = bars[0]!
    const normalBar = bars[1]!

    // 검색 바: 표시 + 검색 폼 teleport 슬롯 보유.
    expect(searchBar.isVisible()).toBe(true)
    expect(searchBar.find('#app-header-search-slot').exists()).toBe(true)
    // 일반 바: DOM 에 있으나 검색 모드에서 v-show 로 숨김(제목·뒤로·🔍 미표시).
    expect(normalBar.isVisible()).toBe(false)
  })

  it('데스크톱 웹 바(검색 페이지): 실제 검색 슬롯 표시, 가짜 pill 버튼 숨김', async () => {
    // 검색 페이지(isSearchPage=true): 슬롯이 가시, pill 이 불가시 — v-show 독립 검증.
    // navigation 후 isVisible 갱신 타이밍에 의존하지 않도록 fresh mount 로 테스트.
    const wrapper = await mountLayout(makeRouter(), pinia, '/search')
    const header = wrapper.find('header')

    const desktopSlot = header.find('#app-header-search-slot-desktop')
    const pillBtn = header.find('button[aria-label="레시피 검색"]')
    expect(desktopSlot.exists()).toBe(true)
    expect(desktopSlot.isVisible()).toBe(true)
    expect(pillBtn.exists()).toBe(true)
    expect(pillBtn.isVisible()).toBe(false)
  })

  it('데스크톱 웹 바(비검색 페이지): 가짜 pill 버튼 표시, 검색 슬롯 숨김', async () => {
    // 비검색 chrome 라우트(isSearchPage=false): pill 이 가시, 슬롯이 불가시.
    const wrapper = await mountLayout(makeRouter(), pinia, '/c')
    const header = wrapper.find('header')

    expect(header.find('#app-header-search-slot-desktop').isVisible()).toBe(false)
    expect(header.find('button[aria-label="레시피 검색"]').isVisible()).toBe(true)
  })

  it('meta.tab 이 있으면 TabBar 를 올바른 active 로 노출한다', async () => {
    const router = makeRouter()
    const wrapper = await mountLayout(router, pinia, '/a')

    const tabBar = wrapper.find('nav[aria-label="주요 탭"]')
    expect(tabBar.exists()).toBe(true)

    // tab='home' → 홈 링크만 현재 페이지로 표시.
    expect(tabBar.find('a[href="/home"]').attributes('aria-current')).toBe('page')
    expect(
      tabBar
        .findAll('a')
        .filter((link) => link.attributes('href') !== '/home')
        .every((link) => link.attributes('aria-current') === undefined),
    ).toBe(true)

    // tab 이 없는 라우트로 이동하면 TabBar 사라짐.
    await router.push('/plain')
    await wrapper.vm.$nextTick()
    expect(wrapper.find('nav[aria-label="주요 탭"]').exists()).toBe(false)
  })

  it('FAB을 누르면 기록 선택 시트와 두 액션을 노출한다', async () => {
    const wrapper = await mountLayout(makeRouter(), pinia, '/a')

    await wrapper.get('button[aria-label="기록 메뉴 열기"]').trigger('click')

    const dialog = wrapper.get('[role="dialog"]')
    expect(dialog.text()).toContain('무엇을 만들까요?')
    expect(dialog.get('button:not([disabled])').text()).toContain('끼니 기록')
    expect(dialog.get('button[disabled]').text()).toContain('스토리 만들기')
    expect(dialog.get('button[disabled]').text()).toContain('준비 중')
  })

  it('끼니 기록을 선택하면 시트를 닫고 /capture 로 이동한다', async () => {
    const router = makeRouter()
    const wrapper = await mountLayout(router, pinia, '/a')

    await wrapper.get('button[aria-label="기록 메뉴 열기"]').trigger('click')
    await wrapper.get('[role="dialog"] button:not([disabled])').trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.path).toBe('/capture')
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false)
  })

  it('선택 시트가 열린 상태에서 라우트가 바뀌면 시트를 닫는다', async () => {
    const router = makeRouter()
    const wrapper = await mountLayout(router, pinia, '/a')

    await wrapper.get('button[aria-label="기록 메뉴 열기"]').trigger('click')
    expect(wrapper.find('[role="dialog"]').exists()).toBe(true)

    await router.push('/b')
    await wrapper.vm.$nextTick()

    expect(wrapper.find('[role="dialog"]').exists()).toBe(false)
  })
})
