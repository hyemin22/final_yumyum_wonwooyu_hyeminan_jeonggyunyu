import { http, HttpResponse } from 'msw'

// placeholder — real handlers added in step 5
export const handlers = [
  http.get('/api/health', () => HttpResponse.json({ ok: true })),
]
