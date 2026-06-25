# 페이지 명세 — MAIN · 홈/탐색/상세

기반 프로토타입: `docs/prototype/f5-standalone.html` (런타임 SPA)

> **작성 상태.** Main 그룹 10화면 전부 작성 완료(Step 4 그룹 루프 2/6 — `home` · `fabPicker` · `feed` · `feedSearch` · `searchResults` · `recommend` · `detail` · `detailChapter` · `detailNutrition` · `chatbot`). 각 블록 = 9불릿 스키마 + 구조 요약 · 구현 매핑 2항목. 반영 모드(실동작/모킹)는 §2 FE/BE 컬럼 + 실 BE 컨트롤러 확인 기준. 진행 추적은 `_structure-rebuild-plan.md` §6.2.
>
> **권위 재정렬(2026-06-23).** 본 명세의 **설계 권위 = F5 캡처(`captures/<id>-{app,web}.png`) + 구조(`structure/<id>.json`)**다. 각 화면의 **프로토타입 대비 델타는 "현 구현이 정답"이 아니라 캡처에 맞춰야 할 정합 대상(구현 갭)**으로 읽으며 `[LAYOUT]`/`[VISUAL]`/`[FUNCTIONAL]`/`[COSMETIC]`/`[PLANNED]` 태그로 분류한다. **단 `[IMPROVE]` 항목은 보안·시맨틱 의도적 개선이라 보존(역행 금지)** — `## 보존 목록` 참조. **인벤토리 권위**(어떤 화면이 존재하나 = `window.ROUTES`)와 **반영 모드**(`실동작|모킹|미구현`, 현 코드 상태의 사실 진술)는 본 재정렬과 무관. 정합 구현은 이슈 #41~#45 추적, **이번 변경은 문서만(코드 0)**.

## 프로토타입 진입 방법

1. `docs/prototype/냠냠 프로토타입 (F5 디자인) · standalone.html` 을 브라우저로 연다.
2. 좌측 사이드바에서 라벨 클릭, 또는 콘솔에서 `window.__navTo('<route.id>')` 실행.
3. 모바일 프레임(앱) + 웹 프레임이 좌우 동시 렌더. 📱 표시는 앱 전용 (웹 프레임 없음).
4. 기계 추출 근거 — 구조: `node docs/prototype/extract-structure.mjs <id>` → `docs/prototype/structure/<id>.json`(아웃라인·인터랙티브·a11y) · 캡처: `node docs/prototype/capture-screens.mjs <id>` → `docs/design-pages-spec/captures/<id>-{app,web}.png`. 레지스트리 권위는 `structure/_routes.json`(`{ id, group, label, app, web, to }`).

## 카테고리 공통 규약

