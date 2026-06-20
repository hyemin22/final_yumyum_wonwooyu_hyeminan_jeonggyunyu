// 프로토타입(f5-standalone.html)의 모든 앱/웹 화면을 렌더링해 DOM 구조를 JSON 으로 추출한다.
//
// capture-screens.mjs 의 자매 스크립트. 스크린샷(픽셀) 대신 화면별 마크업 구조를 직렬화한다.
// (셀렉터/구조는 스크린샷으로 알 수 없으므로 구조 추출이 spec 보강의 핵심 근거가 된다.)
//
// f5-standalone.html 은 런타임 SPA 라 정적 텍스트로는 화면을 읽을 수 없다.
// 브라우저로 렌더링한 뒤 런타임 전역을 이용해 화면을 순회·추출한다.
//   - window.ROUTES        : 화면 레지스트리. { id, group, label, app, web, to }
//   - window.__navTo(id)   : 해당 화면으로 전환
//   - 중앙 스테이지의 "📱 APP" / "🖥 WEB" 캡션 다음 형제 요소 = 실제 앱/웹 화면(쇼케이스 크롬 제외)
//
// 실행 (레포 루트에서):
//   npm i -D playwright && npx playwright install chromium   # 최초 1회
//   node docs/prototype/extract-structure.mjs                # 전체 추출
//   node docs/prototype/extract-structure.mjs authLogin home # 일부만
//
// 산출:
//   docs/prototype/structure/_routes.json  : window.ROUTES 전체 덤프(레지스트리 권위)
//   docs/prototype/structure/<id>.json     : 화면별 app/web 구조(아웃라인·인터랙티브·a11y)

import { chromium } from 'playwright'
import { fileURLToPath } from 'node:url'
import { dirname, resolve } from 'node:path'
import { mkdirSync, writeFileSync } from 'node:fs'

const here = dirname(fileURLToPath(import.meta.url))
const PROTO = 'file://' + resolve(here, 'f5-standalone.html')
const OUT = resolve(here, 'structure')
const only = process.argv.slice(2) // 인자로 받은 id 만 추출(없으면 전체)

// ── 중앙 스테이지에서 앱/웹 화면 요소를 찾아 data-cap 으로 태깅한다(capture-screens.mjs 와 동일).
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

// ── data-cap 서브트리를 직렬화한다(브라우저 컨텍스트에서 실행). capSel = '[data-cap="app"]' 등.
function serializeFrame(capSel) {
  const root = document.querySelector(capSel)
  if (!root) return null

  const MAX_DEPTH = 10 // 아웃라인 최대 깊이
  const TEXT_MAX = 100 // 텍스트 절단 길이
  const SIBLING_CAP = 24 // 동일 tag 형제 보존 한도(폼·섹션은 보존, 진짜 긴 리스트만 절단)

  // root 기준 대표 셀렉터: unique #id 우선 → tag+첫 class 경로(+nth-of-type 모호 해소)
  function repSelector(el) {
    if (el === root) return ':scope'
    if (el.id) {
      try {
        const byId = root.querySelectorAll('#' + CSS.escape(el.id))
        if (byId.length === 1 && byId[0] === el) return '#' + CSS.escape(el.id)
      } catch (e) {
        /* invalid id for selector */
      }
    }
    const parts = []
    let cur = el
    while (cur && cur !== root && cur.nodeType === 1) {
      let seg = cur.tagName.toLowerCase()
      const cls = [...cur.classList].filter((c) => /^[A-Za-z]/.test(c))[0]
      if (cls) {
        try {
          seg += '.' + CSS.escape(cls)
        } catch (e) {
          /* skip */
        }
      }
      const parent = cur.parentElement
      if (parent) {
        const sameTag = [...parent.children].filter((s) => s.tagName === cur.tagName)
        if (sameTag.length > 1) seg += ':nth-of-type(' + (sameTag.indexOf(cur) + 1) + ')'
      }
      parts.unshift(seg)
      cur = cur.parentElement
    }
    return parts.join(' > ')
  }

  function ownText(el) {
    const t = [...el.childNodes]
      .filter((n) => n.nodeType === 3)
      .map((n) => n.textContent)
      .join('')
      .replace(/\s+/g, ' ')
      .trim()
    return t.length > TEXT_MAX ? t.slice(0, TEXT_MAX) + '…' : t
  }

  function attrsOf(el) {
    const aria = {}
    const data = {}
    let role
    for (const a of el.attributes) {
      if (a.name.startsWith('aria-')) aria[a.name.slice(5)] = a.value
      else if (a.name === 'role') role = a.value
      else if (a.name.startsWith('data-') && a.name !== 'data-cap') data[a.name.slice(5)] = a.value
    }
    return { aria, data, role }
  }

  function node(el, depth) {
    const n = { tag: el.tagName.toLowerCase() }
    const sel = repSelector(el)
    if (sel && sel !== ':scope') n.sel = sel
    if (el.id) n.id = el.id
    const cls = [...el.classList]
    if (cls.length) n.cls = cls
    const { aria, data, role } = attrsOf(el)
    if (role) n.role = role
    if (Object.keys(aria).length) n.aria = aria
    if (Object.keys(data).length) n.data = data
    const t = ownText(el)
    if (t) n.text = t
    if (depth < MAX_DEPTH && el.children.length) {
      const childNodes = []
      const tagCount = {}
      let skipped = 0
      for (const c of el.children) {
        const tg = c.tagName
        tagCount[tg] = (tagCount[tg] || 0) + 1
        if (tagCount[tg] > SIBLING_CAP) {
          skipped++
          continue
        }
        childNodes.push(node(c, depth + 1))
      }
      if (skipped) childNodes.push({ tag: '…', note: '+' + skipped + ' more siblings (capped)' })
      if (childNodes.length) n.children = childNodes
    }
    return n
  }

  // 인터랙티브 요소 평면 목록. f5 는 와이어프레임이라 시맨틱 컨트롤이 거의 없고
  // 클릭 어포던스가 cursor:pointer div 로 표현된다 → 시맨틱 + 최외곽 pointer 를 함께 수집.
  const SEMANTIC = 'button, a[href], input, select, textarea, [role=button], [tabindex], [onclick]'
  function accName(el) {
    const al = el.getAttribute('aria-label')
    if (al) return al.trim()
    if (el.labels && el.labels.length)
      return [...el.labels].map((l) => l.textContent).join(' ').replace(/\s+/g, ' ').trim()
    const txt = (el.innerText || el.textContent || '').replace(/\s+/g, ' ').trim()
    if (txt) return txt.length > TEXT_MAX ? txt.slice(0, TEXT_MAX) + '…' : txt
    return el.getAttribute('placeholder') || el.getAttribute('value') || ''
  }
  function isPointer(el) {
    return getComputedStyle(el).cursor === 'pointer'
  }
  function hasPointerAncestor(el) {
    let p = el.parentElement
    while (p && p !== root) {
      if (isPointer(p)) return true
      p = p.parentElement
    }
    return false
  }
  function kindOf(el) {
    const tag = el.tagName.toLowerCase()
    if (tag === 'a') return 'link'
    if (['button', 'input', 'select', 'textarea'].includes(tag)) return tag
    if (el.getAttribute('role') === 'button') return 'button'
    if (el.matches(SEMANTIC)) return 'role'
    return 'tap' // 와이어프레임 클릭 어포던스(비시맨틱)
  }
  const seenSel = new Set()
  const interactive = []
  function addInteractive(el) {
    const sel = repSelector(el)
    if (seenSel.has(sel)) return
    seenSel.add(sel)
    const e = { kind: kindOf(el), sel, name: accName(el) }
    const type = el.getAttribute('type')
    if (type) e.type = type
    const href = el.getAttribute('href')
    if (href) e.href = href
    const ph = el.getAttribute('placeholder')
    if (ph) e.placeholder = ph
    if (el.disabled) e.disabled = true
    interactive.push(e)
  }
  for (const el of root.querySelectorAll(SEMANTIC)) addInteractive(el)
  for (const el of root.querySelectorAll('*')) {
    if (isPointer(el) && !hasPointerAncestor(el)) addInteractive(el)
  }

  return { outline: node(root, 0), interactive }
}

