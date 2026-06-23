import { server } from './src/mocks/server'
import { resetDb } from './src/mocks/db'
import { afterAll, afterEach, beforeAll } from 'vitest'

// BottomSheet Teleport 대상(#overlays)을 jsdom body에 보장.
// 실제 앱에서는 index.html에 정적으로 존재한다.
beforeAll(() => {
  if (!document.getElementById('overlays')) {
    const el = document.createElement('div')
    el.id = 'overlays'
    document.body.appendChild(el)
  }
  server.listen({ onUnhandledRequest: 'error' })
})
afterEach(() => { server.resetHandlers(); resetDb() })
afterAll(() => server.close())
