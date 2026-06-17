/**
 * bottomSheet.layer.spec.ts — 모달 z 레이어 토큰 계약 회귀 테스트 (이슈 #14, 결함 A).
 *
 * BottomSheet의 backdrop·panel이 z-modal 토큰 클래스를 소비함을 고정한다.
 * jsdom은 외부 tokens.css의 CSS 변수를 계산하지 못하므로 실제 paint 순서가 아닌
 * "올바른 토큰 클래스를 참조한다"는 클래스 계약을 단언한다.
 * (z-snackbar(50) < z-modal(60) 수치 상하 관계는 tokens.css 단일 지점에서 보증.)
 *
 * design-system 전용 __tests__ 디렉터리가 없어 capture __tests__에 함께 둔다.
 */
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import BottomSheet from '@/shared/design-system/BottomSheet.vue'

// Teleport를 인라인 렌더해 wrapper.find()가 동작하게 한다(foodAddSheet.spec.ts 패턴).
const TeleportStub = { template: '<slot />' }

describe('BottomSheet — z 레이어 토큰 계약(A)', () => {
  it('open=true 시 backdrop·panel이 z-modal 토큰 클래스를 소비한다', () => {
    const wrapper = mount(BottomSheet, {
      props: { open: true },
      global: { stubs: { Teleport: TeleportStub } },
    })

    // backdrop: 전체 화면을 덮는 스크림(aria-hidden + inset-0)
    const backdrop = wrapper.find('[aria-hidden="true"].fixed.inset-0')
    expect(backdrop.exists()).toBe(true)
    expect(backdrop.classes()).toContain('z-[var(--z-modal)]')

    // panel: 다이얼로그 본체
    const panel = wrapper.find('[role="dialog"]')
    expect(panel.exists()).toBe(true)
    expect(panel.classes()).toContain('z-[var(--z-modal)]')
  })
})