- **앱 셸**: 영속 헤더 + 하단 TabBar(`frontend/src/layouts/AppLayout.vue` — 네비마다 언마운트 안 됨). TabBar 4탭(홈/레시피/추천/마이) + 중앙 accent FAB(→ [fabPicker](#fabpicker) BottomSheet) + 우측 아바타. 크롬은 opt-in: `meta.chrome`면 헤더, `meta.tab`면 TabBar.
- **웹 공통 헤더**: 로고(`n nyamnyam`) + nav(홈·레시피·추천) + `🔍 레시피 검색` + 액션(`＋ 끼니 기록` · `＋ 레시피 영상` · `✨ 스토리 만들기`) + 우측 아바타(→ `/me`). **구현 브랜드 = SnapEat**(배지 'S'·워드마크 'SnapEat' — 캡처의 'n nyamnyam'과 의도적 divergence, 제품 결정 #43, #40/#35 비채택).
- **웹 split/전용 레이아웃 미구현(공통 델타)**: 프로토타입 web은 화면별 전용 구성(좌 히어로/영상 + 우 패널 등)이나, 현 구현은 **단일 반응형 컬럼**(앱/웹 공용, 화면 폭으로 grid 열 수만 조절 `grid-cols-2 → md:3 → lg:4`). 화면별 델타에서 재언급.
- **상태 = 라우트 query 단일 진실 소스(B2-3)**: 필터·정렬·검색어를 `?tags=&difficulties=&max_minutes=&sort=&q=`로 표현(기본값 생략) → 뒤로가기·새로고침 복원이 store 없이 해결.

---

### home — 홈 · 대시보드

- **prototype.id**: `home`
- **prototype label**: 홈 · 대시보드 (F5)
- **app component**: `AppF5` (ROUTES `app`)
- **web component**: `WebF5` (ROUTES `web`)
- **vue file**: `frontend/src/features/home/pages/HomePage.vue` ✅
- **route**: `/home` (`name: home`)
- **transitions**:
  - → [fabPicker](#fabpicker) — 하단 accent FAB 탭 (앱, BottomSheet)
  - → [capture1](capture.md#capture1) — 미기록 끼니 `＋ 기록` / FAB [끼니 기록] → `/capture`
  - → 끼니 상세 — 타임라인 카드 탭 → `/meals/:id`
  - → [feed](#feed) — 바텀탭 [레시피]
  - → [mypage](my.md#mypage) — 바텀탭 [마이] · 웹 우측 아바타
  - → [recommend](#recommend) — 바텀탭 [추천] · 웹 nav (⚠ 라우트 미구현 dead-link — [recommend](#recommend) 참조)
  - → [story](story.md#story) — 웹 `✨ 스토리 만들기` CTA
  - (프로토타입 ROUTES `to`: `fabPicker` · `capture1` · `recommend` · `feed` · `mypage` · `story`)
- **behavior**: 모바일 — 날짜/타이틀 + 영양 도넛(끼니 합산 / 목표) + 끼니 타임라인 카드 + 미기록 끼니 `＋ 기록` 액션. 데이터 = `GET /me`(목표) + `GET /meals?date=`(`useHome` 컴포저블), 도넛은 끼니 합산·null 방어. 카드 탭 → `/meals/:id`. 웹 — 좌측 nav + 2-column(오늘 합계 도넛 / 타임라인). FAB·TabBar 는 셸(`AppLayout`)이 소유.
- **QA TODO**:
  - 로딩/빈 상태 ✅ — `isLoading` 분기 + 스켈레톤, 0건 빈 상태 + 기록 유도
  - 도넛 재계산 ✅ — `GET /me` 목표 + 끼니 합산, null 방어
  - 타임라인 카드 ✅ — 사진 썸네일(`photoUrl`, null 시 미표시) + 끼니 라벨 + 카드 탭 상세 이동
  - 날짜 이동 ⬜ — 이슈 #4 범위 외
  - 주간 추세·저녁 추천 ⬜ — `/summaries`(BE 존재) · `/recommendations`(BE 부재) FE 미배선
  - **반영=실동작** — `GET /me`·`/meals`(`ProfileController`·`MealController`) 실재. 주간 추이·AI 추천은 FE 미배선.
- **구조 요약** (추출 `docs/prototype/structure/home.json` · 캡처 `captures/home-{app,web}.png`):
  - **app 아웃라인**: 상태바(`9:41`) → `5월 15일 목요일` / "오늘의 식사 타임라인"(h1) → 영양 도넛(`1,220 /1,800` · 탄수 142/220 · 단백 64/110 · 지방 42/60) → 타임라인(`08:20` 아침 · 320kcal 아보카도 토스트 & 라떼 / `12:45` 점심 · 720kcal 연어 포케 보울 / `15:30 지금` 저녁 · 미기록 `＋ 기록`) → AI 추천("단백질 18% 부족 — 저녁으로 채워볼까요?" 닭가슴살 데리야끼 덮밥 `▶`) → TabBar(홈 · 레시피 · [FAB] · 추천 · 마이 · 아바타).
  - **web 아웃라인**: 크롬(`🔒 nyamnyam.app/home`) → 공통 헤더 → `5월 15일 목요일` / "오늘의 기록"(h1) → 2-col(오늘 합계 도넛 `1,220 / 1,800 kcal` 탄단지 / 이번 주 추이 · 칼로리 달성률 …).
  - **인터랙티브(tap)**: app 9 — 도넛 카드 / 끼니 카드 2 / `＋ 기록` / AI 추천 카드 / TabBar 4 + 아바타. web — nav 3 / 검색 / CTA 3 / 아바타.
- **구현 매핑**:
  - **가져갈 영역**: 영양 도넛(합계/목표) + 끼니 타임라인 카드 + 미기록 `＋ 기록` 액션.
  - **frontend 경로**: 뷰 `features/home/pages/HomePage.vue` · 컴포저블 `features/home/composables/useHome.ts`(`GET /me`·`GET /meals?date=`) · 셸 `layouts/AppLayout.vue`(TabBar · FAB).
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] 주간 추이·칼로리 달성률 차트. **#43 구현**: `GET /summaries/weekly?week_start=` 배선 → `weeklyTrend`(7 days) → 인라인 SVG 라인차트. 로딩/에러/빈 상태 처리.
    - [FUNCTIONAL] **AI 저녁 추천 카드 미구현** — `/recommendations` BE 부재 → 미반영.
    - 타임라인 카드에 대표 음식명(`food_names`) 표시 ✅ — `GET /meals?date=` 목록 응답이 `food_names: string[]` 제공(BE 이슈 #11 완료), FE 배선 완료.
    - [LAYOUT] 웹 split(2-col 합계/추세) 부분 구현(단일 반응형 흐름).

---

### fabPicker — FAB 탭 시 선택 시트 📱

- **prototype.id**: `fabPicker`
- **prototype label**: └ FAB 탭 시 선택 시트
- **app component**: `FabPickerV1` (ROUTES `app`)
- **web component**: _(앱 전용 — `appWeb.web=false`)_
- **vue file**: `frontend/src/layouts/AppLayout.vue` ✅ (셸 내 `BottomSheet`)
- **route**: 공유 레이아웃 내 BottomSheet (별도 라우트 없음)
- **transitions**:
  - → [capture1](capture.md#capture1) — "끼니 기록" → `/capture` (시트 닫고 이동)
  - → [story](story.md#story) — "스토리 만들기" (현재 비활성 "준비 중" — 미연결)
  - (프로토타입 ROUTES `to`: `capture1` · `story`)
- **behavior**: TabBar 중앙 accent FAB(`@click=fabPickerOpen=true`) → `BottomSheet`(title "무엇을 만들까요?") 노출. 액션 2개: **"끼니 기록"**(accent 버튼 → `goToCapture()` → `/capture`), **"스토리 만들기"**(`disabled`, "준비 중" — 스토리 진입 미연결). 라우트 변경(`route.fullPath` watch)·데스크톱 전환(`isDesktop` watch) 시 자동 닫힘. 웹은 시트 대신 헤더 CTA(`＋ 끼니 기록`·`✨ 스토리 만들기`)로 대체(TabBar/FAB `md:hidden`).
- **QA TODO**:
  - FAB 탭 시 시트 노출 ✅
  - 끼니 기록 이동 ✅ — 시트 닫고 `/capture`
  - 스토리 액션 비활성 ✅ — `disabled` + "준비 중"
  - 라우트/데스크톱 전환 시 닫기 ✅
  - **반영=모킹** — FE◐(스토리 액션 미연결), BE 의존 없음(`—`).
- **구조 요약** (추출 `docs/prototype/structure/fabPicker.json` · 캡처 `captures/fabPicker-app.png` · 📱 앱 전용):
  - **app 아웃라인**: 상태바 → (배경 홈 흐림: `오늘 5월 15일` · `+`) → 시트("무엇을 할까요?") → `📷 사진 기록`("한 끼 사진 등록 · AI 분석" `›`) → `✨ 스토리 만들기`("오늘 식단 → 인스타 스토리용 이미지" `›`) → TabBar(홈 · 레시피 · 추천 · 마이 · 아바타).
  - **인터랙티브(tap)**: app 2(시트) — 사진 기록 / 스토리 만들기 (+ 배경 TabBar).
- **구현 매핑**:
  - **가져갈 영역**: 액션 시트 — 끼니 기록 버튼(accent) + 스토리 만들기 버튼(보조).
  - **frontend 경로**: 셸 `layouts/AppLayout.vue`(`fabPickerOpen` · `goToCapture`) · 컴포넌트 `shared/design-system`(`BottomSheet` · `Fab` · `TabBar`).
  - **프로토타입 대비 델타**:
    - [COSMETIC] 시트 제목: 프로토타입 "무엇을 할까요?" → 구현 "무엇을 만들까요?".
    - [COSMETIC] "사진 기록" 라벨 → 구현 "끼니 기록"(둘 다 `/capture`).
    - [FUNCTIONAL] **스토리 만들기 미연결** — `disabled` + "준비 중"(스토리 제작 페이지 진입 미배선).
    - [LAYOUT] 웹 전용 화면 없음 → 헤더 CTA 로 대체.

---

### feed — 레시피

- **prototype.id**: `feed`
- **prototype label**: 레시피
- **app component**: `FeedV1` (ROUTES `app`)
- **web component**: `WebV2` (ROUTES `web`)
- **vue file**: `frontend/src/features/recipe/pages/FeedPage.vue` ✅
- **route**: `/feed` (`name: feed`)
- **transitions**:
  - → [feedSearch](#feedsearch) — 상단 검색(셸 헤더 `🔍`)
  - → [detail](#detail) — 카드 탭 → `/recipes/:id`
  - (프로토타입 ROUTES `to`: `feedSearch` · `detail`)
- **behavior**: 태그 + 난이도(복수) + 조리시간(15/30/60분 단일) 필터와 최신순/저장 많은 순/조리시간 짧은 순 정렬. 필터 간 AND, 난이도 내부 OR, 태그 내부 AND. 무한 스크롤 카드 그리드 + cursor 페이지네이션(`?cursor=&limit=`). `useRecipeList` + `GET /recipes`(`recipeService.getRecipes`) + `GET /tags?limit=8`(인기 태그). 앱·웹 같은 API, 화면 폭으로 카드 열 수만 조절(단일 반응형 `grid-cols-2 → md:3 → lg:4`). **필터·정렬 = 라우트 query 단일 진실 소스**(`?tags=&difficulties=&max_minutes=&sort=`).
- **QA TODO**:
  - 목록 로딩/빈/에러 ✅ — `aria-live="polite"`, 에러 시 "다시 시도", reload 실패 시 stale 목록 비워 에러 노출
  - 무한 스크롤 ✅ — IntersectionObserver 센티널 + `next_cursor`, single-flight · stale 응답 폐기(요청 시퀀스 id)
  - ⚠ 백엔드 버그 — `?tags=` 필터 500(`RecipeMapper.xml` `#{tags.size}` MyBatis 해석 불가). FE 는 에러 상태로 우아 처리, BE 수정 후 E2E 재확인
  - 비로그인 공개 탐색 — BE GET 은 permitAll 이나 FE 가드는 feed 를 로그인 뒤에 둠. 공유 링크·익명 탐색은 **제품 결정 필요**
  - **반영=실동작** — `GET /recipes`·`GET /tags`(`RecipeController`·`TagController`) 실재.
- **구조 요약** (추출 `docs/prototype/structure/feed.json` · 캡처 `captures/feed-{app,web}.png`):
  - **app 아웃라인**: 상태바 → `레시피` / `🔍` → `필터` · `정렬 최신순 ▾` → 2-col 카드 그리드(집밥 김치찌개 `🔖 142` / 연어 포케 84 / 파스타 51 / 치즈 토스트 27 / 아보카도 토스트 38 / 비빔밥 그릇 220 / 샐러드 볼 312 / 디저트 96) → TabBar.
  - **web 아웃라인**: 공통 헤더 → `레시피` → `필터 ▾` · `정렬 최신순 ▾` → 카드 그리드(레시피 제목 #1·#7·#14·#2 … 카드 hover `▶ 영상`·`🔖 저장` + `🔖 142`).
  - **인터랙티브(tap)**: app — `🔍` / 필터 / 정렬 / 카드 8 / TabBar. web — nav·검색·CTA + 카드 그리드.
- **구현 매핑**:
  - **가져갈 영역**: FilterBar(태그·난이도·조리시간) + 정렬 드롭다운 + 카드 그리드 + 무한 스크롤.
  - **frontend 경로**: 뷰 `FeedPage.vue` · 컴포저블 `features/recipe/composables/useRecipeList.ts` · 컴포넌트 `features/recipe/components/RecipeCard.vue`·`RecipeFilterBar.vue` · API `recipeService.getRecipes`·`getTags` · query `features/recipe/filterQuery`.
  - **프로토타입 대비 델타**:
    - [LAYOUT] 웹 split 미구현(단일 반응형 그리드).
    - [FUNCTIONAL] 카드 hover 액션(`▶ 영상`·`🔖 저장`)은 프로토타입 web 표현 — 구현은 카드 탭 진입 + 상세 저장.

---

### feedSearch — 검색 (앱+웹)

- **prototype.id**: `feedSearch`
- **prototype label**: └ 검색 (앱+웹)
- **app component**: `FeedSearchV1` (ROUTES `app`)
- **web component**: `WebSearchV1` (ROUTES `web`)
- **vue file**: `frontend/src/features/recipe/pages/FeedSearchPage.vue` ✅
- **route**: `/feed/search` (`name: feed-search`)
- **transitions**:
  - → [searchResults](#searchresults) — 검색 실행/자동완성 선택 시 같은 페이지 결과 렌더(`?q=`)
  - → [detail](#detail) — 결과 카드 탭 → `/recipes/:id`
  - → [feed](#feed) — 뒤로 · 인기 태그 칩(`/feed?tags=`)
  - (프로토타입 ROUTES `to`: `searchResults` · `feed`)
- **behavior**: 검색 폼은 셸 헤더 검색 영역으로 teleport(`useAppHeader`, `teleportReady` 가드로 초기 마운트 race 회피). 제목 검색 `Input` + 디바운스 300ms 자동완성(최대 5개, `match_count` "N개" 표시) + 인기 태그(검색 전). 검색어 `?q=` 진실 소스. blank 입력은 suggestions 억제(BE blank q = 400). 자동완성 선택/검색 실행 → 결과(아래 [searchResults](#searchresults)).
- **QA TODO**:
  - blank 입력 ✅ — suggestions 호출 억제 + 보류 디바운스 폐기 + 제안 초기화
  - 제안 stale 응답 ✅ — 시퀀스 가드(`suggestSeq`), 방금 제출한 검색어는 재제안 안 함(드롭다운 재출현 방지)
  - 검색 실패 ✅ — 검색 자체 에러 + 다시 시도, 자동완성 실패는 조용히 무시
  - **반영=실동작** — `GET /recipes/search/suggestions`·`GET /tags`(`RecipeController`·`TagController`) 실재.
- **구조 요약** (추출 `docs/prototype/structure/feedSearch.json` · 캡처 `captures/feedSearch-{app,web}.png`):
  - **app 아웃라인**: 상태바 → `‹` 검색바(`🔍` `#고단백 ✕` `김치` 입력 · `취소`) → "레시피 이름 · 키워드 매칭" → 자동완성(`🔍 김치찌개 12.4k` / 김치볶음밥 8.7k / 김치전 5.2k) → "태그 · 탭하여 추가" → 인기 `# 한식 32k` · 집밥 18k · 발효음식 2.1k.
  - **web 아웃라인**: 공통 헤더 → 검색바("영상 제목 + #태그 동시 검색" + `검색`, `#고단백` 칩) → "영상 제목 매칭"(김치찌개 정식 12.4k / 김치볶음밥 5분 만에 8.7k / 김치전 황금레시피 5.2k / 묵은지 김치찜 3.1k) → "관련 #태그"(한식·집밥·발효음식·국물요리·매운맛) → "인기 #태그"(한식·다이어트·고단백·저탄수·홈베이킹·비건·15분요리·샐러드).
  - **인터랙티브(tap)**: app — `‹` / 취소 / 자동완성 3 / 인기 태그 3. web — nav·검색바·검색 버튼 / 자동완성 4 / 관련·인기 태그.
- **구현 매핑**:
  - **가져갈 영역**: 검색 `Input` + 자동완성 드롭다운(키워드 + match_count) + 인기 태그 칩.
  - **frontend 경로**: 뷰 `FeedSearchPage.vue` · 컴포저블 `useAppHeader`(헤더 teleport) · API `recipeService.getSuggestions`·`getTags` · query `features/recipe/filterQuery`.
  - **프로토타입 대비 델타**:
    - [LAYOUT] ~~웹 split 미구현.~~ **#43 구현**: `md:grid-cols-[1fr_260px]`, 좌=검색결과, 우=인기#태그 레일. 모바일 인기태그는 `md:hidden`으로 유지.
    - [FUNCTIONAL] ~~인기 태그 칩 클릭 시 `/feed?tags=` 로 이동(하드코딩 jump).~~ **개선**: 태그 칩 클릭 = `pendingTags` 로컬 선택 토글 → 키워드+태그 동시 제출. 검색 전 제출 시 `queryFromFilters({ ...filters, tags: pendingTags })` 로 머지.
    - [FUNCTIONAL] 활성 태그 칩(`#고단백`)은 검색바 인라인이 아니라 결과 화면 FilterBar(chips variant) 로 흡수.
    - [COSMETIC] 자동완성 count 표기: 프로토타입 `12.4k`(조회수 느낌) → 구현 "N개"(동일 제목 공개 레시피 수 `match_count`).
    - [UI] 검색 idle pill ↔ active 폼 일관성: 활성 폼을 pill 모양(`radius-pill`·`bg-bg-muted`·leading search Icon)으로 정합. 뒤로 버튼 raw ← → DS `Icon name="back"`.

---

### searchResults — 검색 결과 (목록)

- **prototype.id**: `searchResults`
- **prototype label**: └ 검색 결과 (목록)
- **app component**: `FeedSearchV3` (ROUTES `app`)
- **web component**: `WebSearchResultsV1` (ROUTES `web`)
- **vue file**: `frontend/src/features/recipe/pages/FeedSearchPage.vue` ✅ (feedSearch 와 **공유** — `?q=` 결과 상태)
- **route**: `/feed/search` (`name: feed-search`) — **별도 라우트 없음**, `?q=` 있으면 결과 렌더
- **transitions**:
  - → [detail](#detail) — 결과 카드 탭 → `/recipes/:id`
  - → [feedSearch](#feedsearch) — 검색어 변경/`?q=` 비움(같은 페이지 검색 전 상태)
  - → [feed](#feed) — 빈 결과 "피드로 돌아가기"
  - (프로토타입 ROUTES `to`: `detail` · `feedSearch`)
- **behavior**: feedSearch 페이지의 **결과 상태**. `submittedQ`(`?q=`) 있으면 `recipeService.searchRecipes(q, { tags, difficulties, maxMinutes, sort, cursor })`(`useRecipeList`) 호출 → 결과 그리드(`grid-cols-2 → md:3 → lg:4`) + `'{q}' 검색 결과 N건`(`match_count`) + `RecipeFilterBar`(related_tags 우선) + 무한 스크롤(센티널). 빈 결과 → 안내 + "피드로 돌아가기"(추천 구현 시 추천 영상 유도). 검색 실패 → "검색에 실패했습니다." + 다시 시도. 필터 변경은 `router.replace`로 query 갱신(검색어 유지).
- **QA TODO**:
  - 결과 카운트·필터 동시 적용 ✅ — `match_count` 표기 + FilterBar(related_tags)
  - 빈 결과 ✅ — 안내 + 피드 복귀
  - 검색 실패 ✅ — 에러 + 다시 시도(stale 목록 폐기)
  - 무한 스크롤 ✅ — 시퀀스 가드 + `next_cursor`
  - **반영=실동작** — `GET /recipes/search`(`RecipeController`) 실재로 결과 렌더. (§2 FE`◐`는 **별도 화면 미구현** 기준 — 기능은 feedSearch 페이지에서 실 API 동작이므로 실동작으로 정정.)
- **구조 요약** (추출 `docs/prototype/structure/searchResults.json` · 캡처 `captures/searchResults-{app,web}.png`):
  - **app 아웃라인**: 상태바 → `‹` 검색바(`🔍 #저칼로리 ✕ #15분요리 ✕ 파스타`) → "파스타" + 태그 2개 · `6건` / `인기순` `최신순` → 2-col 결과(크림 파스타 / 봉골레 파스타 / 미트볼 파스타 / 오일 파스타 / 토마토 파스타 / 카르보나라, 각 `🔖`) → TabBar.
  - **web 아웃라인**: 크롬(`🔒 …/feed/search?q=김치`) → 공통 헤더 → 브레드크럼("레시피 › 검색" `다시 검색`) / "'김치' 검색 결과 28건" `#고단백` → `필터 ▾` `🔍` `정렬 최신순 ▾` → 영상 결과 카드(찌개 정식 `@chef_jun · 420kcal · 20분` / 참치 죽 `@morning_eats · 300kcal · 18분` / 리조또 `@fusion · 470kcal · 20분` …).
  - **인터랙티브(tap)**: app — `‹` / 결과 카드 6 / TabBar. web — nav·검색·필터·정렬 / 결과 카드.
- **구현 매핑**:
  - **가져갈 영역**: 결과 카드 그리드 + 검색 결과 카운트 + FilterBar + 무한 스크롤.
  - **frontend 경로**: 뷰 `FeedSearchPage.vue`(feedSearch 공유) · 컴포저블 `useRecipeList` · API `recipeService.searchRecipes` · 컴포넌트 `RecipeCard.vue`·`RecipeFilterBar.vue`.
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] **별도 화면 미구현** — 프로토타입은 독립 결과 화면(`FeedSearchV3`/`WebSearchResultsV1`)이나 구현은 feedSearch 페이지에 결과 통합(별도 라우트 없음). ~~결과 룩이 검색-전과 동일~~ → **개선**: 결과 상태에서 풀폭 FeedPage 동일 구조('X' 검색 결과 N건 + 태그칩 행 + dropdown 필터 + `grid-cols-2→md:3→lg:4`).
    - [LAYOUT] 웹 브레드크럼("레시피 › 검색")·결과 카드의 작성자/조회수 메타 표현 미반영(`RecipeCard` 공용).
    - [FUNCTIONAL] 정렬: 프로토타입 인기순/최신순 → 구현은 feed 와 동일 정렬셋(최신순/저장많은순/조리시간짧은순).

---

### recommend — 요리 추천

- **prototype.id**: `recommend`
- **prototype label**: 요리 추천
- **app component**: `RecommendV1` (ROUTES `app`)
- **web component**: `WebV6` (ROUTES `web`)
- **vue file**: `frontend/src/features/recommend/pages/RecommendPage.vue` ✅ · `features/recipe/components/RecipeCard.vue`(통일) · `components/NutritionBalanceCard.vue`
- **route**: `/recommend` (`name: recommend`, `meta.chrome` · `tab: 'recommend'`). TabBar [추천] 진입 정상 — dead-link 해소.
- **transitions**:
  - → [detail](#detail) — 추천 카드 탭 → `/recipes/:id` (`recipe-detail`)
  - (프로토타입 ROUTES `to`: `detail`)
- **behavior**: AI 영양 분석 배너(✨ AI · 진단 문구 · 추천 키워드 칩) + "이번 주 영양 밸런스"(웹 전용 · progress bar) + 추천 영상 그리드(앱 2열 · 웹 3열). 조리시간(15/30/60분 이하 단일)·난이도(복수, `single-difficulty`) 필터 + 최신순/저장 많은 순/조리시간 짧은 순 정렬(`RecipeFilterBar` 재사용, `show-sort`). 필터·정렬 변경 시 첫 페이지 재요청(`reload`), 추가 로드는 `더 보기`(cursor `loadMore`). 카드 탭 → 실제 `/recipes/:id` 상세. 데이터는 `recommendationService`(`GET /recommendations` · `/recommendations/keywords`).
- **QA TODO**:
  - 로딩·빈 목록·오류 및 재시도 ✅ — "맞춤 추천을 준비하는 중…" / "추천을 불러오지 못했습니다."(다시 시도) / "조건에 맞는 추천이 없어요."(초기화)
  - 인사이트 부분 실패 ✅ — 추천 목록 유지, "AI 분석을 불러오지 못했어요."(분석 다시 시도)
  - 정렬·조리시간·단일 난이도 필터 ✅ · 더 보기 cursor 페이지네이션 ✅ · 실제 레시피 상세 이동 ✅
  - **반영=실동작 + FE 선반영** — FE◐ · BE✅(부분). 추천 목록·키워드·인사이트는 실 BE(`RecommendationController`·`RecommendationKeywordService`·GMS AI) 실재. 단 `/recommendations`는 `sort` 미수용(딥딧/인기순 고정), `/recommendations/keywords`는 `balance` 미반환 → **정렬·영양 밸런스는 FE 선반영 + MSW 반영, 백엔드 sort·balance는 후속 이슈.** 실 응답에 balance 없으면 카드 graceful 숨김(`v-if`). `canUseDevelopmentFallback`(DEV 404→`GET /recipes`)은 안전망.
- **구조 요약** (추출 `docs/prototype/structure/recommend.json` · 캡처 `captures/recommend-{app,web}.png`):
  - **app 아웃라인**: 상태바 → "요리 추천 · 최근 식단 분석 기반" `🔍` → "✨ AI 지난 7일 분석" — **단백질이 부족**해요, 오늘 저녁엔 **고단백 한식** 추천 → 추천 키워드(`#고단백 #연어 #두부요리 #15분 요리 #한식 #저칼로리`) → `필터` · `정렬 최신순 ▾` → 영상 그리드(2열) → `더 보기` → TabBar.
  - **web 아웃라인**: 크롬(`🔒 …/recommend`) → 공통 헤더 → "요리 추천 · 최근 7일 식단 + 저장 영상 분석 기반" → "✨ 내 영양소 기준" 탭 → 좌 aside(✨ AI 영양분석 진단·키워드 + "이번 주 영양 밸런스" 단백질 62%·식이섬유 78%·오메가-3 40%·비타민D 110%) + 우 "당신을 위한 추천 총 N개" · `필터 ▾` `정렬` + 영상 그리드(3열) → `더 보기`.
  - **인터랙티브(tap)**: app — `🔍` / 필터 / 정렬 / 추천 카드 / 더 보기 / TabBar. web — 헤더 / 필터·정렬 / 추천 카드 / 더 보기.
- **구현 매핑**:
  - **가져갈 영역**: 영양 진단 배너 + 추천 키워드 칩 + 이번 주 영양 밸런스(웹) + 추천 영상 그리드 + 필터/정렬(`RecipeFilterBar` 재사용) + cursor 더 보기.
  - **frontend 경로**: 뷰 `features/recommend/pages/RecommendPage.vue` · API `features/recommend/api.ts`(`recommendationService.getRecommendations`·`getInsight`) · 컴포넌트 `features/recipe/components/RecipeCard.vue`·`features/recommend/components/NutritionBalanceCard.vue` · 필터 `features/recipe/components/RecipeFilterBar.vue`(`show-sort`) · 리스트 `useRecipeList`/`useCursorList`.
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] **번호식 페이지네이션 → `더 보기`(cursor)** — 프로토타입 "← 이전/다음 →"·"1 2 3 4"는 cursor BE와 불일치, load-more 채택.
    - [VISUAL] **"이번 주 영양 밸런스" 웹 전용** — 모바일(앱 프레임)은 프로토타입대로 미표시(`hidden md:block`).
    - [FUNCTIONAL] **BE sort·balance 미지원** — 실 `/recommendations`는 `sort` 미수용, `/recommendations/keywords`는 `balance` 미반환. 정렬·영양 밸런스는 FE/MSW 선반영, **백엔드 후속**. (추천 목록·키워드·인사이트 자체는 실 BE 동작.)
    - [LAYOUT] 웹 split 미구현 공통 델타(좌 aside + 우 그리드의 단일 반응형 레이아웃으로 근사).

---

### detail — 영상/레시피 상세

- **prototype.id**: `detail`
- **prototype label**: 영상/레시피 상세
- **app component**: `DetailV1` (ROUTES `app`)
- **web component**: `WebV3` (ROUTES `web`)
- **vue file**: `frontend/src/features/recipe/pages/RecipeDetailPage.vue` ✅
- **route**: `/recipes/:id` (`name: recipe-detail`, `props: true`)
- **transitions**:
  - ↔ [detailChapter](#detailchapter) · [detailNutrition](#detailnutrition) — 동일 화면 내 서브 탭(로컬 `tab` ref, 라우트 아님 — B2-3)
  - → [chatbot](#chatbot) — 우하단 FAB `💬` → `/recipes/:id/chat`(`name: recipe-chat`)
  - ← [feed](#feed) / [feedSearch](#feedsearch) — 뒤로 가기
  - (프로토타입 ROUTES `to`: `detailChapter` · `detailNutrition` · `chatbot`)
- **behavior**: 영상 플레이어(youtube-nocookie embed, `embedUrl(videoId, startSec)` src 교체 방식 seek — IFrame API 미사용) + 탭 3종(레시피·따라 만들기·영양, 로컬 `tab` ref). 저장은 `🍴 레시피 저장`(aria-pressed 토글) → `POST/DELETE /recipes/{id}/save` 응답(`is_saved`·`save_count`)으로 갱신(저장수는 제목행 `🔖` pill), `saving` 가드. `↗ 공유`는 Web Share API → URL 클립보드 폴백. 제목행 메타줄(`{내가 올린 영상|업로더} · mm:ss`)·영양 칩(kcal·단백·분, 웹 +난이도)·`✨ AI 요약` 배너(`DetailRecipeTab`) #28 정합. 소유자(is_owner) 액션(✎수정 준비중·🗑삭제)은 모바일 헤더 teleport+웹 본문 인라인. 비숫자 id(`/recipes/foo`)는 API 호출 없이 notfound. `/recipes/:id` 는 같은 컴포넌트 재사용 → raw param(`props.id`) watch + seq 가드로 stale 응답·헤더 title 복구.
- **QA TODO**:
  - 404·서버 오류 ✅ — "찾을 수 없어요"(피드 복귀) / "불러오지 못했습니다"(다시 시도) 분기
  - 비정상 id ✅ — 비숫자 id 는 404 동급
  - 저장 실패 ✅ — 기존 상태 유지, 재클릭 재시도 · param 변경 race 차단(`targetId` 검증)
  - cross-page ✅ — feed/search query 복원(2026-06-12 실 BE E2E), ⚠ 스크롤 위치 미복원(`<KeepAlive>` followup B2-2)
  - **반영=실동작** — `GET /recipes/:id`·`POST/DELETE /recipes/:id/save`(`RecipeController`·`SavedRecipeController`) 실재.
- **구조 요약** (추출 `docs/prototype/structure/detail.json` · 캡처 `captures/detail-{app,web}.png`):
  - **app 아웃라인**: `←` → 영상 플레이어(`▶`) → "닭가슴살 데리야끼 덮밥" `🔖 142` · 집밥백선생 · 4:32 · 조회 12.4만 · 480 kcal · 단백 32g · 15분 → `🔖 레시피 저장` · `↗ 공유` → 탭(`레시피` · `따라 만들기` · `영양`) → ✨ AI 요약(재료 1인분 · 만드는 법 1~4) → `💬 츄츄츄` FAB.
  - **web 아웃라인**: 공통 헤더 → "레시피 / 한식" → 좌 영상 + 우 정보(동일 메타 · 난이도: 쉬움) → 동일 탭 + 재료/만드는 법.
  - **인터랙티브(tap)**: app — `←` / 저장 / 공유 / 탭 3 / `💬 츄츄츄`. web — 헤더 / 저장 / 공유 / 탭 3 / 챗봇.
- **구현 매핑**:
  - **가져갈 영역**: 영상 iframe + 저장 토글(♥/♡ + count) + YouTube 외부 링크 + 탭 3 + 챗봇 FAB.
  - **frontend 경로**: 뷰 `RecipeDetailPage.vue` · 탭 `pages/detail/{DetailRecipeTab,DetailChapterTab,DetailNutritionTab}.vue` · API `recipeService.getRecipeDetail`·`postSave`/`deleteSave`·`getChapters` · 유틸 `features/recipe/youtube`(`extractYoutubeId`·`embedUrl`) · 헤더 `useAppHeader.setTitle` · 컴포넌트 `shared/design-system`(`Fab`·`Button`).
  - **프로토타입 대비 델타**:
    - [LAYOUT] ~~웹 split(좌 영상 / 우 정보) 미구현(단일 반응형 컬럼 `max-w-screen-md`).~~ **#43 구현 완료**: `lg:grid-cols-[minmax(0,1.5fr)_minmax(0,1fr)] lg:gap-6`, 좌=영상+메타+액션, 우=탭+내용. `lg:max-w-screen-xl`로 확장.
    - [IMPROVE] `↗ 공유` Web Share API → URL 클립보드 폴백 구현(#28, 외부 링크는 제거).
    - [FUNCTIONAL] `✨ AI 요약` 배너 + "재료 (1인분)"·"만드는 법" 라벨 구현(#28, `DetailRecipeTab`).
    - [LAYOUT] 소유자 액션은 모바일 헤더 우측 teleport·웹 본문 인라인(#app-header-slot이 md:hidden, #28).

---

### detailChapter — 따라 만들기 탭

- **prototype.id**: `detailChapter`
- **prototype label**: └ 따라 만들기 탭
- **app component**: `DetailChapterV1` (ROUTES `app`)
- **web component**: `WebDetailChapter` (ROUTES `web`)
- **vue file**: `frontend/src/features/recipe/pages/detail/DetailChapterTab.vue` ✅
- **route**: `/recipes/:id` 내 서브 탭(라우트 없음)
- **transitions**:
  - ↔ [detail](#detail) · [detailNutrition](#detailnutrition) — 동일 화면 서브 탭
  - 챕터 클릭 → 영상 seek(부모 `startSec` ← `@seek` emit, embed `?start=` src 교체)
  - (프로토타입 ROUTES `to`: `detail` · `detailNutrition`)
- **behavior**: 탭 첫 진입 시 부모(`RecipeDetailPage`)가 `GET /recipes/{id}/chapters` lazy 로드(`reqId` 캡처로 param 변경 race 차단). 안내문 + 챕터 리스트(썸네일·시점·제목, #28) → 클릭 시 `seek(sec)` emit → 부모가 `startSec` 갱신 → embed src 교체(해당 시점부터 재생). 부모 `startSec` 를 `current-start-sec` 로 받아 `start_sec ≤ cur < end_sec` 구간을 `▶ 재생중` 강조(#28). 같은 챕터 연속 클릭은 src 불변으로 무동작.
- **QA TODO**:
  - 로딩/빈/실패 ✅ — "불러오는 중…" / "아직 챕터가 준비되지 않았어요" / "불러오지 못했습니다"(탭 재진입 재시도 시 `chaptersError` 초기화)
  - seek ✅ — 챕터 클릭 시 해당 시점 재생(2026-06-12 실 영상 E2E)
  - **반영=실동작** — `GET /recipes/:id/chapters`(`RecipeController`) 실재.
- **구조 요약** (추출 `docs/prototype/structure/detailChapter.json` · 캡처 `captures/detailChapter-{app,web}.png`):
  - **app 아웃라인**: `←` → 영상(재생중 `▶ CH 2. 팬에 노릇하게 굽기 0:38 / 4:32`) → 레시피 메타 → `🔖 레시피 저장` · `↗ 공유` → 탭 → "챕터를 탭하면 위 영상이 해당 구간으로 이동해요" → 챕터(`0:15` 1. 닭가슴살 손질+양념 / `1:20` 2. 팬에 노릇하게 굽기 `▶ 재생중` / `2:45` 3. 소스 졸이기 / `3:40` 4. 마무리) → `💬 츄츄츄`.
  - **web 아웃라인**: 공통 헤더 → 좌 영상(네이티브 컨트롤 `⏸ ⏭ ⚙ ⛶`, 챕터 마커 `1:20 2:45 3:40`) → 우 "챕터를 클릭하면 왼쪽 영상이 …" + 동일 챕터 4.
  - **인터랙티브(tap)**: app — `←` / 저장 / 공유 / 탭 3 / 챕터 4. web — + 영상 컨트롤·챕터 마커.
- **구현 매핑**:
  - **가져갈 영역**: 챕터 리스트(시점·제목) + 영상 seek 연동.
  - **frontend 경로**: 뷰 `pages/detail/DetailChapterTab.vue`(props `chapters`·`error`, emit `seek`) · 부모 `recipeService.getChapters` · 유틸 `youtube.embedUrl`(startSec).
  - **프로토타입 대비 델타**:
    - [LAYOUT] 웹 split(좌 영상 / 우 챕터) 미구현(단일 컬럼).
    - [FUNCTIONAL] 영상 네이티브 컨트롤(`⏸⏭⚙⛶`)·챕터 마커 대신 src 교체 seek(IFrame API 미사용).

---

### detailNutrition — 영양 탭

- **prototype.id**: `detailNutrition`
- **prototype label**: └ 영양 탭
- **app component**: `DetailNutritionV1` (ROUTES `app`)
- **web component**: `WebDetailNutrition` (ROUTES `web`)
- **vue file**: `frontend/src/features/recipe/pages/detail/DetailNutritionTab.vue` ✅
- **route**: `/recipes/:id` 내 서브 탭(라우트 없음)
- **transitions**:
  - ↔ [detail](#detail) · [detailChapter](#detailchapter) — 동일 화면 서브 탭
  - (프로토타입 ROUTES `to`: `detail` · `detailChapter`)
- **behavior**: 상세 응답 `nutrition`(props) 소비 — "1인분 영양성분" 표(라벨/값+단위/막대/%) + "1일 권장량 대비 %", null 은 `—`. % 는 식약처 1일 영양성분 기준치(kcal2000·탄324·단55·지54) 클라 계산·최고 % accent 막대(#28). ⚠ **스펙-API 드리프트**: 원 명세의 미량성분·`base_amount_g` 기준 grams 편집 재계산은 BE 상세 응답에 데이터가 없어 미구현(BE 확장 시 재계산 UI 추가; 현재는 "AI 분석 추정치" 안내로 대체).
- **QA TODO**:
  - null 필드 ✅ — kcal·탄단지 null 이면 `—`(레이아웃 유지)
  - **반영=실동작** — 상세 응답 `nutrition`(`GET /recipes/:id`, `RecipeController`) 실재.
- **구조 요약** (추출 `docs/prototype/structure/detailNutrition.json` · 캡처 `captures/detailNutrition-{app,web}.png`):
  - **app 아웃라인**: `←` → 영상 플레이어 → 레시피 메타(480 kcal · 단백 32g · 15분) → `🔖 레시피 저장` · `↗ 공유` → 탭 → "1인분 영양성분 · 1일 권장량 대비 %"(칼로리 480kcal 24% / 탄수 52g 17% / 단백 32g 58% / 지방 14g 22%) → "* 성인 1일 권장량(2,000kcal) 기준" → `💬 츄츄츄`.
  - **web 아웃라인**: 공통 헤더 → "레시피 / 한식" → 좌 영상 + 우 정보(난이도: 쉬움) → 동일 영양성분 표.
  - **인터랙티브(tap)**: app — `←` / 저장 / 공유 / 탭 3. web — 헤더 / 저장 / 공유 / 탭 3.
- **구현 매핑**:
  - **가져갈 영역**: kcal·탄단지 표 + 1일 권장량 % + 안내 문구.
  - **frontend 경로**: 뷰 `pages/detail/DetailNutritionTab.vue`(props `nutrition`).
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] **1일 권장량 대비 % 막대 구현(#28)** — 식약처 RDA 클라 계산. **미량성분·grams 편집 재계산은 미구현** — BE 응답에 `base_amount_g`·미량성분 부재.
    - [LAYOUT] 웹 split 미구현(단일 컬럼).

---

### chatbot — 츄츄츄 챗봇

- **prototype.id**: `chatbot`
- **prototype label**: └ 츄츄츄 챗봇
- **app component**: `ChatbotV1` (ROUTES `app`)
- **web component**: `ChatbotWebV1` (ROUTES `web`)
- **vue file**: `frontend/src/features/chatbot/pages/ChatbotPage.vue` ✅
- **route**: `/recipes/:id/chat` (`name: recipe-chat`, `props: true`)
- **transitions**:
  - ← [detail](#detail) — 상세 우하단 FAB `💬` 진입 · 뒤로 복귀
  - (프로토타입 ROUTES `to`: `detail`)
- **behavior**: 메시지 입력 + AI 응답(**단건 동기 JSON** — 백엔드 스트리밍 미구현, 토큰 스트리밍 범위 외). 세션 = (user, recipe) get-or-create(`POST /recipes/:id/chat`), 내역은 cursor 로 과거를 위로 로드(`GET /chat/sessions/:id/messages`), 전송(`POST /chat/sessions/:id/messages`). `useChatSession` 컴포저블. 상태: 입력중 / 응답 대기(타이핑 인디케이터) / 오류 / 재시도.
- **QA TODO**:
  - 빈 세션 ✅ — "이 레시피에 대해 무엇이든 물어보세요" 빈 상태
  - 로딩/에러 ✅ — 초기 진입 로딩 / 세션·내역 실패 시 "다시 시도"
  - 길이 제한 ✅ — content 2000자 초과·공백 차단(BE `@Size(max=2000)` 일치), 카운터
  - 전송 실패 ✅ — 502/네트워크 시 failed 표시 + 재시도(BE 미저장 → 중복 없음), 409(처리중) 분류
  - 동시 전송 ✅ — 전송 중 입력기 비활성(single-flight)
  - 세션 복원 ✅ — 재진입 시 내역 복원, `recipeId` 전환 시 교차 세션 격리
  - **반영=실동작** — `POST /recipes/:id/chat`·`GET/POST /chat/sessions/:id/messages`(`ChatSessionController`·`ChatMessageController`) 실재.
- **구조 요약** (추출 `docs/prototype/structure/chatbot.json` · 캡처 `captures/chatbot-{app,web}.png`):
  - **app 아웃라인**: `‹` `💬 츄츄츄` "닭가슴살 데리야끼 · 영상 도우미" `🗑 삭제` → 대화(인사 "안녕하세요! 츄츄츄예요 🍳 …" + 유저 질문 / `💬` AI 응답 버블 교차) → 입력 "영상에 대해 물어보세요…" `↑`.
  - **web 아웃라인**: 레시피 상세 위 오버레이 패널(`×` 닫기) — 동일 대화 + 입력.
  - **인터랙티브(tap)**: app — `‹` / `🗑 삭제` / 전송 `↑`. web — `×` 닫기 / 삭제 / 전송.
- **구현 매핑**:
  - **가져갈 영역**: 메시지 리스트(유저/AI 버블) + 입력 컴포저(전송·카운터) + 세션 헤더.
  - **frontend 경로**: 뷰 `features/chatbot/pages/ChatbotPage.vue` · 컴포저블 `features/chatbot/composables/useChatSession.ts` · API `chatbotService.getOrCreateSession`·`getMessages`·`sendMessage`.
  - **프로토타입 대비 델타**:
    - [LAYOUT] 웹: 프로토타입은 상세 위 **오버레이 패널**이나 구현은 전용 라우트 전체 페이지(`/recipes/:id/chat`).
    - [FUNCTIONAL] **세션 삭제(`🗑`) 미반영** — 챗 삭제 BE 엔드포인트 부재(프로토타입 표현).

---

## 보존 목록 — IMPROVE 역행 금지

> 아래 항목은 **보안·비즈니스 결정·#28 실 구현 반영**으로 F5 캡처 대비 의도적으로 다르게 구현된 것이다. 정합 작업(#41~#44)에서 **캡처로 되돌리거나 삭제하지 말 것**. 권위 출처 = 에픽 #41 본문.

| # | 화면 | 설명 | 근거 | 위치 |
|---|------|------|------|------|
| ⑥ | `detail` | **공유 Web Share API → URL 클립보드 폴백** — 외부 링크 제거 동반(#28). 프로토타입의 단순 `↗ 공유`를 Web Share API + 폴백으로 대체 | 플랫폼별 공유 API 표준화·외부 링크 노출 제거(#28) | 델타 불릿 `[IMPROVE]` 표시됨 |
