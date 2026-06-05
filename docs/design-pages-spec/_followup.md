# 후속 결정 — Codex adversarial-review 결과 보류분

베이스라인 PR(commit `94d58af`..`95754c5`) 직전 Codex adversarial-review 로 7개 설계 결정을 검증했다. 일부는 본 PR 에 반영, 일부는 변경 폭/검증 비용 때문에 후속 PR 로 분리했다. 후속 PR 작성자는 본 섹션을 진척 체크리스트로 사용한다.

---

## 반영 완료 (4건)

| Codex 항목 | 적용 위치 | 요약 |
|---|---|---|
| Item 3 · Input `inheritAttrs` | `frontend/src/design-system/Input.vue` (commit `8d61e32`) | `defineOptions({ inheritAttrs: false })` + `<input v-bind="$attrs">` — `name`·`required`·`min`·`aria-*` 등이 wrapper `<div>` 가 아닌 실제 `<input>` 에 붙음 |
| Item 5 · BottomSheet | `frontend/src/design-system/BottomSheet.vue` (commit `8d61e32`) | 모듈 레벨 ref-count scroll lock(nested sheet 누수 차단), topmost-only ESC stack, `watch immediate:true`(mount-while-open), `onBeforeUnmount(() => setOpen(false))`(transition-during-unmount) |
| Item 3 · Fab a11y | `frontend/src/design-system/Fab.vue` (commit `8d61e32`) | prop을 `label` → `ariaLabel`(필수)로 복구. 호출은 `:ariaLabel="'…'"` |
| Item 6 · Tailwind preflight 순서 | `frontend/src/design-system/tokens.css` (commit `03f0aff`) | 2차 토큰 `:root` + 베이스 `html,body` 를 `@layer base {}` 안으로 — 다크 테마 도입 시 cascade 안전 |
| Item 7 · 카탈로그 selector 페이지별 명세 | `docs/design-pages-spec/` (본 PR) | ~~selector 4종~~ → route.id + `window.__navTo('<id>')` 채택. 51개 전수 페이지 헤더 생성. |

---

## 후속 PR 대기 (Codex 1·2·3 잔여·4·5 잔여)

### Item 1 — 토큰 우회 차단 (1차 vs 2차 정책 확정)

- **깨질 지점**: `@theme` 에 1차 primitive(`--color-brand-500`, `--radius-md`, …)를 두면 Tailwind v4 가 `bg-brand-500`, `rounded-md` 유틸리티를 자동 노출. "2차만 참조" 정책이 컴파일러 레벨에서 우회 가능. `--radius-*` 는 Tailwind 기본 네임스페이스와 직접 충돌해서 `rounded-md` 클래스가 이 프로젝트의 `13px` 로 변함.
- **본 PR 잔여 흔적**: `frontend/src/pages/home/HomePage.vue:314` (`bg-[var(--color-brand-300)]` primitive 직접 참조), `IntroPage.vue:24`·`Fab.vue:28-29`·`TabBar.vue:45`·`CaptureStep1Page.vue:111,115` 의 `text-3xl`/`text-2xl`/`text-lg` (Tailwind 기본 `--text-*` 스케일로 렌더, 우리 `--font-size-*` 가 아님)
- **권장 fix** (양자택일): (a) 엄격 — 1차 변수명을 `--primitive-color-brand-500` 처럼 Tailwind 네임스페이스 밖으로 빼고 페이지는 2차만 사용, (b) 실용 — semantic을 `@theme inline { --color-f5-surface, --radius-f5-card, --text-f5-body }` 로 올리고 표준 유틸리티 혼용 명시 허용
- **출처**: https://tailwindcss.com/docs/theme, https://tailwindcss.com/docs/border-radius

### Item 2 — text-[var(…)] 패턴 강제 (lint 규칙)

