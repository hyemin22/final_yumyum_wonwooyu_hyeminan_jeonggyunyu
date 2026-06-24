import { mount } from '@vue/test-utils'
import { describe, expect, it, vi } from 'vitest'

import BottomSheet from '../BottomSheet.vue'
import Button from '../Button.vue'
import Card from '../Card.vue'
import Input from '../Input.vue'
import TabBar from '../TabBar.vue'

describe('Button', () => {
  it.each(['primary', 'secondary', 'ghost', 'accent', 'kakao'] as const)(
    'renders variant %s without throwing',
    (variant) => {
      const wrapper = mount(Button, { props: { variant }, slots: { default: 'Label' } })
      expect(wrapper.get('button').text()).toBe('Label')
    },
  )

  it('is disabled and aria-disabled when disabled prop is true', () => {
    const wrapper = mount(Button, { props: { disabled: true }, slots: { default: 'Label' } })
    const btn = wrapper.get('button')
    expect(btn.attributes('disabled')).toBeDefined()
    expect(btn.attributes('aria-disabled')).toBe('true')
  })
})

describe('design-system accessibility contracts', () => {
  it('prefers the error message for Input aria-describedby when both helper and error exist', () => {
    const wrapper = mount(Input, {
      props: { helper: 'helper text', error: 'error text' },
    })

    const input = wrapper.get('input')
    const describedBy = input.attributes('aria-describedby')?.split(' ') ?? []

    expect(describedBy).toHaveLength(1)
    expect(wrapper.find(`[id="${describedBy[0]}"]`).text()).toBe('error text')
    expect(wrapper.get('p[hidden]').text()).toBe('helper text')
  })

  it.each(['Enter', ' '])('activates an interactive Card with %j', async (key) => {
    const onClick = vi.fn()
    const wrapper = mount(Card, {
      props: { interactive: true },
      attrs: { onClick },
    })

    expect(wrapper.attributes('role')).toBe('button')
    expect(wrapper.attributes('tabindex')).toBe('0')

    await wrapper.trigger('keydown', { key })

    expect(onClick).toHaveBeenCalledOnce()
  })

  describe('BottomSheet', () => {
    // BottomSheet은 Teleport to="#overlays"를 사용하므로 wrapper 안이 아닌
    // document 전역에서 querying.
    it('open 시 role=dialog·aria-modal·가시 닫기 버튼 노출', async () => {
      const wrapper = mount(BottomSheet, {
        props: { open: true, title: '테스트 시트' },
        attachTo: document.body,
      })

      const dialog = document.querySelector('[role="dialog"]')
      expect(dialog).not.toBeNull()
      expect(dialog?.getAttribute('aria-modal')).toBe('true')
      expect(dialog?.getAttribute('aria-label')).toBe('테스트 시트')

      const closeBtn = document.querySelector('button[aria-label="닫기"]')
      expect(closeBtn).not.toBeNull()

      wrapper.unmount()
    })

    it('닫기 버튼 클릭 시 close 이벤트 emit', async () => {
      const wrapper = mount(BottomSheet, {
        props: { open: true, title: '테스트 시트' },
        attachTo: document.body,
      })

      const closeBtn = document.querySelector<HTMLButtonElement>('button[aria-label="닫기"]')
      expect(closeBtn).not.toBeNull()
      closeBtn!.click()
      await new Promise((r) => setTimeout(r, 0))

      expect(wrapper.emitted('close')).toBeTruthy()

      wrapper.unmount()
    })

    it('open=false 시 dialog 미렌더', () => {
      const wrapper = mount(BottomSheet, {
        props: { open: false, title: '숨긴 시트' },
        attachTo: document.body,
      })

      expect(document.querySelector('[role="dialog"]')).toBeNull()

      wrapper.unmount()
    })
  })

  it('uses navigation semantics and marks only the active TabBar link', () => {
    const wrapper = mount(TabBar, {
      props: { active: 'home' },
      global: {
        stubs: {
          RouterLink: {
            props: ['to'],
            template: '<a :href="to"><slot /></a>',
          },
        },
      },
    })

    expect(wrapper.get('nav').attributes('role')).toBeUndefined()

    const links = wrapper.findAll('a')
    expect(links.every((link) => link.attributes('role') === undefined)).toBe(true)
    expect(links.every((link) => link.attributes('aria-selected') === undefined)).toBe(true)
    expect(wrapper.get('a[href="/home"]').attributes('aria-current')).toBe('page')
    expect(
      links
        .filter((link) => link.attributes('href') !== '/home')
        .every((link) => link.attributes('aria-current') === undefined),
    ).toBe(true)
  })
})
