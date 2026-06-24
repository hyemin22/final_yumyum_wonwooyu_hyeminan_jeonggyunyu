import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'

import PasswordStrength from '../PasswordStrength.vue'

describe('PasswordStrength', () => {
  it('renders nothing when password is empty', () => {
    const wrapper = mount(PasswordStrength, { props: { password: '' } })
    expect(wrapper.find('[role="status"]').exists()).toBe(false)
  })

  it('shows 약함 when only length condition met', () => {
    // 8자 이상, 영숫자 없음
    const wrapper = mount(PasswordStrength, { props: { password: 'abcdefgh' } })
    expect(wrapper.text()).toContain('약함')
  })

  it('shows 보통 when length + alpha+digit met', () => {
    const wrapper = mount(PasswordStrength, { props: { password: 'abcde123' } })
    expect(wrapper.text()).toContain('보통')
  })

  it('shows 강함 when all three conditions met', () => {
    const wrapper = mount(PasswordStrength, { props: { password: 'abcde12!' } })
    expect(wrapper.text()).toContain('강함')
  })

  it('aria-label reflects strength level', () => {
    const wrapper = mount(PasswordStrength, { props: { password: 'abcde12!' } })
    expect(wrapper.get('[role="status"]').attributes('aria-label')).toContain('강함')
  })

  it('renders 3 segment bars', () => {
    const wrapper = mount(PasswordStrength, { props: { password: 'abcde12!' } })
    // 3 divs inside the bar row (aria-hidden)
    const bars = wrapper.findAll('div[aria-hidden="true"]')
    expect(bars).toHaveLength(3)
  })
})
