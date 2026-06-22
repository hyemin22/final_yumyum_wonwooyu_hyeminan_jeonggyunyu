import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import IngredientsEditor from '../IngredientsEditor.vue'
import type { RecipeIngredientInput } from '@/features/recipe/api'

const INITIAL: RecipeIngredientInput[] = [
  { name: '닭가슴살', amount: 150, unit: 'g' },
  { name: '양파', amount: 0.5, unit: '개' },
]

const mountEditor = () => mount(IngredientsEditor, { props: { modelValue: INITIAL } })
const lastEmit = (w: ReturnType<typeof mountEditor>) => {
  const e = w.emitted('update:modelValue')
  return e?.[e.length - 1]?.[0] as RecipeIngredientInput[]
}

describe('IngredientsEditor', () => {
  it('초기 재료를 이름·수량(formatQuantity)으로 렌더한다', () => {
    const w = mountEditor()
    const names = w.findAll('input[aria-label="재료명"]')
    const qty = w.findAll('input[aria-label="수량"]')
    expect((names[0]!.element as HTMLInputElement).value).toBe('닭가슴살')
    expect((qty[0]!.element as HTMLInputElement).value).toBe('150g')
    expect((qty[1]!.element as HTMLInputElement).value).toBe('0.5개')
  })

  it('수량 편집 시 선행 숫자→amount·나머지→unit 로 파싱해 emit 한다', async () => {
    const w = mountEditor()
    await w.findAll('input[aria-label="수량"]')[0]!.setValue('200g')
    expect(lastEmit(w)[0]).toEqual({ name: '닭가슴살', amount: 200, unit: 'g' })
  })

  it("'약간' 같은 무수량은 amount=null 로 emit 한다", async () => {
    const w = mountEditor()
    await w.findAll('input[aria-label="수량"]')[1]!.setValue('약간')
    expect(lastEmit(w)[1]).toEqual({ name: '양파', amount: null, unit: '약간' })
  })

  it('빈 이름 행 추가는 페이로드에서 제외한다', async () => {
    const w = mountEditor()
    const addBtn = w.findAll('button').find((b) => b.text().includes('재료 추가'))!
    await addBtn.trigger('click')
    // 새 행은 이름이 비어 emit 에 포함되지 않음 → 여전히 2개
    expect(lastEmit(w)).toHaveLength(2)
    // UI 상으로는 3행(빈 행 포함)
    expect(w.findAll('input[aria-label="재료명"]')).toHaveLength(3)
  })

  it('삭제 시 해당 재료를 제외하고 emit 한다', async () => {
    const w = mountEditor()
    await w.findAll('button[aria-label="재료 삭제"]')[0]!.trigger('click')
    const emitted = lastEmit(w)
    expect(emitted).toHaveLength(1)
    expect(emitted[0]!.name).toBe('양파')
  })

  it('↓ 이동으로 순서를 바꿔 배열 순서대로 emit 한다', async () => {
    const w = mountEditor()
    await w.findAll('button[aria-label="아래로 이동"]')[0]!.trigger('click')
    const emitted = lastEmit(w)
    expect(emitted.map((i) => i.name)).toEqual(['양파', '닭가슴살'])
  })
})
