import { describe, it, expect, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { createRouter, createWebHistory } from 'vue-router'
import { server } from '../../../../mocks/server'
import { http, HttpResponse } from 'msw'
import { resetDb } from '../../../../mocks/db'
import GoalStepPage from '../GoalStepPage.vue'

const BASE = 'http://localhost:3000'
const mockMe = {
  id: 1, nickname: '냠냠이', avatar_url: null,
  height_cm: 170, weight_kg: 70, target_weight_kg: 65,
  target_kcal: 1900, macro_carb_pct: 50, macro_protein_pct: 25, macro_fat_pct: 25,
  is_onboarded: false,
}

function makeRouter() {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/onboard/goal', name: 'onboard-goal', component: GoalStepPage },
      { path: '/home', name: 'home', component: { template: '<div/>' } },
    ],
  })
}

describe('GoalStepPage', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    resetDb()
    sessionStorage.clear()
  })

  it('macro 합이 99면 submit 버튼이 비활성화된다', async () => {
    const router = makeRouter()
    await router.push('/onboard/goal')
    const wrapper = mount(GoalStepPage, {
      global: { plugins: [router, createPinia()] },
    })

    const numInputs = wrapper.findAll('input[type="number"]')
    await numInputs[0]!.setValue('2000')  // kcal
    await numInputs[1]!.setValue('50')   // carb
    await numInputs[2]!.setValue('25')   // protein
    await numInputs[3]!.setValue('24')   // fat — 합계 99

    const btn = wrapper.find('button[type="submit"]')
    expect(btn.attributes('disabled')).toBeDefined()
    expect(wrapper.text()).toContain('탄단지 비율의 합이 100이어야 합니다.')
  })

  it('macro 합이 100이면 submit 후 PUT /me/goal + POST /me/onboarding/complete 호출, /home으로 이동', async () => {
    const calls: string[] = []
    server.use(
      http.put(`${BASE}/me/goal`, () => {
        calls.push('PUT /me/goal')
        return HttpResponse.json(mockMe)
      }),
      http.post(`${BASE}/me/onboarding/complete`, () => {
        calls.push('POST /me/onboarding/complete')
        return HttpResponse.json({ ...mockMe, is_onboarded: true })
      }),
    )

    const router = makeRouter()
    await router.push('/onboard/goal')
    const wrapper = mount(GoalStepPage, {
      global: { plugins: [router, createPinia()] },
    })

    const numInputs = wrapper.findAll('input[type="number"]')
    await numInputs[0]!.setValue('1900')
    await numInputs[1]!.setValue('50')
    await numInputs[2]!.setValue('25')
    await numInputs[3]!.setValue('25')

    await wrapper.find('form').trigger('submit')
    await new Promise((r) => setTimeout(r, 50))

    expect(calls).toEqual(['PUT /me/goal', 'POST /me/onboarding/complete'])
    expect(router.currentRoute.value.path).toBe('/home')
  })

  it('sessionStorage의 preview 값으로 초기값이 prefill된다', async () => {
    sessionStorage.setItem(
      'onboard_preview',
      JSON.stringify({
        target_kcal: 1750,
        macro_carb_pct: 45,
        macro_protein_pct: 30,
        macro_fat_pct: 25,
        macro_g: { carb: 197, protein: 131, fat: 49 },
      }),
    )

    const router = makeRouter()
    await router.push('/onboard/goal')
    const wrapper = mount(GoalStepPage, {
      global: { plugins: [router, createPinia()] },
    })

    await new Promise((r) => setTimeout(r, 10)) // onMounted 실행 대기

    const numInputs = wrapper.findAll('input[type="number"]')
    expect((numInputs[0]!.element as HTMLInputElement).value).toBe('1750')
    expect((numInputs[1]!.element as HTMLInputElement).value).toBe('45')
  })
})