- **깨질 지점**: `text-[color:var(...)]` / `text-[length:var(...)]` 타입 힌트 누락 시 Tailwind 가 색·길이 모호성으로 잘못 매핑(font-size 가 이김). 본 PR 에서 sed 로 일괄 교체했으나 후속 작성자가 잊을 위험이 큼. 현재 코드의 primitive 직접 참조·표준 클래스 혼용이 그 증거.
- **권장 fix**: ESLint 커스텀 rule 작성 — (a) `text-\[var\(--` 타입 힌트 누락, (b) `--color-(brand|accent|ink|warm)-(50|100|200|300|500|600|700)` primitive 직접 참조, (c) `text-(base|sm|lg|xl|[23]xl)` / `rounded-(md|sm|lg|xl)` 등 token-충돌 표준 클래스 사용 금지. Stylelint 는 Vue template 클래스 검사가 약해 1차 guard 로 부적합.
- **출처**: https://tailwindcss.com/docs/adding-custom-styles#resolving-ambiguities

### Item 3 잔여 — atomic 계약 보강

- **Button** — `loading` 시 slot 텍스트 변경은 호출자 책임. `pill` boolean 은 radius 체계가 늘면 한계. 후속에서 `radius="pill"` 통합 검토.
- **Input** — `error` 상태에서 helper `<p>` 가 사라지면 `aria-describedby` 가 가리키는 id 가 DOM 에서 없어짐. 항상 helper 노드는 두고 `hidden` 으로 토글하거나 helper id 별도 관리.
- **Card** — `interactive` 단독 사용 시 `tabindex="0"` + `keydown` Enter/Space 핸들러 미구현. 강제로 `as="button"` 으로 좁히거나, 두 prop 의 의존을 type 으로 표현.
- **TabBar** — `role="tablist"` / `role="tab"` 은 실제 tabpanel·aria-controls·키보드 navigation 을 요구하는 ARIA tabs 패턴. 이 컴포넌트는 bottom navigation 이므로 `role="navigation"` 또는 평범한 `<nav>` 로 낮추고 `aria-current="page"` 사용.
- **출처**: https://www.w3.org/WAI/ARIA/apg/patterns/tabs/, https://www.w3.org/WAI/ARIA/apg/patterns/dialog-modal/

### Item 4 — 모바일/웹 동거 분리 (HomePage 외 후속 페이지 패턴)

- **깨질 지점**: 한 페이지 안에서 `md:hidden` / `hidden md:grid` 로 두 레이아웃을 동시 mount. mock 단계에선 무해하지만 후속 페이지가 layout subtree 에서 API 호출 컴포넌트를 넣는 순간 숨겨진 쪽도 lifecycle 정상 실행되어 fetch·event listener 중복. 모바일 전용 풀스크린 step 처럼 back-stack 분리가 필요한 화면은 CSS 분기로 표현 불가.
- **권장 fix**: route 는 공유하되 `HomeMobile.vue` / `HomeDesktop.vue` 로 분리, viewport composable 로 한쪽만 `v-if` mount + dynamic import 로 chunk 분리. 모바일 전용 back-stack 이 필요한 페이지에 한해 child route 추가.
- **출처**: https://vuejs.org/guide/essentials/conditional.html#v-if-vs-v-show, https://router.vuejs.org/guide/essentials/named-views

### Item 5 잔여 — BottomSheet dialog 완성

본 PR 은 lifecycle 결함만 봉합. 다음은 후속.

- focus trap, initial focus(첫 focusable 요소), return focus(닫을 때 트리거 요소로) 미구현
- visible close button(`aria-label="닫기"`) 없음 — backdrop·ESC 만으로 접근성 부족
- `Teleport to="body"` → 정적 `<div id="overlays"></div>` 로 변경(SSR/stacking 안정)
- **출처**: https://www.w3.org/WAI/ARIA/apg/patterns/dialog-modal/

---

## 코드 잔여 (Codex 리뷰 외)

- `frontend/src/pages/HomeView.vue`, `frontend/src/pages/AboutView.vue` — Vite 보일러플레이트, 라우터에서 빠진 미사용 파일. 후속 PR 에서 삭제 검토.
- `npm run dev` 에서 콘솔 warning 3건: `Vue Router warn: No match for "/feed" "/recommend" "/mypage"` — TabBar `RouterLink` 가 미정의 라우트를 가리킴. 후속 카테고리 PR(MAIN feed/recommend, 마이) 진행 시 자연 해소.
