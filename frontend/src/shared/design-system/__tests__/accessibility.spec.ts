import { mount } from '@vue/test-utils'
import { describe, expect, it, vi } from 'vitest'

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
