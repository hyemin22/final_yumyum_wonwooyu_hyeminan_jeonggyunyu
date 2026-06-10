import { describe, it, expect, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { createRouter, createWebHistory } from 'vue-router'
import { server } from '../../../../mocks/server'
import { http, HttpResponse } from 'msw'
import { resetDb } from '../../../../mocks/db'
import BodyStepPage from '../BodyStepPage.vue'

const BASE = 'http://localhost:3000'
const mockMe = {
  id: 1, nickname: '냠냠이', avatar_url: null,
  height_cm: 170, weight_kg: 70, target_weight_kg: 65,
  target_kcal: null, macro_carb_pct: null, macro_protein_pct: null, macro_fat_pct: null,
  is_onboarded: false,
}
const previewResponse = {
  target_kcal: 1900, macro_carb_pct: 50, macro_protein_pct: 25, macro_fat_pct: 25,
  macro_g: { carb: 238, protein: 119, fat: 53 },
}

function makeRouter() {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/onboard/body', name: 'onboard-body', component: BodyStepPage },
      { path: '/onboard/goal', name: 'onboard-goal', component: { template: '<div/>' } },
    ],
  })
}

describe('BodyStepPage', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    resetDb()
    sessionStorage.clear()
  })

  it('신체정보 입력 후 다음 클릭 시 PATCH /me/body + POST /me/goal/preview 호출, /onboard/goal로 이동', async () => {
    const calls: string[] = []
    server.use(
      http.patch(`${BASE}/me/body`, () => {
        calls.push('PATCH /me/body')
        return HttpResponse.json(mockMe)
      }),
      http.post(`${BASE}/me/goal/preview`, () => {
        calls.push('POST /me/goal/preview')
        return HttpResponse.json(previewResponse)
      }),
    )

    const router = makeRouter()
    await router.push('/onboard/body')
    const wrapper = mount(BodyStepPage, {
      global: { plugins: [router, createPinia()] },
    })

    const numInputs = wrapper.findAll('input[type="number"]')
    await numInputs[0]!.setValue('170')
    await numInputs[1]!.setValue('70')
    await numInputs[2]!.setValue('65')

    await wrapper.find('form').trigger('submit')
    await new Promise((r) => setTimeout(r, 50))

    expect(calls).toEqual(['PATCH /me/body', 'POST /me/goal/preview'])
    expect(router.currentRoute.value.path).toBe('/onboard/goal')

    // preview가 sessionStorage에 저장되어야 함
    const stored = JSON.parse(sessionStorage.getItem('onboard_preview') ?? '{}')
    expect(stored.target_kcal).toBe(1900)
  })
})
