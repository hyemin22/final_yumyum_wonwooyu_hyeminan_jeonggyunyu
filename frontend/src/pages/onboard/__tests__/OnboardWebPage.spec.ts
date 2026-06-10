import { describe, it, expect, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { createRouter, createWebHistory } from 'vue-router'
import { server } from '../../../mocks/server'
import { http, HttpResponse } from 'msw'
import { resetDb } from '../../../mocks/db'
import OnboardWebPage from '../OnboardWebPage.vue'

const BASE = 'http://localhost:3000'

const mockMe = {
  id: 1, nickname: '냠냠이', avatar_url: null,
  height_cm: 170, weight_kg: 70, target_weight_kg: 65,
  target_kcal: 2000, macro_carb_pct: 50, macro_protein_pct: 25, macro_fat_pct: 25,
  is_onboarded: false,
}

function makeRouter() {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/onboard', name: 'onboard', component: OnboardWebPage },
      { path: '/home', name: 'home', component: { template: '<div/>' } },
    ],
  })
}

describe('OnboardWebPage', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    resetDb()
  })

  it('제출 시 4개 엔드포인트를 순서대로 호출하고 /home으로 push한다 (preview는 watch에서만 호출)', async () => {
    const calls: string[] = []
    server.use(
      http.patch(`${BASE}/me`, () => { calls.push('PATCH /me'); return HttpResponse.json(mockMe) }),
      http.patch(`${BASE}/me/body`, () => { calls.push('PATCH /me/body'); return HttpResponse.json(mockMe) }),
      http.post(`${BASE}/me/goal/preview`, () => {
        calls.push('POST /me/goal/preview')
        return HttpResponse.json({ target_kcal: 1900, macro_carb_pct: 50, macro_protein_pct: 25, macro_fat_pct: 25, macro_g: { carb: 238, protein: 119, fat: 53 } })
      }),
      http.put(`${BASE}/me/goal`, () => { calls.push('PUT /me/goal'); return HttpResponse.json(mockMe) }),
      http.post(`${BASE}/me/onboarding/complete`, () => {
        calls.push('POST /me/onboarding/complete')
        return HttpResponse.json({ ...mockMe, is_onboarded: true })
      }),
    )

    const router = makeRouter()
    await router.push('/onboard')
    const wrapper = mount(OnboardWebPage, {
      global: { plugins: [router, createPinia()] },
    })

    // 닉네임
    await wrapper.find('input[placeholder="2~16자"]').setValue('냠냠이')
    // 신체: number 타입 input 3개
    const numInputs = wrapper.findAll('input[type="number"]')
    await numInputs[0]!.setValue('170')
    await numInputs[1]!.setValue('70')
    await numInputs[2]!.setValue('65')
    // 목표 (preview 자동 입력 대신 직접 입력)
    await numInputs[3]!.setValue('1900')
    await numInputs[4]!.setValue('50')
    await numInputs[5]!.setValue('25')
    await numInputs[6]!.setValue('25')

    await wrapper.find('form').trigger('submit')
    await new Promise((r) => setTimeout(r, 100))

    expect(calls).toEqual([
      'PATCH /me',
      'PATCH /me/body',
      'PUT /me/goal',
      'POST /me/onboarding/complete',
    ])
    expect(router.currentRoute.value.path).toBe('/home')
  })

  it('PATCH /me/body 실패 시 에러 메시지를 표시하고 후속 호출이 없다', async () => {
    const calls: string[] = []
    server.use(
      http.patch(`${BASE}/me`, () => { calls.push('PATCH /me'); return HttpResponse.json(mockMe) }),
      http.patch(`${BASE}/me/body`, () => {
        calls.push('PATCH /me/body')
        return HttpResponse.json({ code: 'INVALID', detail: '키가 유효하지 않습니다.' }, { status: 422 })
      }),
      http.post(`${BASE}/me/goal/preview`, () => { calls.push('POST /me/goal/preview'); return HttpResponse.json({}) }),
    )

    const router = makeRouter()
    await router.push('/onboard')
    const wrapper = mount(OnboardWebPage, {
      global: { plugins: [router, createPinia()] },
    })

    await wrapper.find('input[placeholder="2~16자"]').setValue('냠냠이')
    const numInputs = wrapper.findAll('input[type="number"]')
    await numInputs[0]!.setValue('170')
    await numInputs[1]!.setValue('70')
    await numInputs[2]!.setValue('65')
    await numInputs[3]!.setValue('1900')
    await numInputs[4]!.setValue('50')
    await numInputs[5]!.setValue('25')
    await numInputs[6]!.setValue('25')

    await wrapper.find('form').trigger('submit')
    await new Promise((r) => setTimeout(r, 100))

    expect(calls).toEqual(['PATCH /me', 'PATCH /me/body'])
    expect(wrapper.text()).toContain('키가 유효하지 않습니다.')
  })
})
