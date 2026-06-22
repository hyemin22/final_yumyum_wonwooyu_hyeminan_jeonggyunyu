import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import StepsEditor from '../StepsEditor.vue'
import type { RecipeStepInput } from '@/features/recipe/api'

const INITIAL: RecipeStepInput[] = [{ text: '재료를 손질한다' }, { text: '센 불에 볶는다' }]

const mountEditor = () => mount(StepsEditor, { props: { modelValue: INITIAL } })
const lastEmit = (w: ReturnType<typeof mountEditor>) => {
  const e = w.emitted('update:modelValue')
  return e?.[e.length - 1]?.[0] as RecipeStepInput[]
}

describe('StepsEditor', () => {
  it('초기 단계를 번호와 함께 렌더한다', () => {
    const w = mountEditor()
    const areas = w.findAll('textarea')
    expect(areas).toHaveLength(2)
    expect((areas[0]!.element as HTMLTextAreaElement).value).toBe('재료를 손질한다')
    expect(w.text()).toContain('1')
    expect(w.text()).toContain('2')
  })

  it('텍스트 편집을 trim 해 emit 한다', async () => {
    const w = mountEditor()
    await w.findAll('textarea')[0]!.setValue('  재료를 한입 크기로 자른다  ')
    expect(lastEmit(w)[0]).toEqual({ text: '재료를 한입 크기로 자른다' })
  })

  it('빈 텍스트 행은 제외한다', async () => {
    const w = mountEditor()
    const addBtn = w.findAll('button').find((b) => b.text().includes('조리 단계 추가'))!
    await addBtn.trigger('click')
    expect(lastEmit(w)).toHaveLength(2)
  })

  it('삭제로 해당 단계를 제외한다', async () => {
    const w = mountEditor()
    await w.findAll('button[aria-label="단계 삭제"]')[0]!.trigger('click')
    const emitted = lastEmit(w)
    expect(emitted).toHaveLength(1)
    expect(emitted[0]!.text).toBe('센 불에 볶는다')
  })

  it('↓ 이동으로 순서를 바꾼다', async () => {
    const w = mountEditor()
    await w.findAll('button[aria-label="아래로 이동"]')[0]!.trigger('click')
    expect(lastEmit(w).map((s) => s.text)).toEqual(['센 불에 볶는다', '재료를 손질한다'])
  })
})
