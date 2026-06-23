# 페이지 명세 — 기록 · 촬영/분석/편집

기반 프로토타입: `docs/prototype/f5-standalone.html` (런타임 SPA)

> **작성 상태.** 기록 플로우 6화면 전부 작성 완료(Step 4 그룹 루프 3/6 — `capture1` · `capture2` · `capture3` · `photoAnalysis` · `photoAnalysisEdit` · `foodAdd`). 각 블록 = 9불릿 스키마 + 구조 요약 · 구현 매핑 2항목. 반영 모드(실동작/모킹)는 §2 FE/BE 컬럼 + 실 BE 컨트롤러 확인 기준. 진행 추적은 `_structure-rebuild-plan.md` §6.2.
>
> **권위 재정렬(2026-06-23).** 본 명세의 **설계 권위 = F5 캡처(`captures/<id>-{app,web}.png`) + 구조(`structure/<id>.json`)**다. 각 화면의 **프로토타입 대비 델타는 "현 구현이 정답"이 아니라 캡처에 맞춰야 할 정합 대상(구현 갭)**으로 읽으며 `[LAYOUT]`/`[VISUAL]`/`[FUNCTIONAL]`/`[COSMETIC]`/`[PLANNED]` 태그로 분류한다. **단 `[IMPROVE]` 항목은 보안·시맨틱 의도적 개선이라 보존(역행 금지)** — `## 보존 목록` 참조. **인벤토리 권위**(어떤 화면이 존재하나 = `window.ROUTES`)와 **반영 모드**(`실동작|모킹|미구현`, 현 코드 상태의 사실 진술)는 본 재정렬과 무관. 정합 구현은 이슈 #41~#45 추적, **이번 변경은 문서만(코드 0)**.

## 프로토타입 진입 방법

1. `docs/prototype/냠냠 프로토타입 (F5 디자인) · standalone.html` 을 브라우저로 연다.
2. 좌측 사이드바에서 라벨 클릭, 또는 콘솔에서 `window.__navTo('<route.id>')` 실행.
3. 모바일 프레임(앱) + 웹 프레임이 좌우 동시 렌더. 📱 표시는 앱 전용 (웹 프레임 없음).
4. 기계 추출 근거 — 구조: `node docs/prototype/extract-structure.mjs <id>` → `docs/prototype/structure/<id>.json`(아웃라인·인터랙티브·a11y) · 캡처: `node docs/prototype/capture-screens.mjs <id>` → `docs/design-pages-spec/captures/<id>-{app,web}.png`. 레지스트리 권위는 `structure/_routes.json`(`{ id, group, label, app, web, to }`).

## 카테고리 공통 규약

