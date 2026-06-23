import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import NutritionEditor from '../NutritionEditor.vue'
import type { RecipeNutritionUpdate } from '@/features/recipe/api'

const INITIAL: RecipeNutritionUpdate = { kcal: 480, carb_g: 52, protein_g: 32, fat_g: 14 }

const mountEditor = () => mount(NutritionEditor, { props: { modelValue: INITIAL } })
const lastEmit = (w: ReturnType<typeof mountEditor>) => {
  const e = w.emitted('update:modelValue')
  return e?.[e.length - 1]?.[0] as RecipeNutritionUpdate
}

describe('NutritionEditor', () => {
  it('초기 영양값을 4필드로 렌더한다', () => {
    const w = mountEditor()
    const inputs = w.findAll('input[type="number"]')
    expect(inputs).toHaveLength(4)
    expect((inputs[0]!.element as HTMLInputElement).value).toBe('480')
  })

  it('필드 편집을 숫자로 emit 한다', async () => {
    const w = mountEditor()
    await w.find('#nutri-kcal').setValue('500')
    expect(lastEmit(w)).toEqual({ kcal: 500, carb_g: 52, protein_g: 32, fat_g: 14 })
  })

  it('빈 값은 null 로 emit 한다', async () => {
    const w = mountEditor()
    await w.find('#nutri-fat_g').setValue('')
    expect(lastEmit(w).fat_g).toBeNull()
  })

  it('1일 권장량 자동 재계산 안내를 노출한다', () => {
    expect(mountEditor().text()).toContain('1일 권장량 대비 %')
  })
})
