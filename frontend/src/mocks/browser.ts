import { setupWorker } from 'msw/browser'
import { handlers } from './handlers'

// 정책: 실서버 default · mock은 opt-in.
// dev에서 mock으로 가로챌 핸들러만 여기에 담는다. 비우면 전부 실서버(VITE_API_BASE_URL).
const mockList: typeof handlers = []

export const worker = setupWorker(...mockList)
