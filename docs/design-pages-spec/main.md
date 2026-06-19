# 페이지 명세 — MAIN

기반 프로토타입: `docs/prototype/냠냠 프로토타입 (F5 디자인) · standalone.html`

## 프로토타입 진입 방법

1. `docs/prototype/냠냠 프로토타입 (F5 디자인) · standalone.html` 을 브라우저로 연다.
2. 좌측 사이드바에서 라벨 클릭, 또는 콘솔에서 `window.__navTo('<route.id>')` 실행.
3. 모바일 프레임(앱) + 웹 프레임이 좌우 동시 렌더. 📱 표시는 앱 전용 (웹 프레임 없음).

---

### home — 홈 · 대시보드

- **prototype.id**: `home`
- **prototype label**: 홈 · 대시보드 (F5)
- **app component**: `AppF5`
- **web component**: `WebF5`
- **vue file**: `frontend/src/features/home/pages/HomePage.vue` ✅
- **route**: `/home`
- **transitions**:
  - → [fabPicker](#fabPicker) — 하단 accent FAB 탭 (앱)
  - → [capture1](capture.md#capture1) — 미기록 끼니 ＋ 기록 / FAB [끼니 기록]
  - → [recommend](#recommend) — 바텀탭 [추천] · 상단 nav
  - → [feed](#feed) — 바텀탭 [레시피]
  - → [mypage](my.md#mypage) — 바텀탭 [마이]
  - → [story](../design-pages-spec/story.md#story) — ＋ 스토리 만들기
- **behavior**: 모바일: 상단 인사 + 영양 도넛 + 끼니 타임라인 카드 + TabBar(4탭) + accent FAB. 웹: 좌측 nav + 상단 검색 + 2-column(영양 합계/추세 / 타임라인 + AI 추천). 미기록 끼니에 ＋ 기록 액션.
- **QA TODO**:
  - ✅ 로딩 상태 (isLoading 분기 + 스켈레톤/텍스트)
  - ✅ 빈 끼니 상태 (0건 빈 상태 + 기록 유도)
  - ✅ 도넛 재계산 (`GET /me` 목표 + 끼니 합산, null 방어)
  - ✅ 타임라인 카드 — 사진 썸네일(photoUrl, null 시 미표시) + 끼니 라벨 + 카드 탭→`/meals/:id` 상세 이동. 음식명은 목록 API 미제공(이슈 #11)으로 상세 이동 후 확인.
  - ⬜ 날짜 이동 — 이슈 #4 범위 외, 추후 작업
  - ⬜ 주간 추세·저녁 추천·최근 7일 — `/summaries`·`/recommendations` 백엔드 구현 시 배선

---

### fabPicker — FAB 탭 시 선택 시트 📱

- **prototype.id**: `fabPicker`
- **prototype label**: └ FAB 탭 시 선택 시트
- **app component**: `FabPickerV1`
- **web component**: _(앱 전용)_
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: BottomSheet 안에 "끼니 기록" / "스토리 만들기" 2개 액션. 백드롭/ESC 닫기. 웹은 상단 ＋ 끼니 기록 / ＋ 스토리 만들기 버튼으로 대체.
- **QA TODO**: (페이지 PR 에서 채움)

---

### feed — 레시피

- **prototype.id**: `feed`
- **prototype label**: 레시피
- **app component**: `FeedV1`
- **web component**: `WebV2`
- **vue file**: `frontend/src/features/recipe/pages/FeedPage.vue` ✅
- **route**: `/feed`
- **transitions**:
  - → [feedSearch](#feedSearch) — 상단 검색 버튼
  - → [detail](#detail) — 카드 탭
- **behavior**: 태그 + 난이도(복수 선택) + 조리시간(15/30/60분 이하 단일 선택) 필터와 최신순/저장 많은 순/조리시간 짧은 순 정렬. 필터 간 AND, 난이도 내부 OR, 태그 내부 AND. 무한 스크롤 카드 그리드와 cursor 페이지네이션(`?cursor=&limit=`). 앱·웹은 같은 API를 사용하고 화면 폭에 따라 카드 열 수만 조절(단일 반응형 레이아웃, `grid-cols-2 → md:3 → lg:4`). 상단 검색 진입. **필터·정렬 상태는 라우트 query가 단일 진실 소스**(B2-3 가이드 — `?tags=&difficulties=&max_minutes=&sort=`, 기본값 생략) → 뒤로가기·새로고침 복원이 store 없이 해결.
- **QA TODO**:
  - 목록 로딩/빈/에러 상태 ✅ — `aria-live="polite"` 영역, 에러 시 "다시 시도" 버튼. reload 실패 시 이전 필터의 stale 목록을 비워 에러를 드러냄(조용한 실패 방지)
  - 무한 스크롤 ✅ — IntersectionObserver 센티널 + next_cursor, single-flight·stale 응답 폐기(요청 시퀀스 id) 가드
  - ⚠ 백엔드 버그: `?tags=` 필터가 500(`RecipeMapper.xml`의 `#{tags.size}` — MyBatis가 List `size` 프로퍼티 해석 불가). 프런트는 에러 상태로 우아하게 처리, 백엔드 수정 후 E2E 재확인 필요
  - 비로그인 공개 탐색: 백엔드 GET은 permitAll이지만 프런트 가드는 feed를 로그인 뒤에 둠(flowchart상 홈 허브 진입). 공유 링크·익명 탐색 허용 여부는 **제품 결정 필요** — 허용 시 PUBLIC_ROUTES 또는 route meta 예외 처리

---

### feedSearch — 검색 (앱+웹)

- **prototype.id**: `feedSearch`
- **prototype label**: └ 검색 (앱+웹)
- **app component**: `FeedSearchV1`
- **web component**: `WebSearchV1`
- **vue file**: `frontend/src/features/recipe/pages/FeedSearchPage.vue` ✅
- **route**: `/feed/search`
- **transitions**:
  - → [detail](#detail) — 결과 카드 탭
  - → [feed](#feed) — 뒤로 가기 · 인기 태그 칩(`/feed?tags=`) · 빈 결과 복귀 버튼
- **behavior**: 제목 검색 Input + 실제 공개 레시피 제목 자동완성(최대 5개, 동일 제목 공개 레시피 수 표시) + 관련 태그 + 인기 태그. 입력 디바운스 300ms. 자동완성 선택 또는 검색 실행 후 해당 문구를 포함하는 레시피 카드 목록 표시(검색어는 `?q=`가 진실 소스). 검색과 태그·난이도·조리시간 필터 및 정렬을 동시에 적용(feed와 FilterBar 공유, 태그 칩은 related_tags 우선). 빈 결과 → 안내 + 피드 복귀 버튼(_recommend 구현 시 추천 영상 유도로 연결_).
- **QA TODO**:
  - blank 입력 ✅ — 백엔드가 blank q를 400 처리하므로 suggestions 호출 억제 + 보류 중 디바운스 폐기 + 기존 제안 초기화
  - 제안 stale 응답 ✅ — 시퀀스 가드로 입력이 바뀐 뒤 도착한 제안 폐기, 방금 제출한 검색어는 재제안 안 함(드롭다운 재출현 방지)
  - 검색 실패 ✅ — 에러 문구 + 다시 시도, 자동완성 실패는 조용히 무시(검색 자체는 가능)

---

### recommend — 요리 추천

- **prototype.id**: `recommend`
- **prototype label**: 요리 추천
- **app component**: `RecommendV1`
- **web component**: `WebV6`
- **vue file**: `frontend/src/features/recommend/pages/RecommendPage.vue` ✅
- **route**: `/recommend`
- **behavior**: 최근 식단 기반 AI 영양 분석·추천 키워드·주간 영양 밸런스와 추천 영상 목록. 모바일은 2열 6개, 웹은 3열 9개 단위 페이지네이션. 조리시간(15/30/60분 이하 단일)·난이도(복수) 필터와 최신순/저장 많은 순/조리시간 짧은 순 정렬. 카드 탭 시 실제 `/recipes/:id` 상세로 이동한다.
- **QA TODO**: ✅ 로딩·빈 목록·오류 및 재시도 / ✅ 정렬·조리시간·복수 난이도 필터 / ✅ 모바일 6개 페이지 이동 / ✅ 실제 레시피 상세 이동 / ⚠ `/recommendations`·`/recommendations/keywords` 백엔드 미구현 동안 개발 환경에서 `GET /recipes` 대체

---

### detail — 영상/레시피 상세

- **prototype.id**: `detail`
- **prototype label**: 영상/레시피 상세
- **app component**: `DetailV1`
- **web component**: `WebV3`
- **vue file**: `frontend/src/features/recipe/pages/RecipeDetailPage.vue` ✅
- **route**: `/recipes/:id`
- **transitions**:
  - ↔ [detailChapter](#detailChapter) · [detailNutrition](#detailNutrition) — 동일 화면 내 서브 탭(로컬 상태, 라우트 아님 — B2-3 가이드)
  - ← [feed](#feed) / [feedSearch](#feedSearch) — 뒤로 가기
- **behavior**: 영상 플레이어(youtube-nocookie embed, `src` 교체 방식 seek — IFrame API 미사용, 잦은 seek UX가 필요해지면 전환 검토) + 탭 3종(레시피·따라 만들기·영양). 저장 토글 → `POST/DELETE /recipes/{id}/save` 응답(`is_saved`·`save_count`)으로 상태 갱신, 요청 중 중복 클릭 가드. "YouTube에서 보기" 외부 링크 상시 표기(임베드 불가 영상 fallback). 챗봇 진입은 우하단 FAB → `/recipes/:id/chat`.
- **QA TODO**:
  - 404·서버 오류 ✅ — "찾을 수 없어요"(피드 복귀) / "불러오지 못했습니다"(다시 시도) 분기
  - 비정상 id ✅ — `/recipes/foo` 같은 비숫자 id는 API 호출 없이 404 동급 처리
  - 저장 실패 ✅ — 기존 상태 유지, 재클릭으로 재시도
  - cross-page(흐름 QA, 2026-06-12 실 백엔드 E2E):
    - feed 필터 → 검색 진입 시 필터는 승계하지 않음(검색은 독립 컨텍스트로 시작) — 의도된 명세
    - search → detail → 뒤로: `?q=` 복원·결과 재조회·입력값 복원 확인 ✅
    - feed → detail → 뒤로: 필터·정렬 query 복원 확인 ✅ · ⚠ 스크롤 위치는 미복원 — 목록이 비동기 재조회라 savedPosition 적용 시점에 페이지 높이가 부족(브라우저가 0으로 클램프). `<KeepAlive>` 도입이 후속 과제(_followup B2-2)
    - 실패 시 중단 ✅ — 목록/검색/상세 각 단계 에러 상태에서 다음 단계 진입 경로 없음(카드 미렌더)

---

### detailChapter — 따라 만들기 탭

- **prototype.id**: `detailChapter`
- **prototype label**: └ 따라 만들기 탭
- **app component**: `DetailChapterV1`
- **web component**: `WebDetailChapter`
- **vue file**: `frontend/src/features/recipe/pages/detail/DetailChapterTab.vue` ✅
- **route**: `/recipes/:id` 내 서브 탭(라우트 없음)
- **behavior**: 챕터 리스트(시점·제목). 탭 첫 진입 시 `GET /recipes/{id}/chapters` lazy 로드. 챕터 탭 → 영상 seek(embed `?start=&autoplay=1` src 교체).
- **QA TODO**:
  - 로딩/빈/실패 상태 ✅ — "불러오는 중…" / "아직 챕터가 준비되지 않았어요" / "불러오지 못했습니다"
  - seek ✅ — 챕터 클릭 시 해당 시점부터 재생(2026-06-12 실 영상 E2E). 같은 챕터 연속 클릭은 src 불변으로 무동작(수용)

---

### detailNutrition — 영양 탭

- **prototype.id**: `detailNutrition`
- **prototype label**: └ 영양 탭
- **app component**: `DetailNutritionV1`
- **web component**: `WebDetailNutrition`
- **vue file**: `frontend/src/features/recipe/pages/detail/DetailNutritionTab.vue` ✅
- **route**: `/recipes/:id` 내 서브 탭(라우트 없음)
- **behavior**: kcal·탄단지 표시(상세 응답 `nutrition` 소비, null은 `—`). ⚠ **스펙-API 드리프트**: 원 명세의 미량성분·`base_amount_g` 기준 grams 재계산은 백엔드 상세 응답에 해당 데이터가 없어 구현 불가 — 백엔드 확장 시 재계산 UI를 추가한다(현재는 "AI 분석 추정치" 안내 문구로 대체).
- **QA TODO**:
  - null 필드 ✅ — kcal·탄단지 null이면 `—` 표기(레이아웃 유지)

---

### chatbot — 츄츄츄 챗봇

- **prototype.id**: `chatbot`
- **prototype label**: └ 츄츄츄 챗봇
- **app component**: `ChatbotV1`
- **web component**: `ChatbotWebV1`
- **vue file**: `frontend/src/features/chatbot/pages/ChatbotPage.vue` ✅
- **route**: `/recipes/:id/chat`
- **behavior**: 메시지 입력 + AI 응답(**단건 동기 JSON** — 백엔드 스트리밍 미구현, 토큰 스트리밍은 범위 외). 상태: 입력중/응답 대기중(타이핑 인디케이터)/오류/재시도. 세션은 (user,recipe) get-or-create, 내역은 cursor로 과거를 위로 로드. 진입은 상세 화면 우하단 FAB.
- **QA TODO**:
  - 빈 세션 ✅ — "이 레시피에 대해 무엇이든 물어보세요" 빈 상태
  - 로딩/에러 ✅ — 초기 진입 로딩 / 세션·내역 실패 시 "다시 시도"
  - 길이 제한 ✅ — content 2000자 초과·공백 전송 차단(백엔드 `@Size(max=2000)` 일치), 입력기 카운터
  - 전송 실패 ✅ — 502/네트워크 시 메시지 failed 표시 + 재시도(백엔드 미저장 → 중복 없음), 409(처리중) 분류
  - 동시 전송 ✅ — 전송 중 입력기 비활성(single-flight, 409 사전 차단)
  - 세션 복원 ✅ — 재진입 시 대화 내역 복원, recipeId 전환 시 교차 세션 격리(통합 테스트)
