import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'

import Checkbox from '../Checkbox.vue'

describe('Checkbox', () => {
  it('renders with label prop', () => {
    const wrapper = mount(Checkbox, { props: { label: '동의합니다', modelValue: false } })
    expect(wrapper.text()).toContain('동의합니다')
  })

  it('renders with slot content', () => {
    const wrapper = mount(Checkbox, {
      props: { modelValue: false },
      slots: { default: '<span>슬롯 라벨</span>' },
    })
    expect(wrapper.text()).toContain('슬롯 라벨')
  })

  it('emits update:modelValue on change', async () => {
    const wrapper = mount(Checkbox, { props: { modelValue: false, label: '체크' } })
    await wrapper.get('input').trigger('change')
    expect(wrapper.emitted('update:modelValue')).toEqual([[true]])
  })

  it('does not emit when disabled', async () => {
    const wrapper = mount(Checkbox, {
      props: { modelValue: false, disabled: true, label: '비활성' },
    })
    await wrapper.get('label').trigger('click')
    expect(wrapper.emitted('update:modelValue')).toBeFalsy()
  })

  it('native input checked attribute reflects modelValue (aria-checked 불필요 — 네이티브 시맨틱)', () => {
    const wrapper = mount(Checkbox, { props: { modelValue: true, label: '체크됨' } })
    // 네이티브 checkbox: :checked로 보조기술이 자동 인식. aria-checked는 role=checkbox 전용
    const input = wrapper.get('input').element as HTMLInputElement
    expect(input.checked).toBe(true)
  })

  it('native input is disabled when disabled prop is true', () => {
    const wrapper = mount(Checkbox, {
      props: { modelValue: false, disabled: true, label: '비활성' },
    })
    expect(wrapper.get('input').attributes('disabled')).toBeDefined()
  })

  it('shows check SVG only when checked', async () => {
    const wrapper = mount(Checkbox, { props: { modelValue: false, label: '체크' } })
    expect(wrapper.find('svg').exists()).toBe(false)

    await wrapper.setProps({ modelValue: true })
    expect(wrapper.find('svg').exists()).toBe(true)
  })
})
