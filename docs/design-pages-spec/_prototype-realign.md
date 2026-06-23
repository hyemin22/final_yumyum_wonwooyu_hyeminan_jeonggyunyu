# 프로토타입(f5-standalone) 재분석 · UI 정합성

기반: 갱신된 `docs/prototype/f5-standalone.html` 를 **브라우저로 렌더링**해 추출한 런타임 레지스트리(Step 1·2,
2026-06-21). 화면 인벤토리 권위: [`../prototype/structure/_routes.json`](../prototype/structure/_routes.json)(52화면).
캡처 ground truth: [`captures/`](captures/) · 구조 추출: [`../prototype/extract-structure.mjs`](../prototype/extract-structure.mjs) ·
재생성: [`../prototype/capture-screens.mjs`](../prototype/capture-screens.mjs). 화면별 진행 체크리스트:
[`_structure-rebuild-plan.md §6.2`](_structure-rebuild-plan.md).

## 0. 왜 다시 분석했나

- `f5-standalone.html` 은 24MB짜리 **런타임 SPA**(`<PrototypeApp>` + `<script>` 다수, 정적 DOM 은 `#root` 한 칸뿐).
  **정적 텍스트 grep 으로는 화면을 읽을 수 없다** — 반드시 렌더링해야 한다.
- 이 브랜치(`feat/yuwon/design-update-f5`)에선 구 파생 문서(구 `_prototype-realign.md`·per-page spec·captures)가
  **삭제**됐다(develop 히스토리에 보존 — 참조 베이스). 갱신된 html 을 렌더해 추출한 **새 `window.ROUTES` 가 인벤토리 권위**이며,
  마크다운 표가 아니라 `structure/_routes.json` 덤프가 ground truth 다(화면 수 하드코딩 금지).
- 사용자가 지적한 불일치("헤더가 모든 페이지에서 고정 안 됨" 등)는 *문서 vs 프로토타입* 이 아니라
  **구현된 UI vs 프로토타입** 의 문제다. 프로토타입 화면을 캡처해 ground truth 로 고정하고, 현재 구현과의 mismatch 를 §5 에 정리했다.

## 1. 프로토타입은 어떻게 동작하나 (검증된 사실)

브라우저 콘솔/DOM 으로 확인한 런타임 구조:

- `window.ROUTES` — **화면 레지스트리(52개)**. 각 항목 `{ id, group, label, app, web, to }`. Step 2 추출이 이를
  `structure/_routes.json` 으로 덤프한다(구 51 → 신 52, `searchResults` 신규 — §2 diff).
  - `app` = 앱(모바일) 컴포넌트명, `web` = 웹 컴포넌트명(**`null` 이면 앱 전용 화면**), `to` = "다음 화면" 전이 목록.
- `window.__navTo(id)` — 해당 화면으로 전환(내부적으로 `setRouteId(id)`).
- 화면 레이아웃 3컬럼: **좌측 라우트 점프 nav** · **중앙 스테이지(앱 프레임 위 / 웹 프레임 아래로 세로 배치)** ·
  **우측 "다음 화면으로 이동" 컨트롤**(= `ROUTES.to` 의 시각화).
- 중앙 스테이지에서 실제 화면은 **"📱 APP" / "🖥 WEB" 캡션의 다음 형제 요소**다(앱 390×844, 웹 844×788 device frame).
  이 요소만 클립 캡처하면 쇼케이스 크롬을 배제한 순수 앱/웹 화면을 얻는다. `tagFrames()` 가 `[data-cap=app/web]` 로 태깅하며,
  `ROUTES[cap]==null`(앱 전용 화면의 web placeholder)은 마스킹해 `frames.web` 을 만들지 않는다.
- `window.__resources` — 임베드 이미지 리소스 사전(예: `fabCamera`). 화면 레지스트리가 아니다.

> **기존 spec 진입 안내 검증**: `design-pages-spec/*.md` 의 "콘솔에서 `window.__navTo('<route.id>')` 실행" 안내는
> 런타임에서 **정상 동작함을 확인**했다(정적 grep 으로 안 보였을 뿐 — 번들이 런타임에 전역을 생성). 문서 드리프트 아님.

## 2. 화면 인벤토리 (window.ROUTES = 52, 권위 = `structure/_routes.json`)

