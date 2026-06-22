import { describe, it, expect, vi } from 'vitest'
import { ref } from 'vue'
import { moveItem, useSortable } from '../useSortable'

describe('moveItem', () => {
  it('from→to 로 항목을 옮긴다', () => {
    const a = ['a', 'b', 'c']
    moveItem(a, 0, 2)
    expect(a).toEqual(['b', 'c', 'a'])
    const b = ['a', 'b', 'c']
    moveItem(b, 2, 0)
    expect(b).toEqual(['c', 'a', 'b'])
  })

  it('동일 인덱스·범위 밖은 변경 없음', () => {
    const a = ['a', 'b', 'c']
    moveItem(a, 1, 1)
    moveItem(a, -1, 0)
    moveItem(a, 0, 5)
    expect(a).toEqual(['a', 'b', 'c'])
  })
})

describe('useSortable ↑↓ 보조', () => {
  function setup(items: string[]) {
    const arr = ref(items)
    const moveSpy = vi.fn((from: number, to: number) => moveItem(arr.value, from, to))
    const s = useSortable({
      container: ref(null),
      count: () => arr.value.length,
      move: moveSpy,
    })
    return { arr, moveSpy, ...s }
  }

  it('moveUp/moveDown 가 경계 안에서만 move 를 호출한다', () => {
    const { arr, moveUp, moveDown, canMoveUp, canMoveDown } = setup(['a', 'b', 'c'])

    expect(canMoveUp(0)).toBe(false)
    expect(canMoveDown(2)).toBe(false)
    expect(canMoveUp(1)).toBe(true)
    expect(canMoveDown(1)).toBe(true)

    moveUp(0) // no-op
    expect(arr.value).toEqual(['a', 'b', 'c'])

    moveDown(0) // a↔b
    expect(arr.value).toEqual(['b', 'a', 'c'])

    moveUp(2) // c↔a
    expect(arr.value).toEqual(['b', 'c', 'a'])
  })
})
