import { describe, it, expect } from 'vitest'
import { ref } from 'vue'
import { flushPromises } from '@vue/test-utils'
import { http, HttpResponse } from 'msw'
import { server } from '@/mocks/server'
import { chatbotService } from '../../api'
import { useChatSession, ChatContentError } from '../useChatSession'

const BASE = 'http://localhost:3000'

/** 실제 chatbotService로 세션을 만들고 turn을 추가해 히스토리를 시드한다. */
async function seedHistory(recipeId: number, contents: string[]): Promise<number> {
  const session = await chatbotService.getOrCreateSession(recipeId)
  for (const c of contents) {
    await chatbotService.sendMessage(session.id, c)
  }
  return session.id
}

describe('useChatSession', () => {
  it('enter(): 새 레시피 → 세션 생성, messages 비어있음, initialized true, loading false', async () => {
    const chat = useChatSession(1)
    await chat.enter()

    expect(chat.messages.value).toEqual([])
    expect(chat.initialized.value).toBe(true)
    expect(chat.loading.value).toBe(false)
    expect(chat.error.value).toBe(false)
    expect(chat.hasMore.value).toBe(false)
  })

  it('enter(): 히스토리 복원 → 오래된→최신 순으로 채워진다', async () => {
    // recipe 7 세션에 user/assistant 2턴(메시지 4건)을 미리 적재
    await seedHistory(7, ['첫 질문', '둘째 질문'])

    const chat = useChatSession(7)
    await chat.enter()

    const contents = chat.messages.value.map((m) => m.content)
    expect(contents).toEqual([
      '첫 질문',
      '(모의 응답) 첫 질문',
      '둘째 질문',
      '(모의 응답) 둘째 질문',
    ])
    // 모든 히스토리 메시지는 sent, key는 유일
    expect(chat.messages.value.every((m) => m.status === 'sent')).toBe(true)
    const keys = chat.messages.value.map((m) => m.key)
    expect(new Set(keys).size).toBe(keys.length)
  })

  it('send(): 낙관적 사용자 메시지 즉시 표시 → sent + 어시스턴트 append, sending true→false', async () => {
    const chat = useChatSession(2)
    await chat.enter()

    const p = chat.send('안녕')
    // await 전: 낙관적 사용자 메시지가 즉시 sending 상태로 보인다
    expect(chat.sending.value).toBe(true)
    expect(chat.messages.value).toHaveLength(1)
    expect(chat.messages.value[0]).toMatchObject({
      role: 'user',
      content: '안녕',
      status: 'sending',
    })

    await p
    await flushPromises()

    expect(chat.sending.value).toBe(false)
    expect(chat.messages.value).toHaveLength(2)
    expect(chat.messages.value[0]).toMatchObject({ role: 'user', content: '안녕', status: 'sent' })
    expect(chat.messages.value[1]).toMatchObject({
      role: 'assistant',
      status: 'sent',
      content: '(모의 응답) 안녕',
    })
  })

  it('send(): 2000자 초과 → API 호출/메시지 push 없음, 길이 오류 surface', async () => {
    let posted = false
    server.use(
      http.post(`${BASE}/chat/sessions/:sid/messages`, () => {
        posted = true
        return HttpResponse.json({ role: 'assistant', content: 'x', created_at: '' })
      }),
    )

    const chat = useChatSession(3)
    await chat.enter()

    const tooLong = 'a'.repeat(2001)
    await expect(chat.send(tooLong)).rejects.toBeInstanceOf(ChatContentError)
    await expect(chat.send(tooLong)).rejects.toMatchObject({ reason: 'too_long' })

    expect(posted).toBe(false)
    expect(chat.messages.value).toHaveLength(0)
    expect(chat.sending.value).toBe(false)
    expect(chat.lastSendFailure.value).toBe('content')
  })

  it('send(): 빈 내용 → API 호출/메시지 push 없음, empty 오류', async () => {
    const chat = useChatSession(3)
    await chat.enter()

    await expect(chat.send('   ')).rejects.toMatchObject({ reason: 'empty' })
    expect(chat.messages.value).toHaveLength(0)
    expect(chat.lastSendFailure.value).toBe('content')
  })

  it('send(): 502 실패 → 사용자 메시지 failed, sending 해제, retry() 성공 시 중복 없이 sent + 어시스턴트 append', async () => {
    // 첫 전송만 502, 이후는 기본 핸들러로 복귀
    server.use(
      http.post(
        `${BASE}/chat/sessions/:sid/messages`,
        () => HttpResponse.json({ code: 'UPSTREAM', detail: 'LLM 오류' }, { status: 502 }),
        { once: true },
      ),
    )

    const chat = useChatSession(4)
    await chat.enter()

    await expect(chat.send('재시도 대상')).rejects.toBeTruthy()
    await flushPromises()

    expect(chat.sending.value).toBe(false)
    expect(chat.messages.value).toHaveLength(1)
    expect(chat.messages.value[0]).toMatchObject({ content: '재시도 대상', status: 'failed' })
    expect(chat.lastSendFailure.value).toBe('failed')

    // retry — 기본(성공) 핸들러가 다시 받는다
    const failed = chat.messages.value[0]
    expect(failed).toBeDefined()
    await chat.retry(failed!)
    await flushPromises()

    // 사용자 메시지는 1건으로 유지(중복 없음) + 어시스턴트 1건 append = 총 2건
    const userMsgs = chat.messages.value.filter((m) => m.role === 'user')
    expect(userMsgs).toHaveLength(1)
    expect(userMsgs[0]).toMatchObject({ content: '재시도 대상', status: 'sent' })
    expect(chat.messages.value).toHaveLength(2)
    expect(chat.messages.value[1]).toMatchObject({ role: 'assistant', status: 'sent' })
    expect(chat.sending.value).toBe(false)
  })

  it('send(): 409 in-progress 분류를 lastSendFailure로 노출한다', async () => {
    server.use(
      http.post(`${BASE}/chat/sessions/:sid/messages`, () =>
        HttpResponse.json({ code: 'CHAT_IN_PROGRESS', detail: '진행 중' }, { status: 409 }),
      ),
    )

    const chat = useChatSession(8)
    await chat.enter()

    await expect(chat.send('동시 전송')).rejects.toBeTruthy()
    expect(chat.lastSendFailure.value).toBe('in_progress')
    expect(chat.messages.value[0]).toMatchObject({ status: 'failed' })
  })

  it('loadOlder(): 오래된 페이지를 위에 prepend 하고 hasMore를 갱신한다', async () => {
    // 제어된 2페이지 응답으로 결정적 페이지네이션을 구성한다.
    // 페이지 내부는 오래된→최신.
    const newer = [
      { role: 'user' as const, content: 'n1', created_at: '2026-06-10T13:10:00' },
      { role: 'assistant' as const, content: 'n2', created_at: '2026-06-10T13:11:00' },
    ]
    const older = [
      { role: 'user' as const, content: 'o1', created_at: '2026-06-10T13:00:00' },
      { role: 'assistant' as const, content: 'o2', created_at: '2026-06-10T13:01:00' },
    ]
    server.use(
      http.get(`${BASE}/chat/sessions/:sid/messages`, ({ request }) => {
        const cursor = new URL(request.url).searchParams.get('cursor')
        if (!cursor) return HttpResponse.json({ items: newer, next_cursor: 'PAGE2' })
        return HttpResponse.json({ items: older, next_cursor: null })
      }),
    )

    const chat = useChatSession(9)
    await chat.enter()

    expect(chat.messages.value.map((m) => m.content)).toEqual(['n1', 'n2'])
    expect(chat.hasMore.value).toBe(true)

    await chat.loadOlder()
    await flushPromises()

    // 오래된 페이지가 위에 붙어 전체가 오래된→최신 순을 유지한다
    expect(chat.messages.value.map((m) => m.content)).toEqual(['o1', 'o2', 'n1', 'n2'])
    expect(chat.hasMore.value).toBe(false)
    expect(chat.loadingOlder.value).toBe(false)

    // 더 이상 페이지 없음 → no-op
    await chat.loadOlder()
    expect(chat.messages.value).toHaveLength(4)
  })

  it('single-flight: send 진행 중 두 번째 send는 no-op — POST 1회, 낙관적 메시지 중복 없음', async () => {
    // 게이트로 막힌 POST 핸들러 — 테스트가 release할 때까지 응답을 지연하고 호출 횟수를 센다.
    let release!: () => void
    const gate = new Promise<void>((resolve) => {
      release = resolve
    })
    let postCount = 0
    server.use(
      http.post(`${BASE}/chat/sessions/:sid/messages`, async () => {
        postCount += 1
        await gate
        return HttpResponse.json({
          role: 'assistant',
          content: '(모의 응답) first',
          created_at: '2026-06-10T13:05:00',
        })
      }),
    )

    const chat = useChatSession(5)
    await chat.enter()

    // 첫 send — POST가 게이트에 걸려 in-flight 상태로 머문다(완료까지 await하지 않음).
    // 어떤 경로로 실패하더라도 unhandled rejection이 나지 않게 즉시 swallow를 단다.
    const first = chat.send('first').catch(() => {})
    expect(chat.sending.value).toBe(true)

    // 두 번째 send — single-flight 가드로 즉시 no-op이어야 한다.
    await chat.send('second')

    // http 인터셉터가 auth store를 동적 import(await)하고 MSW node가 매크로태스크에
    // 응답하므로, 실제 POST가 핸들러에 도달하도록 마이크로/매크로태스크를 비운다(게이트는 막힌 채 유지).
    await flushPromises()
    await new Promise((r) => setTimeout(r, 10))

    // 게이트가 아직 풀리지 않은 시점: POST 1회, 사용자 버블 1개('first')만 존재.
    expect(postCount).toBe(1)
    const userMsgs = chat.messages.value.filter((m) => m.role === 'user')
    expect(userMsgs).toHaveLength(1)
    expect(userMsgs[0]).toMatchObject({ content: 'first', status: 'sending' })
    expect(chat.messages.value.map((m) => m.content)).not.toContain('second')

    // 게이트 해제 → 첫 send 정착. 어시스턴트 응답 1건만 append된다.
    release()
    await first
    await flushPromises()

    expect(postCount).toBe(1)
    expect(chat.sending.value).toBe(false)
    expect(chat.messages.value.filter((m) => m.role === 'user')).toHaveLength(1)
    expect(chat.messages.value).toHaveLength(2)
    expect(chat.messages.value[0]).toMatchObject({ content: 'first', status: 'sent' })
    expect(chat.messages.value[1]).toMatchObject({
      role: 'assistant',
      status: 'sent',
      content: '(모의 응답) first',
    })
  })

  it('레이스: send 진행 중 recipeId 전환 → 이전 세션 응답이 새 세션 목록을 오염시키지 않는다', async () => {
    // recipe A(첫 세션, sid=1)의 POST만 테스트가 직접 풀어줄 수 있도록 지연시킨다.
    // recipe B(둘째 세션, sid=2)는 기본 핸들러를 그대로 쓴다.
    let releaseA!: () => void
    const aGate = new Promise<void>((resolve) => {
      releaseA = resolve
    })
    server.use(
      http.post(`${BASE}/chat/sessions/1/messages`, async () => {
        await aGate
        return HttpResponse.json({
          role: 'assistant',
          content: '(모의 응답) A질문',
          created_at: '2026-06-10T13:05:00',
        })
      }),
    )

    const recipeId = ref(1)
    const chat = useChatSession(recipeId)
    await chat.enter() // recipe A 세션(sid=1) 진입

    // A의 send 시작 — POST가 게이트에 걸려 pending 상태로 머문다(완료까지 await하지 않음).
    const aSend = chat.send('A질문')
    expect(chat.sending.value).toBe(true)
    expect(chat.messages.value.map((m) => m.content)).toEqual(['A질문'])

    // recipeId를 B로 전환 → watch가 enter() 재실행, B 세션(sid=2)으로 상태 리셋.
    recipeId.value = 2
    await flushPromises()

    // enter(B)가 즉시 상태를 비웠다 — A의 낙관적 메시지/플래그가 남아있지 않다.
    expect(chat.messages.value).toEqual([])
    expect(chat.sending.value).toBe(false)

    // 이제 지연된 A 응답을 풀어준다 — 늦게 도착한 A의 결과는 폐기되어야 한다.
    releaseA()
    await aSend.catch(() => {}) // resolve/reject 무관 — 정착만 보장
    await flushPromises()

    // B 목록에 A의 흔적(질문/어시스턴트 응답)이 섞이지 않았다.
    const bContents = chat.messages.value.map((m) => m.content)
    expect(bContents).not.toContain('A질문')
    expect(bContents).not.toContain('(모의 응답) A질문')
    // B는 자신의 빈 상태를 유지한다(B로는 아무것도 보내지 않았다).
    expect(chat.messages.value).toEqual([])
    expect(chat.sending.value).toBe(false)
  })

  it('recipeId ref 변경 시 자동 재진입한다', async () => {
    await seedHistory(11, ['11번 질문'])
    await seedHistory(12, ['12번 질문', '추가'])

    const recipeId = ref(11)
    const chat = useChatSession(recipeId)
    await chat.enter()
    expect(chat.messages.value[0]).toMatchObject({ content: '11번 질문' })

    recipeId.value = 12
    await flushPromises()

    expect(chat.messages.value[0]).toMatchObject({ content: '12번 질문' })
    expect(chat.messages.value).toHaveLength(4)
  })
})
