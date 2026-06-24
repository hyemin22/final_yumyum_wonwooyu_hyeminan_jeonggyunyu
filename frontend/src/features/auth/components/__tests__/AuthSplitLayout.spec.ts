import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'

import AuthSplitLayout from '../AuthSplitLayout.vue'

describe('AuthSplitLayout', () => {
  it('renders hero aside and form main', () => {
    const wrapper = mount(AuthSplitLayout, {
      slots: { default: '<p>폼 콘텐츠</p>' },
    })
    expect(wrapper.find('aside').exists()).toBe(true)
    expect(wrapper.find('main').exists()).toBe(true)
    expect(wrapper.text()).toContain('폼 콘텐츠')
  })

  it('shows SNAPEAT · 2026 in hero', () => {
    const wrapper = mount(AuthSplitLayout)
    expect(wrapper.get('aside').text()).toContain('SNAPEAT · 2026')
  })

  it('shows SnapEat brand in hero', () => {
    const wrapper = mount(AuthSplitLayout)
    expect(wrapper.get('aside').text()).toContain('SnapEat')
  })

  it('renders hero-heading slot', () => {
    const wrapper = mount(AuthSplitLayout, {
      slots: { 'hero-heading': '찍어두면 레시피가 됩니다' },
    })
    expect(wrapper.get('aside').text()).toContain('찍어두면 레시피가 됩니다')
  })

  it('renders hero-eyebrow slot when thumbnails is false', () => {
    const wrapper = mount(AuthSplitLayout, {
      props: { thumbnails: false },
      slots: { 'hero-eyebrow': 'ACCOUNT · RECOVERY' },
    })
    expect(wrapper.get('aside').text()).toContain('ACCOUNT · RECOVERY')
  })

  it('shows todayBadge instead of hero-eyebrow slot when thumbnails is true', () => {
    const wrapper = mount(AuthSplitLayout, {
      props: { thumbnails: true, todayBadge: 'TODAY · JUN 23' },
      slots: {
        'hero-eyebrow': 'SHOULD NOT SHOW',
        default: '',
      },
    })
    expect(wrapper.get('aside').text()).toContain('TODAY · JUN 23')
    expect(wrapper.get('aside').text()).not.toContain('SHOULD NOT SHOW')
  })

  it('renders 3 thumbnail tiles when thumbnails prop is true', () => {
    const wrapper = mount(AuthSplitLayout, { props: { thumbnails: true, todayBadge: 'TODAY · JUN 23' } })
    const tiles = wrapper.findAll('[aria-hidden="true"]')
    expect(tiles).toHaveLength(3)
  })

  it('does not render thumbnail tiles when thumbnails is false', () => {
    const wrapper = mount(AuthSplitLayout, { props: { thumbnails: false } })
    // aria-hidden tiles come from thumbnails only
    const tileDivs = wrapper.findAll('[aria-hidden="true"]')
    expect(tileDivs).toHaveLength(0)
  })

  it('renders mobile-top slot content', () => {
    const wrapper = mount(AuthSplitLayout, {
      slots: { 'mobile-top': '<button>← 뒤로</button>' },
    })
    expect(wrapper.text()).toContain('← 뒤로')
  })
})
