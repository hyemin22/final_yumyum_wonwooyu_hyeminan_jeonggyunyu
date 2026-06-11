# 페이지 명세 — MAIN

기반 프로토타입: `docs/prototype/f5-standalone.html`

## 프로토타입 진입 방법

1. `docs/prototype/f5-standalone.html` 을 브라우저로 연다.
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
- **QA TODO**: (페이지 PR 에서 채움 — 로딩 상태, 빈 끼니 상태, 날짜 이동, 도넛 재계산)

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
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 태그 + 난이도(복수 선택) + 조리시간(15/30/60분 이하 단일 선택) 필터와 최신순/저장 많은 순/조리시간 짧은 순 정렬. 필터 간 AND, 난이도 내부 OR, 태그 내부 AND. 무한 스크롤 카드 그리드와 cursor 페이지네이션(`?cursor=&limit=`). 앱·웹은 같은 API를 사용하고 화면 폭에 따라 카드 열 수만 조절. 상단 검색 진입.
- **QA TODO**: (페이지 PR 에서 채움)

---

### feedSearch — 검색 (앱+웹)

- **prototype.id**: `feedSearch`
- **prototype label**: └ 검색 (앱+웹)
- **app component**: `FeedSearchV1`
- **web component**: `WebSearchV1`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 제목 검색 Input + 실제 공개 레시피 제목 자동완성(최대 5개, 동일 제목 공개 레시피 수 표시) + 관련 태그 + 인기 태그. 입력 디바운스 300ms. 자동완성 선택 또는 검색 실행 후 해당 문구를 포함하는 레시피 카드 목록 표시. 검색과 태그·난이도·조리시간 필터 및 정렬을 동시에 적용. 빈 결과 → 추천 영상으로.
- **QA TODO**: (페이지 PR 에서 채움)

---

### recommend — 요리 추천

- **prototype.id**: `recommend`
- **prototype label**: 요리 추천
- **app component**: `RecommendV1`
- **web component**: `WebV6`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 오늘 부족 영양 기반 카드. 레시피 페이지와 동일한 태그·난이도·조리시간 필터 및 최신순/저장 많은 순/조리시간 짧은 순 정렬 UI 사용. 가로 스크롤 컬렉션 + 새로고침.
- **QA TODO**: (페이지 PR 에서 채움)

---

### detail — 영상/레시피 상세

- **prototype.id**: `detail`
- **prototype label**: 영상/레시피 상세
- **app component**: `DetailV1`
- **web component**: `WebV3`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 영상 플레이어 + 탭 3종(레시피·따라 만들기·영양) + 챗봇 진입. 저장 토글 → `saved_recipes`.
- **QA TODO**: (페이지 PR 에서 채움)

---

### detailChapter — 따라 만들기 탭

- **prototype.id**: `detailChapter`
- **prototype label**: └ 따라 만들기 탭
- **app component**: `DetailChapterV1`
- **web component**: `WebDetailChapter`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 챕터 리스트(시점·재료·동작). 챕터 탭 → 영상 seek.
- **QA TODO**: (페이지 PR 에서 채움)

---

### detailNutrition — 영양 탭

- **prototype.id**: `detailNutrition`
- **prototype label**: └ 영양 탭
- **app component**: `DetailNutritionV1`
- **web component**: `WebDetailNutrition`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: kcal·탄단지·미량성분. base_amount_g 기준 grams 입력 → 즉시 재계산.
- **QA TODO**: (페이지 PR 에서 채움)

---

### chatbot — 츄츄츄 챗봇

- **prototype.id**: `chatbot`
- **prototype label**: └ 츄츄츄 챗봇
- **app component**: `ChatbotV1`
- **web component**: `ChatbotWebV1`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 메시지 입력 + AI 응답 스트리밍. 상태: 입력중/응답중/오류/재시도.
- **QA TODO**: (페이지 PR 에서 채움)
