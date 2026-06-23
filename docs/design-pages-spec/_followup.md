# 프론트엔드 후속 결정 · 기술부채 (단일 허브)

> 이 문서는 프론트엔드 부채·후속 결정의 **단일 추적 허브**다. 출처는 둘이다.
>
> - **(A) Codex adversarial-review** — 베이스라인 PR(commit `94d58af`..`95754c5`) 직전 7개 설계 결정을 적대적으로 검증한 결과.
> - **(B) 분석 로드맵(L0~L8)** — 프론트 전반을 레이어별로 훑으며 진단한 부채·연기결정. 이 분석 문서는 **git 에 추적되지 않아 곧 사라지므로**, 그 부채의 **근거(왜)를 이 문서 안에 자립적으로** 옮겨 적었다.
>
> B 항목 형식은 **근거 → 반영할 것 → 트리거(언제) → 출처(L#)** 다. A 와 겹치는 항목은 중복 서술 없이 역참조한다.
> 본문 항목 헤딩의 코드(`B5-2` 등)는 검색·링크용 안정 키다.
> **해소된 항목은 문서에서 제거한다** — 해소 경위는 git 히스토리 참조. 마지막 정리: 2026-06-23.

---

## 우선순위 인덱스

🔴 높음(보안·핵심가치) · 🟡 중간(기능 활성화 시 필수) · ⚪ 낮음(quick-win·연기)

| 우선 | 항목 | 출처 | 트리거(언제) |
|---|---|---|---|
| 🔴 | [B5-1 XSS 방어선](#b5-1-xss-방어선) | L5 | 외부콘텐츠·사용자 입력 렌더 화면 (lint ✅, sanitize·CSP 잔여) |
| 🔴 | [Item 4 모바일·웹 동거 분리](#item-4--모바일웹-동거-분리-homepage-외-후속-페이지-패턴) | A | 숨긴 레이아웃에 API 호출 들어갈 때 |
| 🟡 | [B3-1 feature-slice 전환](#b3-1-feature-slice-전환) | L3 | 구조 전환 ✅ (MR4) — 배럴·경계 lint 잔여 |
| 🟡 | [B7-1 zod 경계 검증](#b7-1-zod-경계-검증) | L7 | capture·home ✅ — 레시피 import 잔여 |
| 🟡 | [B7-2 3겹 변환 매퍼](#b7-2-3겹-변환-매퍼) | L7 | capture·home ✅ — 레시피 잔여 |
| 🟡 | [B4-2 shadow·ring raw rgba](#b4-2-shadowring-raw-rgba-미참조) | L4 | 다크/리브랜딩 도입 |
| 🟡 | [B4-4 다크 테마 자리만 예약](#b4-4-다크-테마-미구현) | L4 | 다크 도입 |
| 🟡 | [B8-3 aria-live 부재](#b8-3-aria-live-0-동적-알림-무고지) | L8 | 폼·로딩 화면 |
| 🟡 | [B1-4 전역 errorHandler 부재](#b1-4-전역-errorhandler-부재) | L1 | 모니터링 연동 |
| 🟡 | [B1-5 App.vue 전역 호스트 자리](#b1-5-appvue-전역-단일-호스트-자리) | L1 | 분석 스낵바 ✅ — 모달·ErrorBoundary 잔여 |
| ⚪ | [B2-2 scrollBehavior 미정의](#b2-2-scrollbehavior-미정의) | L2 | 정의 ✅ (레시피 흐름 PR) — 비동기 목록 스크롤 복원 잔여(KeepAlive) |
| ⚪ | [B2-3 화면 분류 기준](#b2-3-화면-51-route-vs-서브상태-분류-기준) | L2 | IA 확장 시 |
| ⚪ | [B4-1 usage-doc 부재](#b4-1-usage-doc-부재) | L4 | 신규 기여자 |
| ⚪ | [B4-3 emoji 아이콘 placeholder](#b4-3-emoji-아이콘-placeholder) | L4 | 아이콘셋 도입 |
| ⚪ | [B4-5 3차 토큰 승격 신호](#b4-5-3차-토큰-승격-신호) | L4 | 부위값 3회 반복 |
| ⚪ | [B4-6 Storybook 검토](#b4-6-storybook-임계-초과) | L4 | — |
| 🟡 | [D1-2 끼니 목록 대표 음식명 누락](#d1-2-끼니-목록-대표-음식명-누락) | — | BE 완료(food_names) · FE 배선 후속 |
| 🟡 | [C1 홈 통계·추천·인사이트 배선](#c1-홈-통계추천인사이트-배선) | 리뷰 | 지금 — BE 완료, FE는 mock/준비중 |
| 🟡 | [C2 MyHub 월간 대시보드](#c2-myhub-월간-대시보드-배선구현) | 리뷰 | 지금 — BE 완료, FE는 placeholder(신규 화면) |

---

## A. Codex adversarial-review (검증된 부채)

베이스라인 PR 직전 Codex adversarial-review 로 7개 설계 결정을 검증했다. 반영 완료분(Item 1·2·6·7 및 Item 3·5 의 기반 반영분)은 제거했다 — 잔여 3건만 남긴다. 후속 PR 작성자는 본 섹션을 진척 체크리스트로 사용한다.

### 후속 PR 대기 (Item 3 잔여 · Item 4 · Item 5 잔여)

#### Item 3 잔여 — atomic 계약 보강

- **Button** — `loading` 시 slot 텍스트 변경은 호출자 책임. `pill` boolean 은 radius 체계가 늘면 한계. 후속에서 `radius="pill"` 통합 검토.
- **Input** — `error` 상태에서 helper `<p>` 가 사라지면 `aria-describedby` 가 가리키는 id 가 DOM 에서 없어짐. 항상 helper 노드는 두고 `hidden` 으로 토글하거나 helper id 별도 관리.
- **Card** — `interactive` 단독 사용 시 `tabindex="0"` + `keydown` Enter/Space 핸들러 미구현. 강제로 `as="button"` 으로 좁히거나, 두 prop 의 의존을 type 으로 표현.
- **TabBar** — `role="tablist"` / `role="tab"` 은 실제 tabpanel·aria-controls·키보드 navigation 을 요구하는 ARIA tabs 패턴. 이 컴포넌트는 bottom navigation 이므로 `role="navigation"` 또는 평범한 `<nav>` 로 낮추고 `aria-current="page"` 사용.
- **출처**: https://www.w3.org/WAI/ARIA/apg/patterns/tabs/, https://www.w3.org/WAI/ARIA/apg/patterns/dialog-modal/

#### Item 4 — 모바일/웹 동거 분리 (HomePage 외 후속 페이지 패턴)

> **상태: 부분 해소(#9) — 헤더/크롬만.** 공유 `AppLayout`/`AppHeader`(이슈 #9)가 헤더·탭바·웹 상단 바를 셸 소유로 끌어올려, 페이지가 더는 헤더를 듀얼 트리로 안고 있지 않다. **그러나 page BODY 의 `md:hidden`(모바일) ↔ `hidden md:block`(웹) 동거 패턴은 Home/MyHub 본문에 그대로 남아 있다** — 아래 "깨질 지점"은 BODY 에 한해 유효(미해소).

- **깨질 지점**: 한 페이지 BODY 안에서 `md:hidden` / `hidden md:block` 으로 두 레이아웃을 동시 mount. mock 단계에선 무해하지만 후속 페이지가 layout subtree 에서 API 호출 컴포넌트를 넣는 순간 숨겨진 쪽도 lifecycle 정상 실행되어 fetch·event listener 중복. 모바일 전용 풀스크린 step 처럼 back-stack 분리가 필요한 화면은 CSS 분기로 표현 불가.
- **권장 fix**: route 는 공유하되 `HomeMobile.vue` / `HomeDesktop.vue` 로 분리, viewport composable 로 한쪽만 `v-if` mount + dynamic import 로 chunk 분리. 모바일 전용 back-stack 이 필요한 페이지에 한해 child route 추가.
- **출처**: https://vuejs.org/guide/essentials/conditional.html#v-if-vs-v-show, https://router.vuejs.org/guide/essentials/named-views

#### Item 5 잔여 — BottomSheet dialog 완성

베이스라인 PR 은 lifecycle 결함만 봉합. 다음은 후속.

- focus trap, initial focus(첫 focusable 요소), return focus(닫을 때 트리거 요소로) 미구현
- visible close button(`aria-label="닫기"`) 없음 — backdrop·ESC 만으로 접근성 부족
- `Teleport to="body"` → 정적 `<div id="overlays"></div>` 로 변경(SSR/stacking 안정)
- **이슈 #3 추가 소비처**: `capture/components/FoodAddSheet.vue` 가 BottomSheet 의 두 번째 소비처가 됨. 동일 부채 상속(focus trap·return focus·visible 닫기 미구현).
- **출처**: https://www.w3.org/WAI/ARIA/apg/patterns/dialog-modal/

#### 알려진 한계 — #9 셸 범위 밖 (그대로 둠)

이슈 #9(공유 `AppLayout`/`AppHeader`)는 크롬만 통합했고, 다음 동선/버튼은 **의도적으로 비활성 placeholder** 로 남겼다(에픽 #10 범위).

- **MyHub `⚙` 설정 버튼** + **웹 헤더 placeholder 버튼**(검색 pill·`레시피 영상`·`스토리 만들기`) — 비기능 placeholder. 에픽 #10 에서 활성화.

---

## B. 분석 로드맵 파생 부채 (L1~L8)

레이어별 그룹. 각 항목은 **근거 → 반영할 것 → 트리거 → 출처** 순. ★ 표시는 A 섹션과 겹쳐 역참조만 둔 항목.

### L1 — 부트스트랩

#### B1-4 전역 errorHandler 부재

- **근거**: `app.config.errorHandler` 가 없어 렌더/라이프사이클 에러가 콘솔로만 새고, 모니터링 도구로 수집되지 않는다.
- **반영할 것**: `app.config.errorHandler` 추가, 모니터링(Sentry 등) 연동 지점으로 사용.
- **트리거**: 모니터링 연동 시.
- **출처**: L1.

#### B1-5 App.vue 전역 단일 호스트 자리

> **상태: 부분 해소** — 첫 전역 단일 호스트로 `GlobalAnalysisSnackbar`(capture3 분석 스낵바)를 `App.vue` 직속에 배치(패턴 확립). **잔여 = 모달 호스트·ErrorBoundary·전역 키 리스너.**

- **근거**: `App.vue` 가 `RouterView` 단독이라 전역 단일 인스턴스 UI(토스트 컨테이너·모달 호스트·ErrorBoundary·전역 키 리스너)를 둘 곳이 없다. 이 자리가 없으면 라우트마다 중복하거나 `layouts/`(현재 빈 골격)가 떠맡게 된다.
- **반영할 것**: "전 화면 공통 + 단일 인스턴스"인 것만 App.vue 직속(토스트·모달 호스트). "화면군별로 다른" 셸은 `layouts/`·라우트 `meta` 로 분기. 페이지 전환/탭 보존이 필요하면 `<RouterView v-slot>` 슬롯에 `<Transition>`/`<KeepAlive>` 삽입.
- **트리거**: 첫 토스트/모달이 필요한 시점.
- **출처**: L1.

### L2 — 라우팅

#### B2-2 scrollBehavior 미정의

> **상태: 부분 해소 (레시피 흐름 PR, 2026-06-12)** — `scrollBehavior`(뒤로가기 `savedPosition`, 신규 진입 top) 정의 완료. FeedPage 는 window 스크롤 레이아웃으로 설계(내부 `overflow-y-auto` 컨테이너면 savedPosition 이 무력화됨).

- **근거(잔여)**: feed 처럼 마운트 시 목록을 재조회하는 화면은 savedPosition 적용 시점에 페이지 높이가 부족해 브라우저가 0으로 클램프 — 실 E2E 에서 스크롤 미복원 확인. 필터·검색어 등 상태 복원은 라우트 query 로 해결됨.
- **반영할 것**: `<RouterView v-slot>` + `<KeepAlive>`(B1-5 참조)로 feed 인스턴스를 보존하거나, scrollBehavior 에서 데이터 로드 완료를 기다리는 Promise 반환.
- **트리거**: feed 스크롤 복원 UX 불만 제기 시.
- **출처**: L2.

#### B2-3 화면 51 route vs 서브상태 분류 기준

- **근거**: 체크리스트 51화면을 그대로 라우트화하면 모달·시트까지 URL·history 를 가져 오염되고, 딥링크로 떠도는 무맥락 오버레이가 생긴다. "화면" ≠ "라우트".
- **반영할 것**: 기준을 의사결정 가이드로 고정 — "직접 링크·새로고침 복원·뒤로가기 닫기가 의미 있나?" yes→라우트(own URL), no(부모 위 전이)→비라우트(모달/시트/스텝/탭 = query param·로컬상태·`<dialog>`). 스텝 플로우(기록·가입·가져오기)는 양다리이므로 화면별로 명시 결정.
- **트리거**: IA 확장(카테고리 PR) 시 각 화면 라우팅 결정 기준으로 사용.
- **출처**: L2.

### L3 — 디렉토리

#### B3-1 feature-slice 전환

> **상태: ✅ 구조 전환 완료 (MR4, 2026-06-11)** — `pages/<domain>/`·`stores/`·`services/`·`composables/`·`types/` 를 `features/{auth,me,onboard,home,capture}/{pages,store,api,composables}` + `shared/{design-system,services,composables,types}` 로 이동(동작 변경 0, rename 36건). 잔여는 아래 배럴 경계 강제뿐.

- **근거(잔여)**: `index.ts` 배럴 없이 deep import 를 쓰므로 도메인 경계가 물리적으로 강제되지 않는다. 배럴을 MR4 에서 의도적으로 보류한 이유 — `shared/services/http.ts` ↔ auth store 순환을 !25 가 lazy dynamic import 로 차단해 뒀는데, pages 까지 재수출하는 배럴을 그 자리에 끼우면 순환이 재유발될 수 있다.
- **반영할 것**: `features/<domain>/index.ts` 배럴(단, pages 제외·store/api 만 수출 등 순환 검토 필수) + deep import 금지 lint(`no-restricted-imports` 류).
- **트리거**: 도메인 간 교차 import 가 늘어 경계 위반이 관측될 때.
- **출처**: L3.

### L4 — 디자인 시스템

#### B4-1 usage-doc 부재

- **근거**: primer 가 자기 요건으로 든 "사용법 문서"가 없다. atomic 6종인데 사용법이 구전으로만 전해져 신규 기여자가 footgun(아래 [B4-3] 등)을 밟기 쉽다.
- **반영할 것**: 컴포넌트별 usage 문서(또는 [B4-6 Storybook](#b4-6-storybook-임계-초과)). 최소한 토큰 참조 규약(2차만·`color:/length:` prefix·`--space-*`)을 한 문서에 명시.
- **트리거**: 신규 기여자 합류·컴포넌트 3종↑ 추가 시.
- **출처**: L4.

#### B4-2 shadow·ring raw rgba 미참조

- **근거**: `--shadow-*` 4종과 `--ring-brand` 가 1차 색을 `var()` 로 참조하지 않고 raw rgba 로 재기입(예: `--shadow-brand` 의 `rgba(121,193,47)` = brand-500; `--ring-accent` 는 `var(--color-accent-300)` 참조로 이미 해소). 1차 색을 바꿔도 그림자/링은 안 따라오는 미세 일관성 결함 — 다크/리브랜딩 때 표면화.
- **반영할 것**: shadow/ring 의 색 부분을 `color-mix()` 나 `var()` 합성으로 1차 참조화.
- **트리거**: 다크 테마/리브랜딩 도입 시.
- **출처**: L4.

#### B4-3 emoji 아이콘 placeholder

- **근거**: TabBar 가 emoji(🏠📖✨👤)를, Fab 이 전각 '＋' 문자를 아이콘 placeholder 로 쓴다(주석에 교체 예정 명시). 시각·접근성·일관성 모두 임시.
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

- **근거**: 토큰을 localStorage(pinia-persist)에 두므로, XSS 로 우리 페이지 안에서 악성 JS 가 실행되면 그 토큰을 읽어 외부로 빼돌려 **계정 탈취**가 가능하다. 가장 큰 위험 지점은 **레시피 import**(유튜브/인스타 외부 콘텐츠)·사용자 입력(닉네임·메모·댓글)·URL 파라미터. Vue `{{ }}` 가 기본 이스케이프로 대부분 막지만, `v-html`/직접 DOM 삽입이 그 방어를 끄는 스위치다.
- **반영할 것** (겹쳐 막음): ① `{{ }}` 기본값 유지 ② ~~`v-html` 금지/최소화를 `vue/no-v-html` lint 로 강제~~ ✅ ③ 꼭 HTML 렌더가 필요하면 DOMPurify 로 sanitize ④ CSP 헤더(허가 안 된 스크립트 실행·토큰 외부 전송 차단) ⑤ 토큰 단명 + refresh 회전(유출 시 피해 축소). [B7-1 zod 경계 검증](#b7-1-zod-경계-검증)이 이 방어선의 타입 측 짝.
- **트리거**: sanitize/CSP 는 외부 콘텐츠·사용자 입력을 화면에 렌더하는 화면(레시피 import 등) 구현 시.
- **출처**: L5.

### L6 — 도메인 기능 흐름

> ★ `md:hidden`/`hidden md:grid` 동시 mount 플랫폼 분기 → [A Item 4](#item-4--모바일웹-동거-분리-homepage-외-후속-페이지-패턴). 보강: 레이아웃만 다른 화면은 현 md 토글 유지, **동작이 갈리는 화면**(capture STEP2 앱 갤러리 등)은 `useMediaQuery`+`<component :is>` 나 라우트 meta 로 컴포넌트 자체를 분기.

### L7 — 데이터 계약

#### B7-1 zod 경계 검증

> **상태: 부분 해소** — capture·home 경계에 zod 도입. capture(`features/capture/{types,api}.ts`)는 `z.infer` 타입 추론·`.parse`는 `api.ts` 한 곳, `SCHEMA_MISMATCH`→`ApiError` 정규화. home(`features/home/api.ts`)도 `parseOrThrow(MealListResponseSchema)`로 `GET /meals` 목록 경계를 검증한다. `zod`(full) 채택. **잔여 = 레시피 import·`/recommendations/keywords`(AI 응답) 등 다른 신뢰 못 할 경계.**

- **근거**: TypeScript 타입은 빌드 시 지워져 실제 응답을 런타임에 검사하지 않는다. `API.md` 는 "자주 바뀜"이라 명시된 문서라, 명세가 바뀌거나 외부 데이터가 깨지면 잘못된 값이 타입의 거짓 안심을 업고 흘러 화면 깊은 곳에서 터진다. OpenAPI codegen 은 백엔드 Swagger 가 정확·안정해야 하는데 controller·DTO 미구현이라 현재 소스가 없다.
- **반영할 것**: zod 스키마를 `features/<domain>/types.ts` 에 두고(`type X = z.infer<typeof Schema>` 로 타입 자동 추론 → 중복 `interface` 선언 해소), `.parse` 는 **도메인 경계 `api.ts` 한 곳**에서 호출. **신뢰 못 할 경계에만**(레시피 import·AI 응답·잦은 변경) — 내부 신뢰 데이터·hot path 엔 생략. `optional/nullable/nullish/default` 를 백엔드 실제 "없음" 규약(undefined/null/""/[])에 맞춰 정확히 선택. 모바일 우선이라 zod4(`zod/mini`) vs valibot 번들 저울질. [B5-1 XSS](#b5-1-xss-방어선)의 타입 측 짝.
- **트리거**: 신뢰 못 할 경계의 첫 http 소비자(capture AI 응답·레시피 import — 즉 capture/home 첫 소비자) 시점. 현 소비자(auth·me)는 내부 신뢰 경계라 자체 기준("신뢰 못 할 경계에만")에 따라 의도적 생략.
- **출처**: L7.

#### B7-2 3겹 변환 매퍼

> **상태: 부분 해소** — capture `api.ts`의 `toMeal(dto)`가 3겹(① 평면 `carb_g`→중첩 `nutrition`, ② `slot` enum→한글, ③ `eaten_at` ISO→`HH:MM`)을 한 함수에서 변환. home(`features/home/api.ts`)은 `toMealFromListItem`이 빈 `items`를 합성해 `toMeal`에 위임(목록 뷰 재사용). 전역 camelize 미도입 유지. **잔여 = 레시피 등 다른 도메인 매퍼.**

- **근거**: 프론트 표현형과 백엔드 명세가 **세 축에서 동시에** 어긋난다 — ① 형태(중첩 `macros[]` ↔ 평면 `carb_g`), ② 의미(enum `breakfast` ↔ 한글 `'아침'`), ③ 표현(ISO8601 `eaten_at` ↔ `HH:MM`). 전역 응답 인터셉터 camelize 는 ①(평면→중첩)·②(의미)·③(날짜)를 못 풀고 키 이름만 바꿀 뿐이며, 의도 안 한 전역 변환은 디버깅을 흐린다.
- **반영할 것**: 변환을 **도메인 api 모듈 한 곳**(`features/<domain>/api.ts` 의 `toMeal(dto)` 같은 매퍼)에서 명시적으로. 3겹을 한 함수가 책임지면 테스트도 그 함수에 집중(테스트 ROI 최고). `useHome`/`HomePage` 는 무수정. 전역 camelize 금지.
- **트리거**: capture/home 첫 http 소비자 시점([B7-1](#b7-1-zod-경계-검증)과 한 묶음).
- **출처**: L7.

### L8 — 구현 디테일 · 품질

#### B8-3 aria-live 0 동적 알림 무고지

- **근거**: 입력 경계(Input `useId` 라벨·Button `aria-busy`)는 견고하나, 전 페이지에 `aria-live` 가 0이라 폼 에러·로딩 결과가 스크린리더에 고지되지 않는다(a11y 갭은 동적·오버레이 영역에 몰림).
- **반영할 것**: 폼 에러/제출 결과/로딩을 `aria-live="polite"` 영역으로 고지. 함께 — TabBar `<nav>`+`aria-current` 격하, BottomSheet focus trap·return focus·`inert` 배경, Card interactive `tabindex`+keydown, Input helper 노드 항상 두고 `hidden` 토글(`aria-describedby` 타깃 유지).
- **트리거**: 폼·로딩 화면 본격 구현 시. (개별 컴포넌트 항목은 [A Item 3 잔여](#item-3-잔여--atomic-계약-보강)·[Item 5 잔여](#item-5-잔여--bottomsheet-dialog-완성)와 중복 — 거기 우선.)
- **출처**: L8.

---

## D1-2 끼니 목록 대표 음식명 누락

> **상태: ✅ 백엔드 완료 · FE 배선 후속** — BE 이슈 #11 해소. `GET /meals?date=` 응답 각 항목에
> `food_names: string[]`(삽입순 음식명, 없으면 `[]`)가 추가됨(`MealSummaryResponse.foodNames`,
> `docs/API.md` §3). **FE는 아직 미배선** — 목록 스키마가 `food_names`를 받지도 카드에 표시하지도 않는다.

**근거:** 과거 `MealSummaryResponse`는 `slot`·`slot_label`·`photo_url`·영양 총량만 반환하고 음식명이
없어, 홈 타임라인에서 "점심에 뭘 먹었는지"를 보여주려면 끼니마다 `GET /meals/{id}` 상세를 추가 호출하는
N+1 구조였다. 이제 목록 응답이 `food_names`를 직접 제공해 N+1 없이 해결 가능하다.

**현재 FE 상태(미배선):** `home/api.ts`의 `MealListItemDtoSchema = MealDetailDtoSchema.omit({ items: true })`는
`food_names`를 포함하지 않고(주석도 "음식명 미제공 #11"로 stale), 타임라인 카드는 사진 썸네일 + 끼니 라벨 +
상세 이동(`/meals/:id`)으로만 식별을 보완한다.

**반영할 것:** `MealListItemDtoSchema`에 `food_names: z.array(z.string()).default([])` 추가 + `Meal`
(또는 home 전용 타입) 확장 + 타임라인 카드에 대표 음식명 렌더. 저위험 quick-win(단독 PR 가능).
아래 **C 섹션 C3**에서 배선 대기 항목으로 함께 추적.

**트리거:** 지금(백엔드 완료) — 차기 home 배선 PR.

---

## C. 백엔드 구현 완료 · FE 배선 대기 (실 BE ↔ mock 격차)

> **출처: 2026-06-23 실 BE↔FE 격차 리뷰.** dev에서 MSW 런타임 worker 제거 후 FE가 실 백엔드와 직결되며,
> 문서에 "백엔드 미구현이라 mock"이라 적혀 있던 영역 다수가 **이미 백엔드 구현 완료**임이 확인됐다. 아래는
> BE는 됐는데 FE가 아직 mock/"준비중" 플레이스홀더인 격차다. **배선 코드는 본 PR 범위 밖**(사용자 결정:
> 검토·정합·제안만) — 후속 트리거로만 등록한다. 형식은 B 섹션과 동일: **근거 → 반영할 것 → 트리거 → 출처**.

### 배선 대기 (BE 완료 · FE mock/준비중)

#### C1 홈 통계·추천·인사이트 배선

- **근거**: `features/home/composables/useHome.ts`의 `recent`·`dinnerSuggestion`·주간 추세는 mock 상수
  (`MOCK_RECENT`·`MOCK_DINNER_SUGGESTION*`)와 "준비중" 배지로 채워져 있고 http 호출이 없다. 그러나 백엔드는
  `GET /summaries/weekly`(주간 합계 + 일별 `days[]`), `GET /recommendations`(부족 매크로 기반 추천),
  `GET /insights`(→`{ daily, weekly, monthly, generated_at }`)를 모두 구현 완료(`StatisticsController`·
  `RecommendationController`·`NutritionInsightController`, `docs/API.md` §4·6).
- **반영할 것**: `features/home/api.ts`에 `getWeeklySummary`(zod 경계 — [B7-1](#b7-1-zod-경계-검증) 트리거)·
  `getInsight` 추가 → 최근 7일·주간 추세는 `/summaries/weekly`의 `days[]`로, 저녁 추천은 `/recommendations`로,
  AI 한 줄 인사이트는 `/insights.daily|weekly`로 치환. `MOCK_*` 상수·"준비중" 배지·`PENDING_AREAS` 정리.
- **트리거**: 지금(백엔드 실재) — 차기 home 배선 PR.
- **출처**: 본 리뷰.

#### C2 MyHub 월간 대시보드 배선/구현

- **근거**: `features/me/pages/MyHubPage.vue`는 `pendingSections` 4종(평균 카드·6개월 추이·Top5·식사 시간대)
  + 월 네비게이션 `disabled` + "Coming Soon"의 **정적 placeholder**다(http 호출·실데이터 0). 백엔드는
  `GET /summaries/monthly`(합계·일평균·`calendar[]`·`six_month_trend[]`·`balance_score`),
  `GET /stats/top-foods`(Top5), `GET /stats/meal-times`(끼니별 평균 시각), `GET /insights`의 `monthly` 모두
  구현 완료(`StatisticsController`·`StatisticsStatsController`, `docs/API.md` §4).
- **반영할 것**: statistics api 모듈(`getMonthlySummary`·`getTopFoods`·`getMealTimes`·`getInsight`) + 월 네비/
  평균 카드/6개월 추이/Top5/식사 시간대/AI 월간 인사이트 실데이터 렌더. **placeholder 교체가 아니라 사실상
  신규 화면 구현** → home 배선과 분리한 별도 이슈 권장.
- **트리거**: 지금(백엔드 실재) — 마이 월간 통계 PR.
- **출처**: 본 리뷰.

#### C3 홈 끼니 카드 음식명(food_names) — BE 완료

- = [D1-2](#d1-2-끼니-목록-대표-음식명-누락). `GET /meals?date=`가 `food_names: string[]` 반환(BE 완료). FE는
  `MealListItemDtoSchema`에 필드 추가 + 타임라인 카드 렌더만 하면 됨(저위험 quick-win, 단독 PR 가능).
- **트리거**: 지금 — D1-2 참조.

#### C4 마이페이지 목록·집계 배선 (mypage-content-api 머지로 신규 가용)

- **근거**: develop `feat/jeonggyun/mypage-content-api` 머지(ffd5e5a)로 `GET /me/recipes`(내 영상, **live만**·최신순·커서·`MyRecipeListController`),
  `GET /me/photos`(내 사진, done+사진 끼니·presigned URL·`MyPhotoController`), `GET /me/summary`(허브 집계 `{photos,videos,saved,stories}`·`MySummaryController`)가
  실 BE로 추가됐다(`docs/API.md` §2·8). 그러나 FE `me/api.ts`의 `getMyRecipes`는 여전히 "BE 미구현 → MSW 모킹" 주석으로 MSW에 의존(주석 stale).
- **반영할 것**: `/me/recipes` MSW 의존 제거 + 실 BE 배선. **⚠️ 의미 갭**: 실 BE는 **live만** 반환하나 FE `MyVideosPage`는 processing·review·failed status 배지를 노출 —
  처리중·실패분은 import status 폴링(§8)으로 분리 관리하는 BE 설계와 정합 필요(목록=live, 진행분=폴링). `/me/photos`는 "내 사진"(체크리스트 _planned_) 화면 신규 구현 시,
  `/me/summary`는 MyHub 사이드바 집계(`createMySidebarStats`) 배선 시 소비.
- **트리거**: 지금(BE 실재) — 마이 영상/사진/허브 배선 PR.
- **출처**: 본 리뷰(develop ffd5e5a 시점).

> **배선 시 횡단 고려**: ① `/insights`는 home·MyHub 양쪽이 동일 응답(daily/weekly/monthly 한 번에)을 소비 —
> 공유 composable/캐시로 중복 호출 회피. ② 신규 http 경계(`/summaries`·`/insights`·`/recommendations/keywords`)는
> [B7-1](#b7-1-zod-경계-검증) 트리거 발화 — zod 스키마로 검증(특히 keywords=AI=신뢰 못 할 경계).

### BE 진짜 미구현 — MSW 유지 (배선 불가)

다음 엔드포인트만 백엔드 컨트롤러가 **실재하지 않아** FE가 MSW로 모킹 중이다(배선 불가, 실 BE 선행 필요). 과거 같은 분류였던 `/me/recipes`는 develop 머지로 실재화 → 위 C4.

- **`POST /auth/password/change`** (이슈 #15): 백엔드 컨트롤러 없음·`docs/API.md` 미기재. FE는 `422 + { code }`
  계약(`INVALID_PASSWORD`/`INVALID_NEW_PASSWORD`)으로 MSW 모킹(`PasswordSettingsPage.vue` 소비). → BE 구현 이슈 제안.

### BE 부분구현 — 필드/파라미터 갭

- **`/recommendations/keywords` `balance` 미반환**: 실 응답은 `{ keywords, insight, generated_at }`뿐(`balance` 없음).
  FE는 프로토타입 정합용 mock `balance`를 DEV 404 fallback으로만 쓰고, 실응답엔 `v-if="balance.length"`로 graceful
  숨김(`recommend/api.ts`·`RecommendPage.vue`). **결정 필요**: balance를 `/summaries/weekly`의 매크로
  `actual_pct/target_pct`에서 FE 파생할지, BE가 keywords 응답에 추가할지.
- **`/recommendations` `sort` 미지원**: FE는 `sort`를 쿼리로 보내지만(`recommend/api.ts`) 컨트롤러가 받지 않아 무시됨.
  UI에 sort 노출 시 무효 동작 — UI 정합 검토 또는 BE 파라미터 추가.

### ⚠️ MSW 테스트 하네스 드리프트 (배선 시 정렬)

vitest MSW(`src/mocks/handlers.ts`)가 **실 BE와 다른 계약**을 모킹하는 곳이 있어, 테스트가 green이어도 실서버와 어긋난다.
배선 PR에서 MSW를 실 계약으로 정렬할 것:

- `GET /recommendations/keywords` 핸들러가 `balance`를 반환(실 BE 미반환) → 테스트가 거짓 계약 통과.
- `GET /recommendations` 핸들러가 `sort` 파라미터를 수용(실 BE 무시).
- `POST /auth/password/change`는 실 BE 미구현이므로 MSW 유지가 정상. `GET /me/recipes`는 실 BE 실재화(live만)됐으니 MSW를 live-only 계약에 맞추거나 배선으로 대체(C4).

---

## 읽는 순서 (후속 작성자용)

1. **우선순위 인덱스** — 지금 손댈 것(🔴) vs 트리거 대기(🟡⚪) 한눈 파악.
2. 손대는 기능의 트리거가 걸린 항목을 인덱스에서 찾아 본문(A/B)으로 점프.
3. 다수 트리거가 **"capture/home 첫 http 소비자(신뢰 못 할 경계)"** 로 수렴 — 그 시점엔 [B7-1](#b7-1-zod-경계-검증)·[B7-2](#b7-2-3겹-변환-매퍼)를 한 묶음으로 처리.
4. **백엔드 구현 완료인데 FE가 mock/"준비중"인 영역**은 [C. 백엔드 구현 완료 · FE 배선 대기](#c-백엔드-구현-완료--fe-배선-대기-실-be--mock-격차)에 모았다 — home·MyHub 배선 PR 전 필독.
