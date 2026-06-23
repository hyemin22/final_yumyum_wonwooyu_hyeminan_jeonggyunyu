import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import { createRouter, createWebHistory } from 'vue-router'

import MyBreadcrumb from '../MyBreadcrumb.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [{ path: '/:pathMatch(.*)*', component: { template: '<div />' } }],
})

describe('MyBreadcrumb', () => {
  it('nav에 aria-label="브레드크럼"이 있다', () => {
    const wrapper = mount(MyBreadcrumb, {
      props: { crumbs: [{ label: '마이' }] },
      global: { plugins: [router] },
    })
    expect(wrapper.find('nav').attributes('aria-label')).toBe('브레드크럼')
  })

  it('단일 크럼: span[aria-current="page"] 렌더, RouterLink 없음', () => {
    const wrapper = mount(MyBreadcrumb, {
      props: { crumbs: [{ label: '마이' }] },
      global: { plugins: [router] },
    })
    const span = wrapper.find('span[aria-current="page"]')
    expect(span.exists()).toBe(true)
    expect(span.text()).toBe('마이')
    expect(wrapper.findComponent({ name: 'RouterLink' }).exists()).toBe(false)
  })

  it('2개 크럼: 첫 번째 RouterLink, 두 번째 span[aria-current="page"]', () => {
    const wrapper = mount(MyBreadcrumb, {
      props: {
        crumbs: [
          { label: '마이', to: '/me' },
          { label: '설정' },
        ],
      },
      global: { plugins: [router] },
    })
    const links = wrapper.findAllComponents({ name: 'RouterLink' })
    expect(links).toHaveLength(1)
    expect(links[0]!.text()).toBe('마이')
    const span = wrapper.find('span[aria-current="page"]')
    expect(span.text()).toBe('설정')
  })

  it('3개 크럼: 처음 둘 RouterLink, 마지막 span[aria-current="page"]', () => {
    const wrapper = mount(MyBreadcrumb, {
      props: {
        crumbs: [
          { label: '마이', to: '/me' },
          { label: '설정', to: '/me/settings' },
          { label: '비밀번호 변경' },
        ],
      },
      global: { plugins: [router] },
    })
    const links = wrapper.findAllComponents({ name: 'RouterLink' })
    expect(links).toHaveLength(2)
    expect(links[0]!.text()).toBe('마이')
    expect(links[1]!.text()).toBe('설정')
    const span = wrapper.find('span[aria-current="page"]')
    expect(span.text()).toBe('비밀번호 변경')
  })

  it('구분자 › 가 항목 사이에 aria-hidden="true" span으로 렌더됨', () => {
    const wrapper = mount(MyBreadcrumb, {
      props: {
        crumbs: [
          { label: '마이', to: '/me' },
          { label: '설정', to: '/me/settings' },
          { label: '비밀번호 변경' },
        ],
      },
      global: { plugins: [router] },
    })
    const separators = wrapper.findAll('span[aria-hidden="true"]')
    // 3개 크럼 → 구분자 2개
    expect(separators).toHaveLength(2)
    separators.forEach((sep) => {
      expect(sep.text()).toBe('›')
    })
  })
})