`web` 칸 `—` = 앱 전용(📱, `web:null`). `app`/`web` 은 프로토타입 컴포넌트명(Step 4 참조 베이스).

**FE/BE 상태 범례** (판정 = 코드베이스 인덱스 조사, §6.1):
`FE` — `✅` 페이지 구현(러닝 앱에 존재) · `◐` 부분/셸/모킹전용 · `☐` 미구현.
`BE` — `✅` 엔드포인트 구현 · `◐` 부분 · `☐` 미구현(또는 명세만) · `—` 백엔드 의존 없음(내비/정적).
`반영` — `실동작`(FE✅ ∧ BE✅/—, 실 BE 호출) · `모킹`(그 외) · `—`(신규·미평가). 근거 주석은 §2.2.

### Auth · 진입 (8)
| id | 라벨 | app | web | FE | BE | 반영 |
|---|---|---|---|---|---|---|
| `auth` | 진입 (시작 화면) | AuthV2 | WebV5 | ✅ | ✅ | 실동작 |
| `authLogin` | 이메일 로그인 | AuthV1 | WebV5 | ◐ | ✅ | 모킹 |
| `authForgot1` | └ 비밀번호 찾기 (이메일) | AuthForgotV1 | WebAuthForgotV1 | ✅ | ☐ | 모킹 |
| `authForgot2` | └ 비밀번호 재설정 | AuthForgotV2 | WebAuthResetV1 | ✅ | ☐ | 모킹 |
| `authSignup` | 이메일 가입 STEP1 | AuthV3 | WebSignupStep1V1 | ✅ | ✅ | 실동작 |
| `onboard` | 개인정보 STEP1 (닉네임) | Onboard1 | WebOnboardV1 | ✅ | ✅ | 실동작 |
| `onboard2` | └ 앱 STEP 2 (신체정보) | Onboard2 | — | ✅ | ✅ | 실동작 |
| `onboard3` | └ 앱 STEP 3 (목표) | Onboard3 | — | ✅ | ✅ | 실동작 |

### Main (10)
| id | 라벨 | app | web | FE | BE | 반영 |
|---|---|---|---|---|---|---|
| `home` | 홈 · 대시보드 (F5) | AppF5 | WebF5 | ✅ | ✅ | 실동작 |
| `fabPicker` | └ FAB 탭 시 선택 시트 | FabPickerV1 | — | ◐ | — | 모킹 |
| `feed` | 레시피 | FeedV1 | WebV2 | ✅ | ✅ | 실동작 |
| `feedSearch` | └ 검색 (앱+웹) | FeedSearchV1 | WebSearchV1 | ✅ | ✅ | 실동작 |
| `searchResults` | └ 검색 결과 (목록) | FeedSearchV3 | WebSearchResultsV1 | ◐ | ✅ | — |
| `recommend` | 요리 추천 | RecommendV1 | WebV6 | ☐ | ☐ | 모킹 |
| `detail` | 영상/레시피 상세 | DetailV1 | WebV3 | ✅ | ✅ | 실동작 |
| `detailChapter` | └ 따라 만들기 탭 | DetailChapterV1 | WebDetailChapter | ✅ | ✅ | 실동작 |
| `detailNutrition` | └ 영양 탭 | DetailNutritionV1 | WebDetailNutrition | ✅ | ✅ | 실동작 |
| `chatbot` | └ 츄츄츄 챗봇 | ChatbotV1 | ChatbotWebV1 | ✅ | ✅ | 실동작 |

### 기록 플로우 (6)
| id | 라벨 | app | web | FE | BE | 반영 |
|---|---|---|---|---|---|---|
| `capture1` | STEP 1 식사+사진(1장) | CaptureV1 | CaptureWebV1 | ✅ | ✅ | 실동작 |
| `capture2` | STEP 2 갤러리 (앱·1장) | CaptureV2 | — | ◐ | — | 모킹 |
| `capture3` | STEP 3 하단 스낵바 | CaptureV3 | CaptureWebV2 | ✅ | ✅ | 실동작 |
| `photoAnalysis` | 사진 분석 결과 | PhotoAnalysisV1 | PhotoAnalysisWebV1 | ✅ | ✅ | 실동작 |
| `photoAnalysisEdit` | └ 분석 결과 수정 | PhotoAnalysisEditV1 | PhotoAnalysisEditWebV1 | ◐ | ✅ | 모킹 |
| `foodAdd` | └└ 음식 추가 (검색) | FoodAddV1 | FoodAddWebV1 | ✅ | ✅ | 실동작 |

