# 프론트엔드 후속 결정 · 기술부채 (단일 허브)

> 이 문서는 프론트엔드 부채·후속 결정의 **단일 추적 허브**다. 출처는 둘이다.
>
> - **(A) Codex adversarial-review** — 베이스라인 PR(commit `94d58af`..`95754c5`) 직전 7개 설계 결정을 적대적으로 검증한 결과.
> - **(B) 분석 로드맵(L0~L8)** — 프론트 전반을 레이어별로 훑으며 진단한 부채·연기결정. 이 분석 문서는 **git 에 추적되지 않아 곧 사라지므로**, 그 부채의 **근거(왜)를 이 문서 안에 자립적으로** 옮겨 적었다.
>
> B 항목 형식은 **근거 → 반영할 것 → 트리거(언제) → 출처(L#)** 다. A 와 겹치는 항목은 중복 서술 없이 역참조한다.
> 본문 항목 헤딩의 코드(`B5-2` 등)는 검색·링크용 안정 키다.

---

## 우선순위 인덱스

🔴 높음(보안·핵심가치) · 🟡 중간(기능 활성화 시 필수) · ⚪ 낮음(quick-win·연기)

| 우선 | 항목 | 출처 | 트리거(언제) |
|---|---|---|---|
| 🔴 | [B5-1 XSS 방어선](#b5-1-xss-방어선) | L5 | v-html·외부콘텐츠 화면 (lint 는 즉시) ✅ 부분 해소(lint) |
| 🔴 | ~~[B5-2 응답 인터셉터 부재](#b5-2-응답-인터셉터-부재)~~ ✅ 해소 | L5 | 첫 http 소비자 |
| 🔴 | [B6-1 ASYNC 폴링 컴포저블](#b6-1-async-폴링-컴포저블) | L6 | capture·레시피 import 구현 |
| 🔴 | [Item 4 모바일·웹 동거 분리](#item-4--모바일웹-동거-분리-homepage-외-후속-페이지-패턴) | A | 숨긴 레이아웃에 API 호출 들어갈 때 |
| 🟡 | ~~[B1-3 동기 mount → isReady](#b1-3-동기-mount-에서-isready-마운트로)~~ ✅ 해소 | L1 | 인증 가드 도입 시 |
| 🟡 | [~~B2-1 인증 가드 부재~~](#b2-1-인증-가드-부재) | L2 | 인증 구현 시 ✅ 해소 |
| 🟡 | [B3-1 feature-slice 전환](#b3-1-feature-slice-전환) | L3 | 첫 도메인이 store+api+types 동시 요구 |
| 🟡 | ~~[B5-3 이중 영속 미통합](#b5-3-이중-영속-전략-미통합)~~ ✅ 해소 | L5 | 인증/store 활성화 |
| 🟡 | [~~B5-4 토큰 writer 부재~~](#b5-4-토큰-writerremover-부재) | L5 | 로그인 구현 시 ✅ 해소 |
| 🟡 | [~~B6-2 mock → MSW 전환~~](#b6-2-mock-에서-msw-로-전환) | L6 | 첫 http 소비자 ✅ 해소 |
| 🟡 | [B6-3 dead catch](#b6-3-도달-불가-catch-잔재) | L6 | http 도입 시 |
| 🟡 | [B7-1 zod 경계 검증](#b7-1-zod-경계-검증) | L7 | 첫 http 소비자 |
| 🟡 | [B7-2 3겹 변환 매퍼](#b7-2-3겹-변환-매퍼) | L7 | 첫 http 소비자 |
| 🟡 | [B4-2 shadow·ring raw rgba](#b4-2-shadowring-raw-rgba-미참조) | L4 | 다크/리브랜딩 도입 |
| 🟡 | [B4-4 다크 테마 자리만 예약](#b4-4-다크-테마-미구현) | L4 | 다크 도입 |
| 🟡 | [~~B8-1 테스트 0 · passWithNoTests~~](#b8-1-테스트-0-과-passwithnotests-green-위장) | L8 | 첫 기능 안정화 ✅ 해소 |
| 🟡 | [~~B8-2 a11y 정적 lint~~](#b8-2-a11y-정적-lint-부재) | L8 | 즉시~가능 ✅ 해소 |
| 🟡 | [B8-3 aria-live 부재](#b8-3-aria-live-0-동적-알림-무고지) | L8 | 폼·로딩 화면 |
| 🟡 | [B8-4 1회성 리뷰 → 상시 게이트](#b8-4-1회성-리뷰를-상시-게이트로) | L8 | — |
| 🟡 | [B1-4 전역 errorHandler 부재](#b1-4-전역-errorhandler-부재) | L1 | 모니터링 연동 |
| 🟡 | [B1-5 App.vue 전역 호스트 자리](#b1-5-appvue-전역-단일-호스트-자리) | L1 | 첫 토스트/모달 |
| ⚪ | [~~B1-1 index.html 메타 부재~~](#b1-1-indexhtml-메타-부재) | L1 | 즉시 ✅ 해소 |
| ⚪ | [~~B1-2 main.css 순서 주석~~](#b1-2-maincss-캐스케이드-순서-주석) | L1 | 즉시 ✅ 해소 |
| ⚪ | [B2-2 scrollBehavior 미정의](#b2-2-scrollbehavior-미정의) | L2 | 목록/피드 화면 |
| ⚪ | [B2-3 화면 분류 기준](#b2-3-화면-51-route-vs-서브상태-분류-기준) | L2 | IA 확장 시 |
| ⚪ | [~~B3-2 별칭 혼용 통일~~](#b3-2-별칭-혼용-통일) | L3 | 즉시 ✅ 해소 |
| ⚪ | [B4-1 usage-doc 부재](#b4-1-usage-doc-부재) | L4 | 신규 기여자 |
| ⚪ | [B4-3 emoji 아이콘 placeholder](#b4-3-emoji-아이콘-placeholder) | L4 | 아이콘셋 도입 |
| ⚪ | [B4-5 3차 토큰 승격 신호](#b4-5-3차-토큰-승격-신호) | L4 | 부위값 3회 반복 |
| ⚪ | [B4-6 Storybook 검토](#b4-6-storybook-임계-초과) | L4 | — |
| ⚪ | [~~B5-5 env untyped~~](#b5-5-env-untyped--누락-가드) | L5 | 즉시~가능 ✅ 해소 |
| ⚪ | [~~B7-3 types/ 빈 골격~~](#b7-3-types-빈-골격) | L7 | 첫 타입 export ✅ 해소 |
| ⚪ | [D1-1 refresh 응답 계약 미명문화](#d1-1-refresh-응답-계약-미명문화) | — | 백엔드 협의 완료 시 |

---

## A. Codex adversarial-review (검증된 부채)

베이스라인 PR 직전 Codex adversarial-review 로 7개 설계 결정을 검증했다. 일부는 본 PR 에 반영, 일부는 변경 폭/검증 비용 때문에 후속 PR 로 분리했다. 후속 PR 작성자는 본 섹션을 진척 체크리스트로 사용한다.

### 반영 완료 (4건)

| Codex 항목 | 적용 위치 | 요약 |
|---|---|---|
| Item 3 · Input `inheritAttrs` | `frontend/src/design-system/Input.vue` (commit `8d61e32`) | `defineOptions({ inheritAttrs: false })` + `<input v-bind="$attrs">` — `name`·`required`·`min`·`aria-*` 등이 wrapper `<div>` 가 아닌 실제 `<input>` 에 붙음 |
| Item 5 · BottomSheet | `frontend/src/design-system/BottomSheet.vue` (commit `8d61e32`) | 모듈 레벨 ref-count scroll lock(nested sheet 누수 차단), topmost-only ESC stack, `watch immediate:true`(mount-while-open), `onBeforeUnmount(() => setOpen(false))`(transition-during-unmount) |
| Item 3 · Fab a11y | `frontend/src/design-system/Fab.vue` (commit `8d61e32`) | prop을 `label` → `ariaLabel`(필수)로 복구. 호출은 `:ariaLabel="'…'"` |
| Item 6 · Tailwind preflight 순서 | `frontend/src/design-system/tokens.css` (commit `03f0aff`) | 2차 토큰 `:root` + 베이스 `html,body` 를 `@layer base {}` 안으로 — 다크 테마 도입 시 cascade 안전 |
| Item 7 · 카탈로그 selector 페이지별 명세 | `docs/design-pages-spec/` (본 PR) | ~~selector 4종~~ → route.id + `window.__navTo('<id>')` 채택. 51개 전수 페이지 헤더 생성. |

### 후속 PR 대기 (Codex 1·2·3 잔여·4·5 잔여)

#### Item 1 — 토큰 우회 차단 (1차 vs 2차 정책 확정)

> **상태: ✅ 해소** — **(b) 실용** 채택(chore/yuwon/lint-test-gate). 2차 semantic 을 `@theme inline` 으로 `f5-*` 유틸리티(`bg-f5-surface`, `text-f5-body`, `rounded-f5-md` 등)로 승격하고, 토큰 충돌 표준 클래스·primitive 직접 참조는 `vue/no-restricted-class` 로 금지. 본 PR 잔여 흔적(HomePage·IntroPage·Fab·TabBar·CaptureStep1 등 17+1건)도 전건 해소.

- **깨질 지점**: `@theme` 에 1차 primitive(`--color-brand-500`, `--radius-md`, …)를 두면 Tailwind v4 가 `bg-brand-500`, `rounded-md` 유틸리티를 자동 노출. "2차만 참조" 정책이 컴파일러 레벨에서 우회 가능. `--radius-*` 는 Tailwind 기본 네임스페이스와 직접 충돌해서 `rounded-md` 클래스가 이 프로젝트의 `13px` 로 변함.
- **본 PR 잔여 흔적**: `frontend/src/pages/home/HomePage.vue:314` (`bg-[var(--color-brand-300)]` primitive 직접 참조), `IntroPage.vue:24`·`Fab.vue:28-29`·`TabBar.vue:45`·`CaptureStep1Page.vue:111,115` 의 `text-3xl`/`text-2xl`/`text-lg` (Tailwind 기본 `--text-*` 스케일로 렌더, 우리 `--font-size-*` 가 아님)
- **권장 fix** (양자택일): (a) 엄격 — 1차 변수명을 `--primitive-color-brand-500` 처럼 Tailwind 네임스페이스 밖으로 빼고 페이지는 2차만 사용, (b) 실용 — semantic을 `@theme inline { --color-f5-surface, --radius-f5-card, --text-f5-body }` 로 올리고 표준 유틸리티 혼용 명시 허용
- **출처**: https://tailwindcss.com/docs/theme, https://tailwindcss.com/docs/border-radius

#### Item 2 — text-[var(…)] 패턴 강제 (lint 규칙)

> **상태: ✅ 해소** — `vue/no-restricted-class` 의 정규식 패턴 2종((b) 토큰 충돌 표준 클래스, (c) primitive `var()` arbitrary 참조)으로 강제(chore/yuwon/lint-test-gate). **커스텀 ESLint rule 은 불필요했음.** (a) 타입 힌트 누락은 룰 미커버 — f5-* 유틸 사용 정착으로 `text-[var(…)]` 패턴 자체가 줄어드는 것으로 갈음, 재발 시 패턴 추가.

- **깨질 지점**: `text-[color:var(...)]` / `text-[length:var(...)]` 타입 힌트 누락 시 Tailwind 가 색·길이 모호성으로 잘못 매핑(font-size 가 이김). 본 PR 에서 sed 로 일괄 교체했으나 후속 작성자가 잊을 위험이 큼. 현재 코드의 primitive 직접 참조·표준 클래스 혼용이 그 증거.
- **권장 fix**: ESLint 커스텀 rule 작성 — (a) `text-\[var\(--` 타입 힌트 누락, (b) `--color-(brand|accent|ink|warm)-(50|100|200|300|500|600|700)` primitive 직접 참조, (c) `text-(base|sm|lg|xl|[23]xl)` / `rounded-(md|sm|lg|xl)` 등 token-충돌 표준 클래스 사용 금지. Stylelint 는 Vue template 클래스 검사가 약해 1차 guard 로 부적합.
- **출처**: https://tailwindcss.com/docs/adding-custom-styles#resolving-ambiguities

#### Item 3 잔여 — atomic 계약 보강

- **Button** — `loading` 시 slot 텍스트 변경은 호출자 책임. `pill` boolean 은 radius 체계가 늘면 한계. 후속에서 `radius="pill"` 통합 검토.
- **Input** — `error` 상태에서 helper `<p>` 가 사라지면 `aria-describedby` 가 가리키는 id 가 DOM 에서 없어짐. 항상 helper 노드는 두고 `hidden` 으로 토글하거나 helper id 별도 관리.
- **Card** — `interactive` 단독 사용 시 `tabindex="0"` + `keydown` Enter/Space 핸들러 미구현. 강제로 `as="button"` 으로 좁히거나, 두 prop 의 의존을 type 으로 표현.
- **TabBar** — `role="tablist"` / `role="tab"` 은 실제 tabpanel·aria-controls·키보드 navigation 을 요구하는 ARIA tabs 패턴. 이 컴포넌트는 bottom navigation 이므로 `role="navigation"` 또는 평범한 `<nav>` 로 낮추고 `aria-current="page"` 사용.
- **출처**: https://www.w3.org/WAI/ARIA/apg/patterns/tabs/, https://www.w3.org/WAI/ARIA/apg/patterns/dialog-modal/

#### Item 4 — 모바일/웹 동거 분리 (HomePage 외 후속 페이지 패턴)

- **깨질 지점**: 한 페이지 안에서 `md:hidden` / `hidden md:grid` 로 두 레이아웃을 동시 mount. mock 단계에선 무해하지만 후속 페이지가 layout subtree 에서 API 호출 컴포넌트를 넣는 순간 숨겨진 쪽도 lifecycle 정상 실행되어 fetch·event listener 중복. 모바일 전용 풀스크린 step 처럼 back-stack 분리가 필요한 화면은 CSS 분기로 표현 불가.
- **권장 fix**: route 는 공유하되 `HomeMobile.vue` / `HomeDesktop.vue` 로 분리, viewport composable 로 한쪽만 `v-if` mount + dynamic import 로 chunk 분리. 모바일 전용 back-stack 이 필요한 페이지에 한해 child route 추가.
- **출처**: https://vuejs.org/guide/essentials/conditional.html#v-if-vs-v-show, https://router.vuejs.org/guide/essentials/named-views

#### Item 5 잔여 — BottomSheet dialog 완성

본 PR 은 lifecycle 결함만 봉합. 다음은 후속.

- focus trap, initial focus(첫 focusable 요소), return focus(닫을 때 트리거 요소로) 미구현
- visible close button(`aria-label="닫기"`) 없음 — backdrop·ESC 만으로 접근성 부족
- `Teleport to="body"` → 정적 `<div id="overlays"></div>` 로 변경(SSR/stacking 안정)
- **출처**: https://www.w3.org/WAI/ARIA/apg/patterns/dialog-modal/

### 코드 잔여 (Codex 리뷰 외)

- ~~`frontend/src/pages/HomeView.vue`, `frontend/src/pages/AboutView.vue` — Vite 보일러플레이트, 라우터에서 빠진 미사용 파일. 후속 PR 에서 삭제 검토. (`XxxView` 네이밍이 실제 컨벤션 `XxxPage` 와 불일치)~~ ✅ 삭제 완료 — chore/yuwon/lint-test-gate (프로젝트 전역 참조 0 확인)
- `npm run dev` 에서 콘솔 warning 3건: `Vue Router warn: No match for "/feed" "/recommend" "/mypage"` — TabBar `RouterLink` 가 미정의 라우트를 가리킴. 후속 카테고리 PR(MAIN feed/recommend, 마이) 진행 시 자연 해소.

---

## B. 분석 로드맵 파생 부채 (L1~L8)

레이어별 그룹. 각 항목은 **근거 → 반영할 것 → 트리거 → 출처** 순. ★ 표시는 A 섹션과 겹쳐 역참조만 둔 항목.

### L1 — 부트스트랩

#### B1-1 index.html 메타 부재

> **상태: ✅ 해소** — 본 MR(scaffold-cleanup)에서 `lang="ko"`·`<title>냠냠</title>`·description·`viewport-fit=cover`·`theme-color`(brand-500) 반영. apple-touch-icon 은 아이콘 에셋 부재로 생략.

- **근거**: `<html lang="">`·`<title>Vite App`·meta description 부재. 스크린리더가 페이지 언어를 판별 못 하고, 검색엔진의 언어 판별·요약이 실패하며, 모바일 앱인데 `theme-color`·`viewport-fit=cover`(safe-area 전제)가 없어 노치/홈바 영역 대응이 안 된다. 전부 스캐폴드 잔재.
- **반영할 것**: `lang="ko"` · `<title>냠냠` · `meta name="description"` · `viewport-fit=cover` · `theme-color` · `apple-touch-icon`. 단, **라우트별 동적 title/meta 는 index.html 아님** → JS(`router.afterEach` 또는 `@vueuse/head`).
- **트리거**: 즉시 (1줄 quick-win, 저위험).
- **출처**: L1.

#### B1-2 main.css 캐스케이드 순서 주석

> **상태: ✅ 해소** — 본 MR(scaffold-cleanup)에서 `main.css` 에 순서 의도 주석 추가.

- **근거**: `@import 'tailwindcss'` → `tokens.css` 순서가 곧 캐스케이드 우선순위(토큰이 Tailwind 기본값을 덮어쓰도록 뒤에 둠)인데, 주석이 없어 "왜 tokens 가 뒤인지"가 암묵 지식이다.
- **반영할 것**: 순서 의도를 주석 1줄로 명시.
- **트리거**: 즉시 (quick-win).
- **출처**: L1.

#### B1-3 동기 mount 에서 isReady 마운트로

> **상태: ✅ 해소** — `main.ts`가 `app.use(router)` 후 `await router.isReady()` 뒤에 mount하도록 전환. 가드의 비동기 hydrate가 첫 렌더 전에 resolve된다 (http 인터셉터 MR).

- **근거**: `main.ts` 가 `app.mount('#app')` 를 동기 호출한다. 인증 가드(`beforeEach`)가 비동기 인증 확인(API 호출)을 하게 되면, 가드 resolve 전에 미인증 화면이 잠깐 렌더됐다 리다이렉트되는 깜빡임이 생긴다.
- **반영할 것**: `router.isReady().then(() => app.mount('#app'))` 로 전환해 첫 렌더 전 가드 resolve 보장.
- **트리거**: 인증 가드([B2-1](#b2-1-인증-가드-부재)) 도입 시 한 묶음. 가드 없는 현재는 이득 0이므로 미리 바꾸지 않음.
- **출처**: L1.

#### B1-4 전역 errorHandler 부재

- **근거**: `app.config.errorHandler` 가 없어 렌더/라이프사이클 에러가 콘솔로만 새고, 모니터링 도구로 수집되지 않는다.
- **반영할 것**: `app.config.errorHandler` 추가, 모니터링(Sentry 등) 연동 지점으로 사용.
- **트리거**: 모니터링 연동 시.
- **출처**: L1.

#### B1-5 App.vue 전역 단일 호스트 자리

- **근거**: `App.vue` 가 `RouterView` 단독이라 전역 단일 인스턴스 UI(토스트 컨테이너·모달 호스트·ErrorBoundary·전역 키 리스너)를 둘 곳이 없다. 이 자리가 없으면 라우트마다 중복하거나 `layouts/`(현재 빈 골격)가 떠맡게 된다.
- **반영할 것**: "전 화면 공통 + 단일 인스턴스"인 것만 App.vue 직속(토스트·모달 호스트). "화면군별로 다른" 셸은 `layouts/`·라우트 `meta` 로 분기. 페이지 전환/탭 보존이 필요하면 `<RouterView v-slot>` 슬롯에 `<Transition>`/`<KeepAlive>` 삽입.
- **트리거**: 첫 토스트/모달이 필요한 시점.
- **출처**: L1.

### L2 — 라우팅

#### B2-1 인증 가드 부재

> **상태: ✅ 해소** — `src/router/guard.ts` + 테스트로 구현됨 (commit 8d32816).

- **근거**: 라우터에 `beforeEach`/`meta` 가 전혀 없어 모든 라우트가 무조건 통과한다. 로그아웃 상태로 `/home` 을 직접 쳐도 그대로 렌더 — 접근 제어가 0.
- **반영할 것**: `meta.requiresAuth` + 단일 `beforeEach` 로 선언적 접근 정책을 한 곳에 둠. 비동기 인증 확인이 들어가므로 [B1-3 isReady 마운트](#b1-3-동기-mount-에서-isready-마운트로)와 반드시 함께.
- **트리거**: 인증 구현 시.
- **출처**: L2.

#### B2-2 scrollBehavior 미정의

- **근거**: `scrollBehavior` 가 없어 라우트 전환·뒤로가기 시 스크롤 복원이 일어나지 않는다. 짧은 화면에선 무해하나 긴 목록/피드에서 체감된다.
- **반영할 것**: `scrollBehavior` 정의(뒤로가기 시 `savedPosition` 복원, 신규 진입은 top).
- **트리거**: 스크롤 긴 목록/피드 화면 등장 시.
- **출처**: L2.

#### B2-3 화면 51 route vs 서브상태 분류 기준

- **근거**: 체크리스트 51화면을 그대로 라우트화하면 모달·시트까지 URL·history 를 가져 오염되고, 딥링크로 떠도는 무맥락 오버레이가 생긴다. "화면" ≠ "라우트".
- **반영할 것**: 기준을 의사결정 가이드로 고정 — "직접 링크·새로고침 복원·뒤로가기 닫기가 의미 있나?" yes→라우트(own URL), no(부모 위 전이)→비라우트(모달/시트/스텝/탭 = query param·로컬상태·`<dialog>`). 스텝 플로우(기록·가입·가져오기)는 양다리이므로 화면별로 명시 결정.
- **트리거**: IA 확장(카테고리 PR) 시 각 화면 라우팅 결정 기준으로 사용.
- **출처**: L2.

### L3 — 디렉토리

#### B3-1 feature-slice 전환

- **근거**: 하위 레이어는 타입별 버킷인데 `pages/` 만 도메인별이라 그룹핑이 **비대칭** — "도메인 경계를 어디서 그을지 미정"의 신호. 타입별을 유지하면 한 도메인(recipe 등)이 `pages·stores·types·services` 4~6곳에 흩어지고, 도메인 8~10개가 되면 `stores/` 가 접두사로 구분하는 평면 더미가 된다.
- **반영할 것**: `pages/<domain>/` 를 `features/<domain>/{pages,components,store,api,types,index.ts}` 로 승격하고 공유물(design-system·http·공통 composable)은 `shared/` 로. 외부는 `index.ts` 배럴만 import(도메인 경계 물리적 강제).
- **트리거**: 첫 도메인이 store+api+types 를 동시에 요구하는 순간. **stores·types·services 가 빈 지금이 전환 비용 0** 이므로 본격 구현 전에 적극 결정 권고.
- **출처**: L3.

#### B3-2 별칭 혼용 통일

> **상태: ✅ 해소** — 본 MR(scaffold-cleanup)에서 router 의 `../pages/` import 를 `@/pages/` 로 통일.

- **근거**: pages 는 `@/`(절대), router 는 `../pages/`(상대)로 별칭을 혼용한다. 파일 이동·grep 시 일관성이 깨진다. 순수 부채(이점 없음).
- **반영할 것**: `@/` 로 통일.
- **트리거**: 즉시 (quick-win).
- **출처**: L3.

> ★ `pages/HomeView.vue`·`AboutView.vue` 잔재, `.gitkeep` 빈 골격 노이즈 → [A 코드 잔여](#코드-잔여-codex-리뷰-외) 참조.

### L4 — 디자인 시스템

#### B4-1 usage-doc 부재

- **근거**: primer 가 자기 요건으로 든 "사용법 문서"가 없다. atomic 6종인데 사용법이 구전으로만 전해져 신규 기여자가 footgun(아래 [B4-3] 등)을 밟기 쉽다.
- **반영할 것**: 컴포넌트별 usage 문서(또는 [B4-6 Storybook](#b4-6-storybook-임계-초과)). 최소한 토큰 참조 규약(2차만·`color:/length:` prefix·`--space-*`)을 한 문서에 명시.
- **트리거**: 신규 기여자 합류·컴포넌트 3종↑ 추가 시.
- **출처**: L4.

#### B4-2 shadow·ring raw rgba 미참조

- **근거**: `--shadow-*`·`--ring-*` 이 1차 색을 `var()` 로 참조하지 않고 raw rgba 로 재기입(예: `--shadow-brand` 의 `rgba(121,193,47)` = brand-500). 1차 색을 바꿔도 그림자/링은 안 따라오는 미세 일관성 결함 — 다크/리브랜딩 때 표면화.
- **반영할 것**: shadow/ring 의 색 부분을 `color-mix()` 나 `var()` 합성으로 1차 참조화.
- **트리거**: 다크 테마/리브랜딩 도입 시.
- **출처**: L4.

#### B4-3 emoji 아이콘 placeholder

- **근거**: Fab·TabBar 가 emoji 를 아이콘 placeholder 로 쓴다(주석에 교체 예정 명시). 시각·접근성·일관성 모두 임시.
- **반영할 것**: 아이콘 컴포넌트(아이콘셋)로 교체.
- **트리거**: 아이콘셋 도입 시.
- **출처**: L4.

#### B4-4 다크 테마 미구현

- **근거**: 2차 토큰을 `@layer base` 에 둬 다크 override 자리만 예약돼 있고 실제 다크 팔레트는 없다.
- **반영할 것**: 다크는 2차 토큰 한 곳 교체로 끝나도록 설계됨 — 도입 시 `@layer base` 의 2차 변수에 다크 값 override(컴포넌트 무수정). 도입과 함께 [B4-2](#b4-2-shadowring-raw-rgba-미참조)도 해소 필요.
- **트리거**: 다크 도입 결정 시.
- **출처**: L4.

#### B4-5 3차 토큰 승격 신호

- **근거**: 현재 1·2차만(2.5계층). Button 높이 `h-9/11/13`·Fab `size-14/16` 같은 컴포넌트 상수가 토큰 아닌 매직넘버로 흩어져 일관성이 코드 리뷰에 의존한다. 지금 3차를 글로벌에 조기 등록하면 네임스페이스 조기 오염(과설계).
- **반영할 것**: 같은 부위 값이 **3컴포넌트 이상에서 반복**되는 순간 그 값을 2차/3차로 승격. 그 전까지는 현 2.5계층 유지(YAGNI).
- **트리거**: 부위값 3회 이상 반복 관측 시.
- **출처**: L4.

#### B4-6 Storybook 임계 초과

- **근거**: primer 가 "컴포넌트 3종 이상이면 Storybook 검토"를 권고하는데 현재 6종으로 이미 임계 초과. 상태 격리 뷰·시각 회귀 토대가 없다(인프라 비용과 트레이드오프).
- **반영할 것**: Storybook(또는 경량 대안) 도입 검토 — 도입 시 [B4-1 usage-doc] 요건도 함께 충족.
- **트리거**: a11y/시각 회귀 안전망이 필요해질 때.
- **출처**: L4.

> ★ BottomSheet focus trap·visible close → [A Item 5 잔여](#item-5-잔여--bottomsheet-dialog-완성). TabBar `role=tablist` 오용 → [A Item 3 잔여](#item-3-잔여--atomic-계약-보강) 및 [B8-3 이하 a11y](#b8-3-aria-live-0-동적-알림-무고지).

### L5 — 공통 인프라 (보안 최우선)

#### B5-1 XSS 방어선

> **상태: ✅ 부분 해소** — ② `vue/no-v-html` lint 도입(chore/yuwon/lint-test-gate). ③ sanitize(DOMPurify)·④ CSP 는 외부 콘텐츠·사용자 입력 렌더 화면 구현 트리거 유지.

- **근거**: 토큰을 `localStorage['access_token']` 에 두므로(http.ts), XSS 로 우리 페이지 안에서 악성 JS 가 실행되면 그 토큰을 읽어 외부로 빼돌려 **계정 탈취**가 가능하다. 가장 큰 위험 지점은 **레시피 import**(유튜브/인스타 외부 콘텐츠)·사용자 입력(닉네임·메모·댓글)·URL 파라미터. Vue `{{ }}` 가 기본 이스케이프로 대부분 막지만, `v-html`/직접 DOM 삽입이 그 방어를 끄는 스위치다.
- **반영할 것** (겹쳐 막음): ① `{{ }}` 기본값 유지 ② `v-html` 금지/최소화를 `vue/no-v-html` lint 로 강제 ③ 꼭 HTML 렌더가 필요하면 DOMPurify 로 sanitize ④ CSP 헤더(허가 안 된 스크립트 실행·토큰 외부 전송 차단) ⑤ 토큰 단명 + refresh 회전(유출 시 피해 축소). [B7-1 zod 경계 검증](#b7-1-zod-경계-검증)이 이 방어선의 타입 측 짝.
- **트리거**: `vue/no-v-html` lint 는 즉시. sanitize/CSP 는 외부 콘텐츠·사용자 입력을 화면에 렌더하는 화면(레시피 import 등) 구현 시.
- **출처**: L5.

#### B5-2 응답 인터셉터 부재

> **상태: ✅ 해소** — `services/http.ts` 응답 인터셉터가 모든 에러를 `ApiError`(status·code·detail·isNetworkError)로 정규화하고, 401은 refresh single-flight → 원요청 1회 재시도 → 실패 시 logout+intro 이동까지 한 곳에서 처리 (http 인터셉터 MR).

- **근거**: 요청 인터셉터(Bearer 주입)는 있으나 응답 인터셉터가 없다. 401·네트워크 에러·토큰 refresh 가 전부 미처리라, 기능이 붙는 즉시 각 호출처가 try/catch·401 분기를 중복 작성하게 되고 토큰 만료 UX 가 설 자리가 없다.
- **반영할 것**: 응답 인터셉터 1곳에 401→로그아웃·라우팅, 에러 객체 정규화, refresh 토큰 흐름을 집중. 화면은 정규화된 에러만 표시([B6-3 dead catch](#b6-3-도달-불가-catch-잔재)와 한 묶음).
- **트리거**: 첫 http 소비자 시점.
- **출처**: L5.

#### B5-3 이중 영속 전략 미통합

> **상태: ✅ 해소** — **(a)안 채택**: pinia-persist(`persist: true`)가 토큰 영속의 단일 진실원.
> 요청 인터셉터는 auth store getter를 lazy 참조하고, raw localStorage `access_token` 미러는 제거했다.
> logout 시 과거 미러의 고아 키 1회 정리만 유지 (http 인터셉터 MR).

- **근거**: 토큰은 raw localStorage(`http.ts`)에, 나머지 상태는 pinia-persist 에 둘 예정이라 진실원이 2개로 갈린다. 로그아웃 시 양쪽을 따로 비워야 하고, 토큰을 반응형으로 추적 못 한다(`localStorage` 는 비반응형). 갈린 이유는 요청 인터셉터가 매 요청 동기적으로 토큰을 읽어야 해서.
- **반영할 것**: 둘 중 하나로 무결정 상태를 끝낼 것 — (a) auth store+persist 로 토큰 통합하고 인터셉터가 store getter 참조, 또는 (b) 토큰만 의도적으로 localStorage 직접관리로 못박고 그 결정을 명문화.
- **트리거**: 인증/store 활성화 시.
- **출처**: L5.

#### B5-4 토큰 writer/remover 부재

> **상태: ✅ 해소** — `stores/auth.ts` 의 login/logout 구현 (commit 43f9a7c).

- **근거**: 토큰을 저장/삭제하는 코드가 0이다. 즉 로그인이 토큰을 저장하지 않아 인증 흐름이 실제로 닫히지 않는다(현재 능동 소비자 0).
- **반영할 것**: 로그인 성공 시 토큰 저장, 로그아웃 시 제거. 소재는 [B5-3](#b5-3-이중-영속-전략-미통합) 결정에 따름.
- **트리거**: 로그인 구현 시.
- **출처**: L5.

#### B5-5 env untyped · 누락 가드

> **상태: ✅ 해소** — `ImportMetaEnv` 타입 증강은 scaffold-cleanup MR(mr-23)에서 반영. 런타임 누락 가드(`VITE_API_BASE_URL` 빈 값이면 `http.ts`에서 즉시 throw)는 http 인터셉터 MR(mr-25)에서 처리.

- **근거**: `env.d.ts` 가 `vite/client` 만 참조해 `ImportMetaEnv` 가 미증강 → `import.meta.env` 가 `any`. 키 오타·누락이 컴파일에서 안 잡히고, env 가 비면 `baseURL` 이 `undefined` 로 조용히 깨진다. (`.env` 는 git 미추적·localhost URL 이라 비밀값 누출 우려는 없음.)
- **반영할 것**: `ImportMetaEnv` 인터페이스 증강으로 키 타입화 + 부팅 시 누락 가드.
- **트리거**: 즉시~가능(저위험).
- **출처**: L5.

### L6 — 도메인 기능 흐름

#### B6-1 ASYNC 폴링 컴포저블

- **근거**: capture STEP1 의 사진→AI 영양분석은 앱의 **핵심 가치**인데 `onSubmit` 이 `setTimeout`→`/home` 으로 대체돼 ASYNC 패턴이 전무하다. CLAUDE.md 규약은 `POST` 가 `{id,status}` 즉시 반환 → 클라가 `.../status` 1.5~2s 폴링을 요구. 폴링은 타이머·취소(언마운트)·실패·백오프·진행률이 얽혀 난도가 가장 높은데 맨 끝으로 밀려 가장 미검증인 흐름이 됐다(mock-first 함정).
- **반영할 것**: 재사용 composable `useAsyncJob(postFn, statusFn)` 로 추상화 — capture 와 레시피 import 가 같은 패턴이라 타이머·취소·에러를 한 곳에서. 행복 경로보다 이 고위험 흐름을 우선 구현해 리스크를 앞당겨 소진.
- **트리거**: capture·레시피 import 구현 시(가능하면 우선).
- **출처**: L6.

#### B6-2 mock 에서 MSW 로 전환

> **상태: ✅ 해소** — `src/mocks/` 핸들러·in-memory DB + main.ts worker 기동 (commits eafc73b·23385c7·1ab9d15).

- **근거**: 현재 `useHomeMock` 은 네트워크를 안 타는 순수 함수라 직렬화·상태코드·지연·실패가 존재하지 않는다(seam 영구 미검증). MSW 는 실 `fetch`/`XHR` 를 워커가 가로채 가짜 응답(상태코드·JSON·지연)을 주므로 컴포넌트·axios·인터셉터가 실서버처럼 돈다 — 갈아엎기 비용·리스크가 useHomeMock 보다 낮다(교체 = `worker.start()` env 게이트 토글, `useHome` 은 1일차부터 실 http 경로로 작성돼 무수정).
- **반영할 것**: 이미 만든 `useHomeMock` 은 그대로 두되, **다음 데이터 화면부터는 useHomeMock 패턴을 답습하지 말고 `useHome + http + MSW 핸들러` 로 출발**해 `useHomeMock→useHome` 재작성을 통째로 건너뜀. (POST-후-navigate 화면은 에러·ASYNC 실제 구현 전엔 MSW 이득이 얇으니 데이터·고위험 화면 우선.)
- **트리거**: 첫 http 소비자 시점(소비자 0인 지금 MSW 만 먼저 깔면 가동 핸들러 없어 이르다).
- **출처**: L6.

#### B6-3 도달 불가 catch 잔재

> **상태: 진행 중** — 에러 정규화 1곳(`ApiError`, [B5-2](#b5-2-응답-인터셉터-부재) 해소)이 확보돼 전제 충족. 각 화면이 http로 전환하며 catch를 살릴 때 자연 해소 진행 중.

- **근거**: 폼 4화면의 `catch(formError = ...)` 가 mock Promise 가 reject 를 안 해 도달 불가능한 죽은 코드다. 에러 UI 가 한 번도 렌더되지 않아 "에러 상태가 어떻게 보이는지" 미검증(signup 은 클라 validation 만 살아 있고 서버 409 는 dead — 커버리지 절반).
- **반영할 것**: http 도입 시 mock `setTimeout` 을 실 호출로 바꾸고 `catch` 를 살리되, **에러 정규화는 [B5-2 응답 인터셉터](#b5-2-응답-인터셉터-부재) 1곳**에서 처리(화면은 정규화된 에러만 표시, 중복 try/catch 회피). 그 전까지 dead 상태는 "예약"이 아니라 부채로 인지.
- **트리거**: http 도입 시.
- **출처**: L6.

> ★ `md:hidden`/`hidden md:grid` 동시 mount 플랫폼 분기 → [A Item 4](#item-4--모바일웹-동거-분리-homepage-외-후속-페이지-패턴). 보강: 레이아웃만 다른 화면은 현 md 토글 유지, **동작이 갈리는 화면**(capture STEP2 앱 갤러리 등)은 `useMediaQuery`+`<component :is>` 나 라우트 meta 로 컴포넌트 자체를 분기.

### L7 — 데이터 계약

#### B7-1 zod 경계 검증

- **근거**: TypeScript 타입은 빌드 시 지워져 실제 응답을 런타임에 검사하지 않는다. `API.md` 는 "자주 바뀜"이라 명시된 문서라, 명세가 바뀌거나 외부 데이터가 깨지면 잘못된 값이 타입의 거짓 안심을 업고 흘러 화면 깊은 곳에서 터진다. OpenAPI codegen 은 백엔드 Swagger 가 정확·안정해야 하는데 controller·DTO 미구현이라 현재 소스가 없다.
- **반영할 것**: zod 스키마를 `features/<domain>/types.ts` 에 두고(`type X = z.infer<typeof Schema>` 로 타입 자동 추론 → 중복 `interface` 선언 해소), `.parse` 는 **도메인 경계 `api.ts` 한 곳**에서 호출. **신뢰 못 할 경계에만**(레시피 import·AI 응답·잦은 변경) — 내부 신뢰 데이터·hot path 엔 생략. `optional/nullable/nullish/default` 를 백엔드 실제 "없음" 규약(undefined/null/""/[])에 맞춰 정확히 선택. 모바일 우선이라 zod4(`zod/mini`) vs valibot 번들 저울질. [B5-1 XSS](#b5-1-xss-방어선)의 타입 측 짝.
- **트리거**: 첫 http 소비자 시점.
- **출처**: L7.

#### B7-2 3겹 변환 매퍼

- **근거**: 프론트 표현형과 백엔드 명세가 **세 축에서 동시에** 어긋난다 — ① 형태(중첩 `macros[]` ↔ 평면 `carb_g`), ② 의미(enum `breakfast` ↔ 한글 `'아침'`), ③ 표현(ISO8601 `eaten_at` ↔ `HH:MM`). 전역 응답 인터셉터 camelize 는 ①(평면→중첩)·②(의미)·③(날짜)를 못 풀고 키 이름만 바꿀 뿐이며, 의도 안 한 전역 변환은 디버깅을 흐린다.
- **반영할 것**: 변환을 **도메인 api 모듈 한 곳**(`features/<domain>/api.ts` 의 `toMeal(dto)` 같은 매퍼)에서 명시적으로. 3겹을 한 함수가 책임지면 테스트도 그 함수에 집중(테스트 ROI 최고). `useHome`/`HomePage` 는 무수정. 전역 camelize 금지.
- **트리거**: 첫 http 소비자 시점([B7-1](#b7-1-zod-경계-검증)·[B6-2](#b6-2-mock-에서-msw-로-전환)과 한 묶음).
- **출처**: L7.

#### B7-3 types/ 빈 골격

> **상태: ✅ 해소** — `types/api.ts` 계약 타입 작성 (commit b191153).

- **근거**: `src/types/` 가 `.gitkeep` 빈 골격이고, 도메인 표현형은 `useHomeMock` 안에 unexported `interface` 5종으로만 산다. 두 번째 소비자가 생기는 순간 복붙·재선언이 강제된다("있는데 안 씀" 노이즈의 타입판).
- **반영할 것**: 로컬 interface 를 **export 하는 순간이 곧 옮길 신호** — [B3-1 feature-slice](#b3-1-feature-slice-전환) 결정에 따라 `features/<domain>/types.ts` 로(또는 cursor 페이지네이션·ASYNC status 처럼 전 도메인 공통 계약만 `shared/`). 그 전까진 로컬 유지가 옳다(억지 공유 금지).
- **트리거**: 첫 타입 export(두 번째 소비자) 시점.
- **출처**: L7.

#### D1-1 refresh 응답 계약 미명문화

> **상태: ⏳ 백엔드 협의 대기** — `http.ts` 인터셉터는 refresh 시 새 `{ access, refresh }` 쌍을 받아 토큰을 교체(회전)하도록 구현돼 있다. 그러나 `/auth/token/refresh` 응답이 `{ access, refresh, is_onboarded }`를 반환한다는 계약은 백엔드와 아직 미협의 상태로, `docs/API.md`에서 제외했다.

- **반영할 것**: 백엔드 확인 후 `docs/API.md` 26번째 줄을 `→ { access, refresh, is_onboarded } (회전 — 기존 refresh는 소비되고 새 토큰 쌍 발급)`으로 복원.
- **트리거**: 백엔드 협의 완료 시.

### L8 — 구현 디테일 · 품질

#### B8-1 테스트 0 과 passWithNoTests green 위장

> **상태: ✅ 해소** — 테스트는 기존 존재(스펙 10개·32 테스트) + 본 MR(chore/yuwon/lint-test-gate)이 `passWithNoTests` 제거로 "0개 통과" green 위장 차단.

- **근거**: 테스트 인프라(vitest4·jsdom·@vue/test-utils·tsconfig.vitest)는 깔렸으나 작동 테스트가 0개다. `passWithNoTests:true` 라 `test:unit` 이 0개로도 통과해 **CI 배지가 초록이어도 실검증은 0**(green 위장). dead catch 류 "한 번도 안 돌려본 코드"가 안전망 없이 쌓인다.
- **반영할 것**: ROI 가 높은 순수 로직부터 — ① BottomSheet 동시성(ref-count scroll lock·topmost ESC 스택) ② 폼 `canSubmit` 게이트·`submitting` 재진입 잠금 ③ 미래 도메인 매퍼([B7-2](#b7-2-3겹-변환-매퍼))·zod 스키마 `.parse`. mock UI 스냅샷은 후순위. **첫 테스트 작성 시 `passWithNoTests` 제거**해 "0개 통과"를 막는다.
- **트리거**: UI 가 안정되고 첫 순수 로직(매퍼·폴링)이 생기는 시점.
- **출처**: L8.

#### B8-2 a11y 정적 lint 부재

> **상태: ✅ 해소** — `eslint-plugin-vuejs-accessibility` flat/recommended 도입(chore/yuwon/lint-test-gate). 디자인시스템 `<Input>` 래퍼 오탐(form-control-has-label)은 사유 주석과 함께 국소 조정. 런타임 axe-core/vitest-axe 는 후속 검토 유지.

- **근거**: a11y 가 수동·리뷰 의존이라 TabBar `role=tablist` 오용처럼 사람이 놓치는 것을 못 잡고 회귀에 무방비. 잘못 쓴 ARIA 가 안 쓴 것보다 나쁘다.
- **반영할 것**: `eslint-plugin-vuejs-accessibility`(정적) 도입. 테스트 인프라가 서면 `axe-core`/`vitest-axe`(런타임)도 검토.
- **트리거**: 즉시~가능(CI 무료).
- **출처**: L8.

#### B8-3 aria-live 0 동적 알림 무고지

- **근거**: 입력 경계(Input `useId` 라벨·Button `aria-busy`)는 견고하나, 전 페이지에 `aria-live` 가 0이라 폼 에러·로딩 결과가 스크린리더에 고지되지 않는다(a11y 갭은 동적·오버레이 영역에 몰림).
- **반영할 것**: 폼 에러/제출 결과/로딩을 `aria-live="polite"` 영역으로 고지. 함께 — TabBar `<nav>`+`aria-current` 격하, BottomSheet focus trap·return focus·`inert` 배경, Card interactive `tabindex`+keydown, Input helper 노드 항상 두고 `hidden` 토글(`aria-describedby` 타깃 유지).
- **트리거**: 폼·로딩 화면 본격 구현 시. (개별 컴포넌트 항목은 [A Item 3 잔여](#item-3-잔여--atomic-계약-보강)·[Item 5 잔여](#item-5-잔여--bottomsheet-dialog-완성)와 중복 — 거기 우선.)
- **출처**: L8.

#### B8-4 1회성 리뷰를 상시 게이트로

- **근거**: Codex adversarial-review 가 이 프로젝트 유일의 error-correction 루프인데 **1회성**이다. 지속 방어선(CI test gate·a11y lint·토큰 lint)이 없어, 이번에 짚은 부채를 막는 자동 장치가 없다 — 다음 회귀(새 컴포넌트가 또 `text-[var]` 힌트 누락, 새 모달이 또 focus trap 누락)는 다시 사람 눈에 의존.
- **반영할 것**: 1회성 리뷰를 반복 게이트로 승격 — [Item 2 커스텀 ESLint rule](#item-2--text-var-패턴-강제-lint-규칙)(토큰 우회 차단) + [B8-2 a11y lint](#b8-2-a11y-정적-lint-부재) + 첫 테스트와 함께 `passWithNoTests` 제거를 한 묶음으로.
- **트리거**: 첫 테스트/lint 도입과 동시.
- **출처**: L8.

---

## 읽는 순서 (후속 작성자용)

1. **우선순위 인덱스** — 지금 손댈 것(🔴) vs 트리거 대기(🟡⚪) 한눈 파악.
2. 손대는 기능의 트리거가 걸린 항목을 인덱스에서 찾아 본문(A/B)으로 점프.
3. 다수 트리거가 **"첫 http 소비자"** 로 수렴 — 그 시점엔 [B5-2](#b5-2-응답-인터셉터-부재)·[B6-2](#b6-2-mock-에서-msw-로-전환)·[B6-3](#b6-3-도달-불가-catch-잔재)·[B7-1](#b7-1-zod-경계-검증)·[B7-2](#b7-2-3겹-변환-매퍼)를 한 묶음으로 처리.

---

## 인계: 부채 MR 남은 작업 (2026-06-11 기준, 완료 시 본 섹션 삭제)

> 부채 MR 3건(!23 scaffold-cleanup · !24 lint-test-gate · !25 http-response-interceptor)이 **생성·미머지** 상태.
> 로컬 워크트리 유지 중: `.claude/worktrees/agent-ab16121becf85182c`(!23) · `agent-a3582f4de7840f322`(!24) · `agent-a1907c73d9f627382`(!25). 배경 계획(참고용): `~/.claude/plans/replicated-jingling-manatee.md`

- [ ] **1. !25 API.md 수정 철회** — !25 워크트리에서 `git revert 1b51d60`(docs/API.md 1줄, `/auth/token/refresh` 응답 명세) 후 push. 이유: 백엔드 협의 전이라 코드만 유지하고 문서 선반영은 철회.
- [ ] **2. !25 overview 갱신** — description의 "docs/API.md 명세 보강" 불릿을 "철회 — **백엔드 협의 후 `→ { access, refresh }`(회전) 명세 추가 필요**"로 교체(`glab mr update 25 --description`). ⚠️ !25 코드는 refresh 응답에 `access`·`refresh` 둘 다 필수로 검증(백엔드 `AuthService.tokenRefresh()` rotation 기준) — 백엔드가 access-only로 응답하면 전원 로그아웃되므로 협의 필수.
- [ ] **3. 머지 (순서 고정: !23 → !24 → !25)** — 각 머지 후 다음 브랜치에 `origin/develop`을 **merge로** 반영(rebase 금지). 본 문서 우선순위 인덱스 표에서 1줄 충돌 예상 — 양쪽 표기 모두 보존. 전체 머지 후 develop에서 `cd frontend && npm ci && npm run lint && npm run type-check && npm run test:unit -- --run && npm run build` 전부 green 확인.
- [ ] **4. 머지 후 정리** — ① `.oxlintrc.json`의 handlers.ts·me.ts 국소 override 제거(!24가 우회한 원인을 !25가 해소함) ② 워크트리 3개 `git worktree remove` ③ 본 섹션 갱신.
- [ ] **5. MR4 — [B3-1 feature-slice 전환](#b3-1-feature-slice-전환)** (전환 확정됨, 별도 단독 MR) — `pages/<domain>/` → `features/<domain>/{pages,components,store,api,types,index.ts}` + 공유물 `shared/`. **동작 변경 0의 이동만**으로 구성(리뷰는 `--stat`+테스트 통과로 검증), 팀원 in-flight 브랜치가 비는 틈에 진행.