// ── a11y 트리: 구조화 스냅샷(page.accessibility) 우선, 부재 시 ariaSnapshot(YAML) 폴백
async function a11yOf(page, cap) {
  const capSel = `[data-cap="${cap}"]`
  const handle = await page.$(capSel)
  if (!handle) return null
  try {
    if (page.accessibility && typeof page.accessibility.snapshot === 'function') {
      const snap = await page.accessibility.snapshot({ root: handle, interestingOnly: true })
      if (snap) return snap
    }
  } catch (e) {
    /* fall through to ariaSnapshot */
  } finally {
    await handle.dispose()
  }
  try {
    return await page.locator(capSel).ariaSnapshot()
  } catch (e) {
    return null
  }
}

mkdirSync(OUT, { recursive: true })
const browser = await chromium.launch()
const page = await browser.newPage({ viewport: { width: 1440, height: 900 } })
await page.goto(PROTO, { waitUntil: 'load' })
await page.waitForFunction(
  () => Array.isArray(window.ROUTES) && typeof window.__navTo === 'function',
)

// 레지스트리 권위: window.ROUTES 전체 덤프
const routesFull = await page.evaluate(() => window.ROUTES)
writeFileSync(`${OUT}/_routes.json`, JSON.stringify(routesFull, null, 2))

let routes = routesFull.map((r) => r.id)
if (only.length) routes = routes.filter((id) => only.includes(id))

for (const id of routes) {
  await page.evaluate((i) => window.__navTo(i), id)
  await page.waitForTimeout(700) // 화면 전환·렌더 안정화
  const found = await page.evaluate(tagFrames)
  const route = routesFull.find((r) => r.id === id) || { id }
  // ROUTES를 권위로: app/web 컴포넌트가 없는(null) 프레임은 프로토타입의 "별도 화면 없음"
  // placeholder다 → DOM "🖥 WEB" 캡션으로 잡혀도 제외한다(앱 전용 화면의 web 오검출 방지).
  for (const cap of ['app', 'web']) if (route[cap] == null) found[cap] = false
  const screen = {
    id,
    group: route.group ?? null,
    label: route.label ?? null,
    appWeb: { app: !!found.app, web: !!found.web },
    frames: {},
  }
  for (const cap of ['app', 'web']) {
    if (!found[cap]) continue
    const ser = await page.evaluate(serializeFrame, `[data-cap="${cap}"]`)
    const a11y = await a11yOf(page, cap)
    screen.frames[cap] = {
      outline: ser?.outline ?? null,
      interactive: ser?.interactive ?? [],
      a11y,
    }
  }
  writeFileSync(`${OUT}/${id}.json`, JSON.stringify(screen, null, 2))
  const ia = screen.frames.app?.interactive.length ?? 0
  const iw = screen.frames.web?.interactive.length ?? 0
  console.log(
    `${id.padEnd(24)} ${found.app ? `app(${ia})` : '      '} ${found.web ? `web(${iw})` : ''}`,
  )
}

await browser.close()