### 마이 (24)
| id | 라벨 | app | web | FE | BE | 반영 |
|---|---|---|---|---|---|---|
| `mypage` | 월간 통계 | MyV1 | WebV4 | ◐ | ✅ | 모킹 |
| `settings` | └ 설정 | SettingsV1 | WebSettingsV1 | ✅ | — | 실동작 |
| `setAccount` | └└ 설정 · 프로필 편집 | SettingsAccountV1 | WebSettingsAccount | ✅ | ◐ | 모킹 |
| `setPassword` | └└ 설정 · 비밀번호 변경 | SettingsPasswordV1 | WebSettingsPassword | ✅ | ☐ | 모킹 |
| `setLinked` | └└ 설정 · 연결된 계정 | SettingsLinkedV1 | WebSettingsLinked | ☐ | ☐ | 모킹 |
| `setGoal` | └└ 설정 · 목표 다시 설정 | SettingsGoalV1 | WebSettingsGoal | ✅ | ✅ | 실동작 |
| `setExport` | └└ 설정 · 데이터 내보내기 | SettingsExportV1 | WebSettingsExport | ☐ | ☐ | 모킹 |
| `setTerms` | └└ 설정 · 이용약관 | SettingsTermsV1 | WebSettingsTerms | ☐ | — | 모킹 |
| `setPrivacy` | └└ 설정 · 개인정보 처리방침 | SettingsPrivacyV1 | WebSettingsPrivacy | ☐ | — | 모킹 |
| `photos` | 내 사진 | PhotosV1 | WebV9 | ☐ | ☐ | 모킹 |
| `saved` | 저장한 레시피 | SavedV1 | WebV8 | ✅ | ✅ | 실동작 |
| `myVideos` | 내 영상 | MyVideosV1 | WebMyVideosV1 | ☐ | ☐ | 모킹 |
| `myVideoDetail` | └ 내 영상 상세 (레시피) | MyVideoDetailV1 | MyVideoDetailWebV1 | ◐ | ✅ | 모킹 |
| `myVideoDetailChapter` | └└ 내 영상 · 따라 만들기 | MyVideoDetailChapterV1 | MyVideoDetailWebChapter | ☐ | ✅ | 모킹 |
| `myVideoDetailNutrition` | └└ 내 영상 · 영양 | MyVideoDetailNutritionV1 | MyVideoDetailWebNutrition | ☐ | ✅ | 모킹 |
| `importVideo` | └ 영상 가져오기 (링크 입력) | UploadV1 | WebImportV1 | ☐ | ☐ | 모킹 |
| `importVideo2` | └ 영상 가져오기 (진행 중) | UploadV2 | WebImportV2 | ☐ | ☐ | 모킹 |
| `importVideo3` | └ 영상 가져오기 (등록 후 수정) | UploadV3 | WebImportV3 | ☐ | ◐ | 모킹 |
| `importEditNutrition` | └└ 칼로리·영양성분 편집 (풀스크린) | UploadV3CalEdit | — | ☐ | ✅ | 모킹 |
| `importEditIng` | └└ 재료 편집 (풀스크린) | UploadV3IngEdit | — | ☐ | ✅ | 모킹 |
| `importEditStep` | └└ 조리단계 편집 (풀스크린) | UploadV3StepEdit | — | ☐ | ✅ | 모킹 |
| `storyLib` | 스토리 라이브러리 | StoryLibV1 | WebV10 | ☐ | ✅ | 모킹 |
| `storyLibActions` | └ 스토리 꾹 누름 (액션 메뉴) | StoryLibV2 | — | ☐ | — | 모킹 |
| `shareSheet` | └ 공유 선택 (카톡/인스타) | ShareSheetV1 | ShareSheetWebV1 | ☐ | — | 모킹 |

