// 프로토타입(냠냠 프로토타입 (F5 디자인) · standalone.html)의 모든 앱/웹 화면을 렌더링해 PNG로 캡처한다.
//
// standalone HTML은 런타임 SPA라 정적 텍스트로는 화면을 읽을 수 없다.
// 브라우저로 렌더링한 뒤 런타임 전역을 이용해 화면을 순회·캡처한다.
//   - window.ROUTES        : 화면 레지스트리(51개). { id, group, label, app, web, to }
//   - window.__navTo(id)   : 해당 화면으로 전환
//   - 중앙 스테이지의 "📱 APP" / "🖥 WEB" 캡션 다음 형제 요소 = 실제 앱/웹 화면(쇼케이스 크롬 제외)
//
// 실행 (레포 루트에서):
//   npm i -D playwright && npx playwright install chromium   # 최초 1회
//   node docs/prototype/capture-screens.mjs                  # 전체 51개 재생성
//   node docs/prototype/capture-screens.mjs home feed detail # 일부만
//
// 산출: docs/design-pages-spec/captures/<id>-app.png, <id>-web.png (web 없는 앱 전용은 app 만)

import { chromium } from 'playwright'
import { fileURLToPath } from 'node:url'
import { dirname, resolve } from 'node:path'
import { mkdirSync } from 'node:fs'

const here = dirname(fileURLToPath(import.meta.url))
const PROTO = 'file://' + resolve(here, '냠냠 프로토타입 (F5 디자인) · standalone.html')
const OUT = resolve(here, '../design-pages-spec/captures')
const only = process.argv.slice(2) // 인자로 받은 id 만 캡처(없으면 전체)

// 중앙 스테이지에서 앱/웹 화면 요소를 찾아 data-cap 으로 태깅한다(브라우저 컨텍스트에서 실행).
function tagFrames() {
  const root = document.getElementById('root')
  const wires = [...root.querySelectorAll('.wire-scroll')]
  const center = wires.find((w) => {
    const r = w.getBoundingClientRect()
    return r.width > 600 && r.x > 100
  })
  if (!center) return { app: false, web: false }
  center.querySelectorAll('[data-cap]').forEach((e) => e.removeAttribute('data-cap'))
  let app = null
  let web = null
  for (const el of center.querySelectorAll('*')) {
    const own = [...el.childNodes]
      .filter((n) => n.nodeType === 3)
      .map((n) => n.textContent)
      .join('')
      .trim()
    if (own.startsWith('📱 APP') && el.nextElementSibling) app = el.nextElementSibling
    if (own.startsWith('🖥 WEB') && el.nextElementSibling) web = el.nextElementSibling
  }
  if (app) app.setAttribute('data-cap', 'app')
  if (web) web.setAttribute('data-cap', 'web')
  return { app: !!app, web: !!web }
}

mkdirSync(OUT, { recursive: true })
const browser = await chromium.launch()
const page = await browser.newPage({ viewport: { width: 1440, height: 900 } })
await page.goto(PROTO, { waitUntil: 'load' })
await page.waitForFunction(
  () => Array.isArray(window.ROUTES) && typeof window.__navTo === 'function',
)

let routes = await page.evaluate(() => window.ROUTES)
if (only.length) routes = routes.filter((r) => only.includes(r.id))

for (const route of routes) {
  const id = route.id
  await page.evaluate((i) => window.__navTo(i), id)
  await page.waitForTimeout(700) // 화면 전환·렌더 안정화
  const found = await page.evaluate(tagFrames)
  // ROUTES를 권위로: 컴포넌트가 없는(null) 프레임은 "별도 화면 없음" placeholder → 제외
  for (const cap of ['app', 'web']) if (route[cap] == null) found[cap] = false
  if (found.app) await page.locator('[data-cap="app"]').screenshot({ path: `${OUT}/${id}-app.png` })
  if (found.web) await page.locator('[data-cap="web"]').screenshot({ path: `${OUT}/${id}-web.png` })
  console.log(`${id.padEnd(24)} ${found.app ? 'app' : '   '} ${found.web ? 'web' : ''}`)
}

await browser.close()