- **앱 셸**: 영속 헤더 + 하단 TabBar(`frontend/src/layouts/AppLayout.vue`). 기록 화면은 탭 화면이 아니라 **back 크롬**(`meta.chrome` + `variant:'back'`): `/capture`=title "끼니 기록", `/meals/:id`=title "분석 결과"·`backTo:'/home'`. 중앙 accent FAB → [fabPicker](main.md#fabpicker) → "끼니 기록" → `/capture` 진입.
- **웹 split/전용 레이아웃 미구현(공통 델타)**: 프로토타입 web은 화면별 전용 구성(공통 헤더 + 브라우저 크롬)이나, 현 구현은 **단일 반응형 컬럼**(앱/웹 공용, `max-w-screen-md`/`md:max-w-screen-xl` 폭만 조절). 화면별 델타에서 재언급.
- **분석 엔진 = Stub(공통)**: 사진 분석은 `backend/.../meal/analyzer/StubMealAnalyzer`(고정 추정치 — 백미밥·된장찌개)가 임시 구현. `MealAnalyzer` 인터페이스로 빈 교체 가능(실 AI/ML 연동은 후속). 끼니 CRUD·상태 폴링·음식 검색은 실 HTTP라 **반영=실동작**이되, 추정치 자체는 stub임을 유의(실 분석 연동은 §5 BE wiring 범위 외).
- **반영 모드 기준**: §2 FE/BE 컬럼 + 실 BE 컨트롤러(`MealController`·`FoodController`) 확인. 둘 다 동작이면 실동작, 그 외 모킹/미구현.

---

### capture1 — STEP 1 식사+사진(1장)

- **prototype.id**: `capture1`
- **prototype label**: STEP 1 식사+사진(1장)
- **app component**: `CaptureV1` (ROUTES `app`)
- **web component**: `CaptureWebV1` (ROUTES `web`)
- **vue file**: `frontend/src/features/capture/pages/CaptureStep1Page.vue` ✅
- **route**: `/capture` (`name: capture`, `meta.chrome` · `variant:'back'` · title "끼니 기록")
- **transitions**:
  - → [home](main.md#home) — [등록] `POST /meals` 성공 → `router.push('/home')` + 전역 분석 스낵바([capture3](#capture3)) 폴링 시작
  - ← (셸 헤더 back)
  - (프로토타입 ROUTES `to`: `capture2` · `capture3` — 갤러리(capture2)는 미구현, STEP1 file input으로 대체)
- **behavior**: 끼니 라디오(아침/점심/저녁/간식, 기본 `dinner`) + 시각 `Input`(`type=time`, 기본 `19:00`) + 사진 슬롯 1개. 슬롯 탭(`pickPhoto`) → 숨김 `<input type=file accept=image/jpeg,image/png>` 호출. 클라 동기 검증: `ALLOWED_TYPES`(JPEG/PNG)·`MAX_BYTES`(≤10MB) 위반 시 `fileError`("JPG 또는 PNG 사진만 올릴 수 있어요."/"10MB 이하 사진만 올릴 수 있어요."). 해상도(≤30MP)는 서버 `PhotoValidator` 권위(초과 422). `canSubmit` = `photo!=null && time.length>0 && !analyzing`(진행 중 분석 차단). [등록] → `captureApi.postMeal({photo,slot,time})`(multipart) → `captureStore.enqueue({id,status})` → `router.push('/home')`. `eaten_at` = **오늘 날짜 + 입력 시각** 합성(STEP1엔 날짜 입력 없음 — 오늘 기록 전제). 실패(`submitErrorMessage`): `isApiError` `code=INVALID_INPUT` → "사진을 등록할 수 없어요. JPG·PNG, 10MB 이하…", `isNetworkError` → "네트워크 연결을 확인하고 다시 시도해 주세요.", 그 외 → "등록 중 문제가 생겼어요…". `submitting` 가드로 중복 차단.
- **QA TODO**:
  - 사진 미선택·시각 미입력·진행 중 분석 시 [등록] 비활성 ✅
  - 파일 형식·크기 동기 클라 검증(JPEG·PNG·≤10MB) ✅, 해상도 ≤30MP는 서버 422→안전 문구
  - 업로드 실패 시 `code`별 안전 문구·화면 잔류(서버 detail 미노출) ✅
  - 진행 중 재제출 차단 ✅ — `analyzing` 동안 "이전 끼니를 분석하고 있어요. 끝나면 등록할 수 있어요." 안내
  - **반영=실동작** — `POST /meals`(`MealController`, `consumes` multipart) 실재. (분석 추정치는 `StubMealAnalyzer` — 공통 규약 참조.)
- **구조 요약** (추출 `docs/prototype/structure/capture1.json` · 캡처 `captures/capture1-{app,web}.png`):
  - **app 아웃라인**: 상태바(`9:41`) → 진행 도트(3) → 끼니 선택(라디오 아침/점심/저녁/간식) → 시간 입력 → 사진 슬롯(1개, `×` 삭제) → `📷 사진 찍기` / `🖼 갤러리에서 추가` → **등록 →**.
  - **web 아웃라인**: 브라우저 크롬 → 공통 헤더(홈·레시피·추천 + 끼니 기록/영상/스토리 CTA) → 끼니 선택 + 시간 입력 + 사진(드래그앤드롭/파일탐색기) → `취소` / **등록 →**.
  - **인터랙티브(tap)**: app 5 — 뒤로 / 사진 삭제 / 사진 찍기 / 갤러리 추가 / 등록. web — nav·CTA + 취소 / 등록.
- **구현 매핑**:
  - **가져갈 영역**: 끼니 폼 — 끼니 라디오 + 시각 `Input` + 사진 슬롯(file input) + 등록 `Button`.
  - **frontend 경로**: 뷰 `CaptureStep1Page.vue` · API `features/capture/api.ts`(`captureApi.postMeal`) · 스토어 `features/capture/store.ts`(`useCaptureStore.enqueue`·`analyzing`) · 에러 `shared/services/http`(`isApiError`) · 컴포넌트 `shared/design-system`(`Card`·`Input`·`Button`).
  - **프로토타입 대비 델타**:
    - [LAYOUT] 웹 split/전용 레이아웃 미구현(단일 반응형 컬럼 `max-w-screen-md`, 앱/웹 공용). **#43 구현**: 드래그앤드롭(사진 끌어다 놓기/클릭 선택 카피·isDragging 상태·onDrop) + 취소/등록 버튼 행(`flex gap-3`) 추가.
    - [LAYOUT] **STEP 진행 도트(1→2→3) 미구현** — 단일 STEP1 폼(갤러리 STEP2는 미구현, 아래 [capture2](#capture2)).
    - [FUNCTIONAL] **갤러리 선택(capture2) 미통합** — "사진 찍기 / 갤러리에서 추가" 2버튼 대신 단일 숨김 `<input type=file>`(브라우저 파일 선택).
    - [FUNCTIONAL] **날짜 입력 없음** — `eaten_at`은 오늘+입력 시각 합성(과거일·전날 끼니 기록은 날짜 입력 도입 시 후속).

---

### capture2 — STEP 2 갤러리 (앱·1장) 📱

- **prototype.id**: `capture2`
- **prototype label**: STEP 2 갤러리 (앱·1장)
- **app component**: `CaptureV2` (ROUTES `app`)
- **web component**: _(앱 전용 — `appWeb.web=false`)_
- **vue file**: _스킵 확정(#25)_ — 별도 컴포넌트 없음(STEP1 file input 대체)
- **route**: _없음_ — STEP1([capture1](#capture1))의 숨김 `<input type=file>` 갤러리 선택으로 대체
- **transitions**:
  - → [capture1](#capture1) — (계획) 갤러리에서 1장 선택 후 [완료] → STEP1 복귀
  - (프로토타입 ROUTES `to`: `capture3`)
- **behavior**: **스킵 확정(#25).** 프로토타입 — 시스템 갤러리(사진 찍기/갤러리 + 최근 사진 그리드·필터) 1장 선택 후 [완료 (1)]. 현 상태 — 앱 네이티브 갤러리 STEP은 미구현, STEP1(`CaptureStep1Page`)의 숨김 `<input type=file accept=image/jpeg,image/png>` 파일 선택으로 대체(웹/모바일 브라우저 공통). 별도 라우트·컴포넌트 없음.
- **QA TODO**:
  - **결정(#25): 스킵 확정.** 웹앱(브라우저) 특성상 OS 네이티브 갤러리 STEP은 구현 대상 아님 — STEP1([capture1](#capture1))의 숨김 `<input type=file accept=image/jpeg,image/png>`가 사진 선택의 **최종 메커니즘**(웹/모바일 브라우저 공통). 앱 셸(WebView/네이티브) 도입 시에만 재검토.
  - **반영=스킵/대체** — FE◐(STEP1 file input 대체) · BE 의존 없음(`—`). 별도 라우트·컴포넌트 없음.
- **구조 요약** (추출 `docs/prototype/structure/capture2.json` · 캡처 `captures/capture2-app.png` · 📱 앱 전용):
  - **app 아웃라인**: 상태바(`9:41`) → 진행 도트(3) → `‹` · "사진 선택" · `완료 (1)` → 사진 찍기 / 갤러리 → 선택된 사진(1/1, `×` 삭제) → 최근 사진 + 필터 + 사진 그리드(12).
  - **인터랙티브(tap)**: app 7 — 뒤로 / 완료 / 사진 찍기 / 갤러리 / 선택 사진 삭제 / 그리드 항목.
- **구현 매핑**:
  - **가져갈 영역**: (계획) 앱 네이티브 갤러리 1장 선택 + 완료 — 현재 STEP1 file input 으로 대체.
  - **frontend 경로**: 빌드 시 신설(예: `features/capture/pages/CaptureStep2Page.vue`) · 현재는 `CaptureStep1Page.vue` 의 `fileInput` 으로 대체.
  - **프로토타입 대비 델타**:
    - [PLANNED] **스킵 확정(#25)** — 별도 라우트·컴포넌트 미구현, STEP1 `<input type=file>` 로 대체. 웹앱에서 OS 네이티브 갤러리 STEP은 비대상.
    - [PLANNED] 웹 프레임 없음(앱 전용) — 웹은 STEP1 드래그앤드롭/파일탐색기.

---

### capture3 — STEP 3 하단 스낵바

- **prototype.id**: `capture3`
- **prototype label**: STEP 3 하단 스낵바
- **app component**: `CaptureV3` (ROUTES `app`)
- **web component**: `CaptureWebV2` (ROUTES `web`)
- **vue file**: `frontend/src/features/capture/components/GlobalAnalysisSnackbar.vue` ✅ (App.vue 상주 — 라우트 가로지름)
- **route**: 전역 호스트(App.vue 상주 · 별도 라우트 없음)
- **transitions**:
  - → [photoAnalysis](#photoanalysis) — `done` 시 "확인 →" 탭 → `router.push('/meals/:id')` + `reset()`
  - → [home](main.md#home) — 미탭 시 현재 라우트(홈 등) 머무름 / `failed` → `reset`(닫기)
  - ← [capture1](#capture1) — `POST /meals` 성공 후 `store.enqueue`로 폴링 이어받음
  - (프로토타입 ROUTES `to`: `photoAnalysis` · `home`)
- **behavior**: App.vue 상주 마운트되어 라우트 전환을 가로질러 분석 진행을 표시(제품 요구: "진행 중 가시화"). `useAsyncJob(postMeal, getMealStatus, {intervalMs:1500, backoffMs:2000, backoffAfter:8, maxAttempts:40})`. STEP1이 POST를 끝내고 `store.enqueue({id,status})` 하면 `watch(pending)` → `stop()`+`resume(mealId,status)` 로 **폴링만 이어받음**(`postFn`은 계약상 전달, `resume`만 사용 — 고아 업로드 없음). `watch(state)` → `store.setAnalyzing(state==='posting'||'polling')` — STEP1 중복 제출 차단 신호. 상태: `idle`(숨김) / `posting`·`polling`(스피너 "사진을 분석하고 있어요…") / `done`("✓ 분석 완료 · 확인 →") / `failed`(`failureText[reason]`: `server`/`timeout`/`error` + 닫기). `overTabbar`(`route.meta.tab`) 시 탭바 footprint(높이+safe-area)만큼 띄워 탭 가림 방지(`z-snackbar`).
- **QA TODO**:
  - 폴링 `done`까지 스낵바 노출·완료 CTA ✅
  - 서버 `failed`·`timeout`·`error` reason 구분 문구 ✅
  - 탭 라우트(home/feed/mypage)에서 탭바 위로 띄움 ✅ — 상주 탭바 가림 방지
  - 진행 중 `analyzing=true` → STEP1 재제출 차단 연동 ✅
  - **반영=실동작** — `GET /meals/:id/status`(`MealController`) 폴링 실재. (분석 완료까지는 `StubMealAnalyzer`.)
- **구조 요약** (추출 `docs/prototype/structure/capture3.json` · 캡처 `captures/capture3-{app,web}.png`):
  - **app 아웃라인**: 상태바 → 홈(5월 15일·인사) → 오늘의 삼시세끼(이미지 슬롯 + "AI 분석중") → 하단 스낵바(`✓` "등록 완료 · AI 분석중" + `확인`) → TabBar(홈·레시피·추천·마이).
  - **web 아웃라인**: 공통 헤더 → 홈 콘텐츠(아침 08:20 / 점심 12:45 / 저녁 AI분석중) → 하단 스낵바(`✓` "등록 완료 · AI 분석중" + `확인`).
  - **인터랙티브(tap)**: app — AI 분석중 항목 / 확인 / TabBar. web — nav·CTA / 확인.
- **구현 매핑**:
  - **가져갈 영역**: 전역 하단 스낵바 — 진행 스피너 / 완료 확인 CTA / 실패 문구·닫기.
  - **frontend 경로**: 컴포넌트 `features/capture/components/GlobalAnalysisSnackbar.vue`(App.vue 마운트) · 컴포저블 `shared/composables/useAsyncJob` · API `captureApi.postMeal`·`getMealStatus` · 스토어 `useCaptureStore`(`pending`·`analyzing`).
  - **프로토타입 대비 델타**:
    - [IMPROVE] 프로토타입은 홈 화면 위 스낵바 표현(등록 완료·AI 분석중)이나 구현은 **App.vue 상주 전역 스낵바**로 모든 라우트를 가로지름.
    - [FUNCTIONAL] "등록 완료 · AI 분석중" 단일 문구 → 구현은 상태별 분리(진행 스피너 / 완료 확인 / 실패 reason).
    - [FUNCTIONAL] `done` CTA → `/meals/:id`(결과 페이지, [photoAnalysis](#photoanalysis)).

---

### photoAnalysis — 사진 분석 결과

- **prototype.id**: `photoAnalysis`
- **prototype label**: 사진 분석 결과
- **app component**: `PhotoAnalysisV1` (ROUTES `app`)
- **web component**: `PhotoAnalysisWebV1` (ROUTES `web`)
- **vue file**: `frontend/src/features/capture/pages/MealResultPage.vue` ✅
- **route**: `/meals/:id` (`name: meal-result`, `props: true`, `meta.chrome` · `variant:'back'` · title "분석 결과" · `backTo:'/home'`)
- **transitions**:
  - ↔ [photoAnalysisEdit](#photoanalysisedit) — "수정하기" → `editing=true`(동일 페이지 편집 모드 토글, 라우트 아님)
  - → [home](main.md#home) — "홈으로" / 셸 back(`backTo:'/home'`)
  - ← [capture3](#capture3) — 스낵바 "확인 →"으로 진입
  - (프로토타입 ROUTES `to`: `photoAnalysisEdit` · `home`)
- **behavior**: `onMounted` → `captureApi.getMeal(Number(id))`. 상태 분기: `loading` "불러오는 중…" / 404 `NOT_FOUND` "끼니를 찾을 수 없습니다." / 403 `FORBIDDEN` "접근 권한이 없습니다." / `SERVER` "정보를 불러오지 못했습니다."("다시 시도" → `fetchMeal`) / `uploaded`·`analyzing` "아직 분석 중이에요. 잠시 후 다시 확인해 주세요." / `failed` "분석에 실패했습니다." `done` 시 **읽기 모드**(`!editing`) — 끼니 메타(`slotLabelKo · eatenAtHHMM`) + 총 영양 카드(kcal·탄수·단백·지방 grid-4, `fmt` null→`-`) + 분석된 음식 리스트(`name` + `isAiEstimated` "AI 추정" 배지 + `grams` + 항목별 영양) + [수정하기](→`editing=true`) + [홈으로]. `editing` 시 [PhotoAnalysisEditV1](#photoanalysisedit) 렌더(`@update`→items·nutrition 갱신, `@done`→`editing=false`).
- **QA TODO**:
  - `analyzing`·`failed` 상태 분기 ✅ — `uploaded`/`analyzing` "아직 분석 중", `failed` "분석에 실패"
  - 404 끼니 없음·403 비소유 분기 ✅
  - 항목 리스트·AI 추정 배지·끼니 총 영양 표시 ✅
  - `SERVER` 오류 다시 시도 ✅ — `fetchMeal` 재호출
  - "수정하기" → 편집 모드 진입 ✅
  - **반영=실동작** — `GET /meals/:id`(`MealController`) 실재. (분석 추정치는 `StubMealAnalyzer`.)
- **구조 요약** (추출 `docs/prototype/structure/photoAnalysis.json` · 캡처 `captures/photoAnalysis-{app,web}.png`):
  - **app 아웃라인**: 상태바(`9:41`) → 헤더(`‹` · "한 끼 분석 결과" · `✎ 수정`) → 등록 사진 썸네일 + 날짜 → 식사유형(점심) → 총 칼로리(`720 kcal` · 일일 목표 40%) → 탄단지 3항목 → 음식별 리스트(밥·김치찌개·계란말이·멸치볶음).
  - **web 아웃라인**: 공통 헤더 → 등록 사진 · 식사유형 · 칼로리 · 탄단지 · 음식별.
  - **인터랙티브(tap)**: app 2 — 뒤로 / 수정. web — nav·CTA.
- **구현 매핑**:
  - **가져갈 영역**: 끼니 메타 + 총 영양 카드(kcal·탄단지) + 분석 음식 리스트(AI 추정 배지) + 수정하기/홈으로.
  - **frontend 경로**: 뷰 `MealResultPage.vue` · API `captureApi.getMeal` · 에러 `shared/services/http`(`isApiError` status 404/403) · 편집 `features/capture/components/PhotoAnalysisEditV1.vue` · 컴포넌트 `shared/design-system`(`Button`).
  - **프로토타입 대비 델타**:
    - [LAYOUT] ~~웹 split/전용 레이아웃 미구현.~~ **#43 구현**: `lg:grid-cols-[1fr_1.2fr]` 좌=사진, 우=영양정보.
    - [VISUAL] ~~등록 사진 썸네일 미표시.~~ **#43 구현**: 좌 컬럼 `meal.photoUrl` 썸네일(null 가드 "사진 없음").
    - [COSMETIC] 헤더 "✎ 수정" CTA 대신 본문 [수정하기] 버튼 + [홈으로].
    - [FUNCTIONAL] ~~일일 목표 대비 % 미표시.~~ **#43 구현**: 총칼로리 hero 카드 + `useMeStore.targetKcal` 기반 % 표시(미설정 시 숨김) + 탄단지 진행바(`goalMacroG` computed).

---

### photoAnalysisEdit — 분석 결과 수정

- **prototype.id**: `photoAnalysisEdit`
- **prototype label**: └ 분석 결과 수정
- **app component**: `PhotoAnalysisEditV1` (ROUTES `app`)
- **web component**: `PhotoAnalysisEditWebV1` (ROUTES `web`)
- **vue file**: `frontend/src/features/capture/components/PhotoAnalysisEditV1.vue` ✅ ([photoAnalysis](#photoanalysis) `MealResultPage` 의 `editing` 토글 — 부모 페이지 공유)
- **route**: `/meals/:id`(`name: meal-result`) 내 편집 모드 — **별도 라우트 없음**
- **transitions**:
  - ↔ [photoAnalysis](#photoanalysis) — "완료"(`@done`) → `editing=false` 읽기 모드 복귀
  - → [foodAdd](#foodadd) — "⊕ 음식 추가" → `FoodAddSheet`(BottomSheet) 열기
  - (프로토타입 ROUTES `to`: `foodAdd` · `photoAnalysis`)
- **behavior**: 부모(`MealResultPage`)가 `editing=true`일 때 렌더. props(`meal`·`mealId`), 로컬 `items` 사본(편집 중 부모 `meal` 분리), `gramsInput` 문자열 맵. grams blur(`handleGramsBlur`) → `parseInt` 검증(NaN·≤0·미변경 무시) → `captureApi.patchItem(mealId,itemId,{grams})` 성공 시 항목 교체 + `emit('update', {items, recomputeNutrition})`; 실패 시 grams 원복 + `errorItemId`("수정에 실패했습니다. 다시 시도해 주세요."). 삭제(`handleDelete`) → `captureApi.deleteItem` → items 필터 + emit update; 실패 시 `errorItemId`. ⊕ 음식 추가 → `showFoodAdd=true`(`FoodAddSheet`); `@added`(`handleFoodAdded`) → items push + emit update. "완료"(`@done`) → 편집 모드 종료(**별도 확정 API 없음**). `savingId` 동안 해당 항목 입력·삭제 비활성.
- **QA TODO**:
  - grams blur → PATCH 성공 시 영양 갱신 ✅
  - PATCH 실패 시 grams 원복·오류 메시지 ✅
  - 항목 삭제 → 총량 갱신·빈 상태("음식 항목이 없습니다.") ✅
  - ⊕ `FoodAddSheet` 진입 ✅
  - **반영=실동작** — `PATCH`·`DELETE /meals/:id/items/:itemId` · `POST /meals/:id/items`(`MealController`) 실재. (§2 FE`◐`는 **이전 상태 기준** — `PhotoAnalysisEditV1`이 실 PATCH/DELETE·`FoodAddSheet` 실연결로 동작하므로 코드 권위로 실동작으로 정정. 단 끼니 **총량 재계산은 클라 측 모사**(`recomputeNutrition`=항목 합산) — 서버 총량 재집계 미배선.)
- **구조 요약** (추출 `docs/prototype/structure/photoAnalysisEdit.json` · 캡처 `captures/photoAnalysisEdit-{app,web}.png`):
  - **app 아웃라인**: 상태바 → 헤더(`×` 닫기 · "분석 결과 수정" · `저장`) → 등록 사진 → 식사유형 선택 → 구성 테이블(음식·그램·인분·칼로리·`✕` 삭제 4행) + `⊕ 음식 추가` → 총량 자동 계산(칼로리·탄·단·지).
  - **web 아웃라인**: 공통 헤더 → 진입 경로("홈 / 5월 15일 / 점심 / 수정") · 안내 → `취소`·`저장` · 식사유형·구성 테이블·음식 추가·총량.
  - **인터랙티브(tap)**: app 7 — 닫기 / 저장 / ⊕ 음식 추가 / 항목 삭제 4. web — 취소 / 저장 / 삭제 / 추가.
- **구현 매핑**:
  - **가져갈 영역**: 항목 리스트(grams 인라인 편집 + 삭제) + ⊕ 음식 추가 + 완료.
  - **frontend 경로**: 컴포넌트 `PhotoAnalysisEditV1.vue`(부모 `MealResultPage` `editing`) · API `captureApi.patchItem`·`deleteItem` · `FoodAddSheet` `features/capture/components/FoodAddSheet.vue` · 컴포넌트 `shared/design-system`(`Button`).
  - **프로토타입 대비 델타**:
    - [LAYOUT] **독립 화면 아님** — 프로토타입은 별도 "분석 결과 수정" 화면(× 닫기/저장 헤더, 식사유형 선택, 구성 테이블)이나 구현은 `MealResultPage` 편집 모드 토글(읽기↔편집), [완료]는 편집 종료만(저장 헤더 CTA 없음 — blur 즉시 PATCH·삭제 즉시 DELETE).
    - [FUNCTIONAL] **식사유형 변경·인분 컬럼 미구현** — grams(g)만 인라인 편집.
    - [FUNCTIONAL] **총량 재계산 클라 측 모사** — `recomputeNutrition`(항목 합산), 서버 총량 재집계 미배선(항목별 PATCH/DELETE는 서버 권위 값 반영).
    - [VISUAL] 등록 사진 썸네일 미표시.
    - [LAYOUT] 웹 split/전용 레이아웃 미구현.

---

### foodAdd — 음식 추가 (검색)

- **prototype.id**: `foodAdd`
- **prototype label**: └└ 음식 추가 (검색)
- **app component**: `FoodAddV1` (ROUTES `app`)
- **web component**: `FoodAddWebV1` (ROUTES `web`)
- **vue file**: `frontend/src/features/capture/components/FoodAddSheet.vue` ✅ (BottomSheet — [photoAnalysisEdit](#photoanalysisedit) 내 호출)
- **route**: BottomSheet(`size:full`) — **별도 라우트 없음**
- **transitions**:
  - → [photoAnalysisEdit](#photoanalysisedit) — 음식 선택(`@added`) → 항목 추가 후 시트 닫힘 / 닫기(`@close`)
  - (프로토타입 ROUTES `to`: `photoAnalysisEdit`)
- **behavior**: `BottomSheet`(title "음식 추가", `size:full`). 검색 `q` 디바운스 300ms(`useDebounceFn`) → 빈 문자열은 호출 억제 + `clearList`(stale 제거, BE blank-q=400). `useCursorList<Food>(captureApi.searchFoods(q, cursor))` 무한 스크롤(`useIntersectionObserver` sentinel → `loadMore`). 시트 재오픈 시 `q` 초기화 + `clearList`. 음식 선택(`handleSelect`) → `captureApi.addItem(mealId, {food_id, name, grams:100})`(음식 DB 100g 기준 기본값) → `emit('added', item)` + `emit('close')`. `adding` 가드(중복 차단), 실패 시 재선택 재시도(toast 미도입). 상태: blank "음식 이름을 입력해 주세요." / `loading` "검색 중…" / empty "검색 결과가 없습니다." / 결과 리스트(`name` + `brand` + `kcal/100g`).
- **QA TODO**:
  - 300ms 디바운스 → 한 번만 호출 ✅
  - blank-q 억제 ✅ — `clearList` + 보류 디바운스 폐기
  - 무한 스크롤 ✅ — sentinel `IntersectionObserver` + `next_cursor`
  - 음식 선택 → grams 100 기본값 추가 ✅
  - `@added`·`@close` 이벤트 ✅
  - a11y 부채 — focus trap·return focus·visible 닫기 버튼 미구현(`_followup.md` Item 5)
  - **반영=실동작** — `GET /foods/search`(`FoodController`) + `POST /meals/:id/items`(`MealController`) 실재.
- **구조 요약** (추출 `docs/prototype/structure/foodAdd.json` · 캡처 `captures/foodAdd-{app,web}.png`):
  - **app 아웃라인**: 상태바 → 헤더(`×` 닫기 · "음식 추가" · `완료`) → 검색 입력(`🔍` "김치" · 힌트 "음식명/브랜드명으로 검색") → 자주 먹은 음식(6 빠른 추가) → 검색 결과(12건 중 5: 김치찌개·김치볶음밥·김치전·묵은지김치찜·배추김치, 각 `⊕`).
  - **web 아웃라인**: "음식 추가" + 검색(`×` 닫기) → 검색 결과(5) · 자주 먹은 음식(5).
  - **인터랙티브(tap)**: app 13 — 닫기 / 완료 / 자주 먹은 음식 6 / 결과 ⊕ 5. web — 닫기 / 결과 ⊕ 5 / 자주 먹은 음식 5.
- **구현 매핑**:
  - **가져갈 영역**: 검색 `Input`(디바운스) + 결과 리스트(무한 스크롤) + 선택 시 항목 추가.
  - **frontend 경로**: 컴포넌트 `FoodAddSheet.vue`(부모 `PhotoAnalysisEditV1`) · API `captureApi.searchFoods`·`addItem` · 컴포저블 `shared/composables/useCursorList` · `@vueuse/core`(`useDebounceFn`·`useIntersectionObserver`) · 컴포넌트 `shared/design-system`(`BottomSheet`·`Input`).
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] **"자주 먹은 음식" 빠른 추가 미구현** — 검색만(프로토타입 app 6·web 5 빠른 추가 칩).
    - [LAYOUT] 라우트 없는 BottomSheet(`size:full`) — 헤더 `×` 닫기/완료 대신 `BottomSheet @close`.
    - [FUNCTIONAL] grams 기본 100g(음식 DB 100g 기준) — 추가 후 [photoAnalysisEdit](#photoanalysisedit)에서 편집.
    - [FUNCTIONAL] a11y 부채(focus trap·visible 닫기 버튼 미구현 → `_followup.md` Item 5).

---

## 보존 목록 — IMPROVE 역행 금지

> 아래 항목은 **보안·아키텍처 결정**으로 F5 캡처 대비 의도적으로 다르게 구현된 것이다. 정합 작업(#41~#44)에서 **캡처로 되돌리거나 삭제하지 말 것**. 권위 출처 = 에픽 #41 본문.

| # | 화면 | 설명 | 근거 | 위치 |
|---|------|------|------|------|
| ⑦ | `capture3` | **App.vue 상주 전역 스낵바** — 프로토타입은 홈 화면 위에만 표시되나 구현은 모든 라우트를 가로지르는 전역 컴포넌트로 배치 | 홈 이탈 후 분석 완료 알림 전달 필요 · `GlobalAnalysisSnackbar.vue` | 델타 불릿 `[IMPROVE]` 표시됨 |
