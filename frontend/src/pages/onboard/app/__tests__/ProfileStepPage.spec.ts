import { describe, it, expect, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { createRouter, createWebHistory } from 'vue-router'
import { server } from '../../../../mocks/server'
import { http, HttpResponse } from 'msw'
import ProfileStepPage from '../ProfileStepPage.vue'

const BASE = 'http://localhost:3000'
const mockMe = {
  id: 1, nickname: '냠냠이', avatar_url: null,
  height_cm: null, weight_kg: null, target_weight_kg: null,
  target_kcal: null, macro_carb_pct: null, macro_protein_pct: null, macro_fat_pct: null,
  is_onboarded: false,
}

function makeRouter() {
  return createRouter({
    history: createWebHistory(),
    routes: [
      { path: '/onboard/profile', name: 'onboard-profile', component: ProfileStepPage },
      { path: '/onboard/body', name: 'onboard-body', component: { template: '<div/>' } },
    ],
  })
}

describe('ProfileStepPage', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('닉네임 입력 후 다음 클릭 시 PATCH /me 호출 + /onboard/body로 이동', async () => {
    let called = false
    server.use(
      http.patch(`${BASE}/me`, () => {
        called = true
        return HttpResponse.json(mockMe)
      }),
    )

    const router = makeRouter()
    await router.push('/onboard/profile')
    const wrapper = mount(ProfileStepPage, {
      global: { plugins: [router, createPinia()] },
    })

    await wrapper.find('input[placeholder="2~16자"]').setValue('냠냠이')
    await wrapper.find('form').trigger('submit')
    await new Promise((r) => setTimeout(r, 50))

    expect(called).toBe(true)
    expect(router.currentRoute.value.path).toBe('/onboard/body')
  })

  it('닉네임이 1자면 submit 버튼이 비활성화된다', async () => {
    const router = makeRouter()
    await router.push('/onboard/profile')
    const wrapper = mount(ProfileStepPage, {
      global: { plugins: [router, createPinia()] },
    })

    await wrapper.find('input[placeholder="2~16자"]').setValue('a')
    const btn = wrapper.find('button[type="submit"]')
    expect(btn.attributes('disabled')).toBeDefined()
  })
})
