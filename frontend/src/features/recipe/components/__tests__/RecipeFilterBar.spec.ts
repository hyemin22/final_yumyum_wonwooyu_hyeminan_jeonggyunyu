import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import RecipeFilterBar, { type RecipeFilterState } from '../RecipeFilterBar.vue'

// 회귀 가드: Vue가 생략된 Boolean prop을 false로 캐스팅하는 탓에 showDifficulty/showTime이
// 생략 시 숨겨지던 버그(피드·추천 필터 미표시). withDefaults(true)로 생략 시 표시가 기본임을 고정한다.

const baseState: RecipeFilterState = { tags: [], difficulties: [], maxMinutes: null, sort: 'latest' }

function mountBar(props: Record<string, unknown> = {}) {
  return mount(RecipeFilterBar, {
    props: { modelValue: baseState, tagOptions: [], ...props },
    global: { stubs: { Teleport: true } },
  })
}

describe('RecipeFilterBar 필터 표시 기본값', () => {
  it('show-difficulty/show-time 생략 시 난이도·조리시간 그룹이 렌더된다', () => {
    const w = mountBar()
    expect(w.find('[aria-label="난이도 필터"]').exists()).toBe(true)
    expect(w.find('[aria-label="조리시간 필터"]').exists()).toBe(true)
  })

  it(':show-difficulty="false"는 난이도만 숨기고 조리시간은 유지한다', () => {
    const w = mountBar({ showDifficulty: false })
    expect(w.find('[aria-label="난이도 필터"]').exists()).toBe(false)
    expect(w.find('[aria-label="조리시간 필터"]').exists()).toBe(true)
  })
})
