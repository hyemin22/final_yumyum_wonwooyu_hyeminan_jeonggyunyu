/**
 * ChatComposer.spec.ts — 메시지 입력 컴포넌트 단위 테스트.
 *
 * 검증:
 *   ① 빈 입력이면 전송 버튼 비활성
 *   ② 2000자 초과면 전송 버튼 비활성
 *   ③ disabled prop이 true면 전송 버튼 비활성
 *   ④ 유효 입력 제출 시 trim된 내용으로 @submit emit + 필드 초기화
 */
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import ChatComposer from '../ChatComposer.vue'
import { CHAT_CONTENT_MAX_LENGTH } from '../../api'

function mountComposer(disabled = false) {
  return mount(ChatComposer, { props: { disabled } })
}

describe('ChatComposer — 전송 버튼 활성/비활성', () => {
  it('빈 입력이면 전송 버튼이 비활성이다', () => {
    const wrapper = mountComposer()
    expect(wrapper.find('button[type="submit"]').attributes('disabled')).toBeDefined()
  })

  it('공백만 입력하면 전송 버튼이 비활성이다', async () => {
    const wrapper = mountComposer()
    await wrapper.find('textarea').setValue('   ')
    expect(wrapper.find('button[type="submit"]').attributes('disabled')).toBeDefined()
  })

  it('최대 길이 초과면 전송 버튼이 비활성이다', async () => {
    const wrapper = mountComposer()
    await wrapper.find('textarea').setValue('a'.repeat(CHAT_CONTENT_MAX_LENGTH + 1))
    expect(wrapper.find('button[type="submit"]').attributes('disabled')).toBeDefined()
  })

  it('최대 길이와 같으면(경계) 전송 버튼이 활성이다', async () => {
    const wrapper = mountComposer()
    await wrapper.find('textarea').setValue('a'.repeat(CHAT_CONTENT_MAX_LENGTH))
    expect(wrapper.find('button[type="submit"]').attributes('disabled')).toBeUndefined()
  })

  it('disabled prop이 true면 유효 입력이어도 전송 버튼이 비활성이다', async () => {
    const wrapper = mountComposer(true)
    await wrapper.find('textarea').setValue('안녕')
    expect(wrapper.find('button[type="submit"]').attributes('disabled')).toBeDefined()
  })
})

describe('ChatComposer — 제출', () => {
  it('제출 시 trim된 내용으로 submit emit 후 필드를 비운다', async () => {
    const wrapper = mountComposer()
    const textarea = wrapper.find('textarea')
    await textarea.setValue('  레시피 질문  ')
    await wrapper.find('form').trigger('submit')

    const submitted = wrapper.emitted('submit')
    expect(submitted).toBeTruthy()
    expect(submitted![0]).toEqual(['레시피 질문'])
    expect((textarea.element as HTMLTextAreaElement).value).toBe('')
  })

  it('Enter 키로 제출하면 submit emit + 필드 초기화', async () => {
    const wrapper = mountComposer()
    const textarea = wrapper.find('textarea')
    await textarea.setValue('엔터 전송')
    await textarea.trigger('keydown.enter')

    expect(wrapper.emitted('submit')?.[0]).toEqual(['엔터 전송'])
    expect((textarea.element as HTMLTextAreaElement).value).toBe('')
  })

  it('Shift+Enter는 전송하지 않는다(줄바꿈)', async () => {
    const wrapper = mountComposer()
    const textarea = wrapper.find('textarea')
    await textarea.setValue('줄바꿈')
    await textarea.trigger('keydown.enter', { shiftKey: true })

    expect(wrapper.emitted('submit')).toBeUndefined()
  })

  it('빈 입력으로 제출하면 emit하지 않는다', async () => {
    const wrapper = mountComposer()
    await wrapper.find('form').trigger('submit')
    expect(wrapper.emitted('submit')).toBeUndefined()
  })
})