### 스토리 (4)
| id | 라벨 | app | web | FE | BE | 반영 |
|---|---|---|---|---|---|---|
| `story` | 스토리 제작 (9:16) | StoryV1 | WebV7 | ☐ | ✅ | 모킹 |
| `storyShareSheet` | └ 공유 선택 팝업 (앱) | StoryV1ShareSheet | — | ☐ | — | 모킹 |
| `storyPick` | └ 앱 사진 선택 (최대3장) | StoryPhotoPickV1 | — | ☐ | ✅ | 모킹 |
| `storyDone` | └ 완성 스토리 확인 (저장됨) | StoryDoneV1 | WebStoryDoneV1 | ☐ | ✅ | 모킹 |

### 2.1 구↔신 변경 (diff)

비교 base = 구 realign §2(51화면, 2026-06-15) — `git show develop:docs/design-pages-spec/_prototype-realign.md`.
구 §2 ↔ 새 `structure/_routes.json` 를 행 단위로 대조한 결과:

- **추가 (1)**: `searchResults` — 검색 결과 목록 (Main · `FeedSearchV3` / `WebSearchResultsV1`).
  feed-search 흐름에 삽입돼 `feedSearch → searchResults → detail` 로 이어진다(구 `feedSearch.to` 에 `searchResults` 추가).
- **삭제**: 없음.
- **이름변경(컴포넌트)·그룹 이동·app/web 변경**: 없음 (51화면 전부 1:1 유지).
- **라벨**: 새 ROUTES 덤프 기준으로 소폭 정규화(예: 구 "월간 통계 (마이 허브)" → 신 "월간 통계", 구 "프로필 편집" →
  신 "설정 · 프로필 편집"). 구조 변경 아님 — 표기 통일.
- **전이(to)**: 구 §2 표가 `to` 를 싣지 않아 전수 비교는 범위 밖(화면별 전이 검증은 Step 4). 본 diff 는 위 `searchResults`
  삽입으로 생긴 신규 엣지(`feedSearch→searchResults`, `searchResults→{detail, feedSearch}`)만 명시한다.

### 2.2 FE/BE 상태 비고 (주요 근거)

코드 근거: FE = `frontend/src/router/index.ts` + `features/*/pages|components`, BE = `backend/.../*/controller` + `docs/API.md`.
이력 = [`_followup.md`](_followup.md).

- **`authLogin`** — `EmailLoginPage` 존재·BE `POST /auth/email/login` 존재이나, 로그인은 아직 mock(`setTimeout`)으로 미연결
  (`_followup` B6-3) → FE◐·반영 모킹. `authSignup`/`onboard*` 은 http 전환 완료 → 실동작.
- **`authForgot1/2`·`setPassword`** — 비밀번호 찾기/재설정/변경 BE 엔드포인트 없음(auth/profile 컨트롤러 미보유) → 모킹.
- **`searchResults`(신규)** — 전용 FE 라우트 미분리(`/feed/search` 결과 영역일 가능성). BE `GET /recipes/search` 존재.
  반영 판정은 Step 4 화면 작업에 위임(`—`).
- **`recommend`** — `/recommend` 라우트 미정의(콘솔 warning, `_followup`), `/recommendations` 컨트롤러 없음(API.md §6 명세만) → FE·BE 미구현.
- **`mypage`** — 이슈 #5 로 마이 허브 셸(`/me`) 구현, 월간 통계 본구현은 준비중(`/summaries` 일부) → FE◐·반영 모킹.
- **`capture1`/`capture3`/`photoAnalysis`/`foodAdd`** — capture 경계 zod 연동 완료(`_followup` B7-1). `capture3` 은
  전역 분석 스낵바(`App.vue` 직속, B1-5). 끼니 기록·분석·음식추가는 `/meals`·`/foods` 연동 → 실동작.
- **`myVideos`·`importVideo*`** — `/me/recipes`·`/my-recipes/import` 컨트롤러 없음(API.md §8 명세만) → 미구현. 단
  import-**편집** 대상(`/recipes/{id}/nutrition·ingredients·steps`)은 존재 → `importEdit*` 의 BE✅(FE 미구현이라 모킹).
- **`story*`** — 이미지 합성·공유는 전적으로 클라이언트 책임(API.md §10). BE 는 `photo-sources`·생성·조회만 제공.
  FE 스토리 화면 미구현 → 모킹.
- **`chatbot`** — 구 realign 미구현(☐)에서 신규 구현. FE(`ChatbotPage`)·BE(`/recipes/{id}/chat`, `/chat/sessions`) 존재.
  실연동(mock-vs-real) 최종 확인은 Step 4.

## 3. 앱 크롬 패턴 (캡처 기반, 검증)

- **모든 앱 화면 상단 헤더 고정.** 두 종류:
  - **탑레벨 탭 페이지**(`home`/`feed`/`recommend`/`mypage`): 좌측 타이틀 + 우측 액션(검색 등) + **하단 탭바**
    `홈 · 레시피 · [중앙 카메라 FAB] · 추천 · 마이`.
  - **푸시 페이지**(`detail`/`capture1`/`saved`/`feedSearch`): 백 버튼(`←`/`‹`) + 타이틀, 탭바 없음. `detail` 은 우하단 **츄츄츄 챗봇 FAB**.
- `auth`/`onboard` 는 헤더·탭바 없이 전체화면 폼(의도된 bare).
- **신규 `searchResults`** — 검색 헤더(태그 칩 `#…×` + 쿼리) + 정렬 토글(인기순/최신순) + 2열 결과 그리드, **하단 탭바 유지**(레시피 탭).

> 스폿 재검증(2026-06-21): `home-app`(타이틀+탭바)·`detail-app`(백+제목, 챗봇 FAB)·`searchResults-app`(검색 헤더+그리드+탭바) 캡처로 위 패턴 재확인.

## 4. 웹 크롬 패턴 (캡처 기반, 검증)

- **상단 헤더 바 고정**: 로고 `nyamnyam` + nav(`홈`/`레시피`/`추천`) + 중앙 검색 + 액션(`+ 끼니 기록`/`+ 레시피 영상`/
  `✨ 스토리 만들기`) + 우측 아바타. 거의 모든 web 화면 공통(하단 탭바 없음).
- **신규 `searchResults-web`** — 동일 공통 헤더 + 다열 결과 그리드("'<쿼리>' 검색 결과").

> 스폿 재검증(2026-06-21): `home-web`·`searchResults-web` 캡처로 고정 헤더 바 재확인.

## 5. 현재 UI ↔ 프로토타입 mismatch (구현된 페이지)

구조적·고신뢰 항목만(픽셀 단위 시각 차이는 캡처를 이용한 페이지별 QA 후속 — Step 4). 코드 근거는 `frontend/src`.

| # | 항목 | 프로토타입 | 현재 구현 | 영향 |
|---|---|---|---|---|
| 1 | **전역 헤더 고정** | 모든 앱/웹 화면 상단 헤더 고정 | ✅ 해소(#9): 공유 `AppLayout`/`AppHeader` 도입 — 라우트 `meta` 기반 크롬으로 상주 헤더 고정. 앱/웹 페이지 전부 마이그레이션, auth/onboard 만 bare 유지(인라인 제각각 헤더 제거) | ✅ |
| 2 | **하단 탭바 일관성** | 탑레벨 4탭 + 중앙 카메라 FAB, 항상 노출 | ✅ 해소(#9): 상주 `TabBar` 가 셸 소유로 `fixed bottom-0`(`z-tabbar`) 고정 — `meta.tab`(home/feed/mypage) 라우트에서 일관 노출 | ✅ |
| 3 | **웹 상단 헤더 고정** | 로고+nav+검색+액션+아바타 고정 바 | ✅ 해소(#9): 공유 `AppHeader` 웹 변형이 셸에서 고정 바를 단일 선언 — 페이지별 `grid-rows-[64px_1fr]` 재선언 제거 | ✅ |
| 4 | **마이 허브 진입** | 아바타 → 마이 허브(`mypage`) | ✅ 해소(#5): 마이 허브(`/me`) 구현 — 웹 헤더 우측 아바타·모바일 TabBar 마이 탭 진입(통계 본구현 준비중) | ✅ |

> 1·2·3 은 동일 근본 원인(**공유 레이아웃 부재**)이었고, 이슈 #9(전역 헤더/레이아웃)에서 함께 해소했다.
> 미구현·신규 화면(`searchResults`·`recommend`·import·story 등)의 화면별 mismatch·픽셀 QA 는 §2 캡처를 ground truth 로 **Step 4** 에서 평가한다(본 §5 는 구현된 페이지 기준).

## 6. 앱/웹 페이지 추출·반영 방법

> **구현 진입점 (Step 4 완료 후).** 화면을 구현할 땐 화면별 spec **[`design-pages-spec/<group>.md`](.)** 블록을 **1차 근거**로 삼는다 — 각 블록이 9불릿(app/web 컴포넌트·vue·route·transitions·behavior·QA) + **구조 요약(`../prototype/structure/<id>.json` 인용)** + **구현 매핑(가져갈 영역·`frontend/src` 경로·프로토타입 델타)**을 담는다. 그 spec이 직접 가리키는 ground truth 2종:
> - **`captures/<id>-{app,web}.png`** — 픽셀(레이아웃·여백·색) ground truth
> - **`../prototype/structure/<id>.json`** — DOM 아웃라인·셀렉터·인터랙티브(캡처로 안 보이는 마크업 구조)
>
> 즉 구현 참조 체인 = **spec md(진입점) → structure `<id>.json` + capture png(근거) → `_routes.json`의 `to`(라우팅)**. 그룹↔파일: auth·main·capture·my·story. 아래 1~3은 그 근거(캡처·구조)를 만든 추출·반영 절차다.

쇼케이스 래퍼(좌측 점프 nav + 우측 다음화면 컨트롤) 안에서 **순수 앱/웹 화면만** 뽑아 우리 페이지에 반영하는 절차(구 realign §6 승계):

1. **목록 확보**: `structure/_routes.json`(§2)이 단일 출처. `web` 유무로 앱전용/공통 구분, `to` 로 라우팅 흐름 파악.
2. **캡처**: `node docs/prototype/capture-screens.mjs` — 각 화면을 `__navTo` 로 순회, `📱 APP`/`🖥 WEB` 프레임만
   클립해 `captures/<id>-{app,web}.png` 생성(쇼케이스 크롬 자동 배제).
3. **반영**: 캡처를 해당 Vue 페이지 구현의 ground truth 로, `ROUTES.to` 를 라우터 네비게이션 근거로. 앱전용(web 없음) 화면은 모바일 분기에서만 구현.

### 6.1 FE/BE 작업 모드 반영 정책

화면을 실제 동작시킬지 모킹할지는 FE·BE 완성도로 결정한다(헌장 `_structure-rebuild-plan.md §3 Step 3`):

- **FE·BE 둘 다 완료(✅·✅)된 화면만 실동작** — 실 BE 호출을 유지한다(§2 `반영=실동작`).
- 그 외(**BE만 / FE만 / 둘 다 미완**)는 **모킹**으로 둔다(§2 `반영=모킹`).
- **백엔드 연결(모킹 화면을 실 BE 로 새로 wiring)은 이 작업 범위 외.** 모킹 화면은 모킹 상태로 유지한다.
- 판정 근거 = §2 FE/BE 컬럼(코드베이스 인덱스 조사 — FE: 라우터/페이지 실재, BE: 컨트롤러/엔드포인트 실재 + API.md 교차).
  화면별 실연동(mock-vs-real) 최종 확인은 Step 4 화면 작업에서 한다.

> **설계 권위 vs 반영 모드 구분(2026-06-23 재정렬).** 위 §6.1은 **반영 모드**("실동작 vs 모킹") 판정 정책이다 — 현 코드의 사실 상태 진술. **설계 권위** = F5 캡처(`captures/<id>-{app,web}.png`) + 구조(`structure/<id>.json`). 프로토타입 대비 델타는 "현 구현이 정답"이 아니라 **캡처에 맞춰야 할 정합 대상(구현 갭)**으로 읽는다(IMPROVE 9건 역행 금지 제외 — 그룹 스펙 `## 보존 목록` 참조). **이번 라운드(`docs/yuwon/spec-capture-realign`)는 문서만(코드 0줄)** — 화면별 정합 구현은 이슈 #41~#45 추적.

## 7. 관련 이슈

- **#9** ✅ — 전역 헤더 항상 고정(공유 `AppLayout`/`AppHeader` 도입, 라우트 `meta` 기반 크롬, 앱/웹 페이지 전부 마이그레이션, auth/onboard bare 유지). mismatch §5 #1·#2·#3 해소.
- **#10** — 프로토타입(f5-standalone) UI 정합성 정렬(에픽, 본 문서 §5 기반). #9·#5 를 하위로 포함.
- 관련 기존: **#5** 마이 허브 shell + `/me` 헤더·탭 네비(mismatch §5 #4).
