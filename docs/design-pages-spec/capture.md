# 페이지 명세 — 기록 플로우

기반 프로토타입: `docs/prototype/냠냠 프로토타입 (F5 디자인) · standalone.html`

## 프로토타입 진입 방법

1. `docs/prototype/냠냠 프로토타입 (F5 디자인) · standalone.html` 을 브라우저로 연다.
2. 좌측 사이드바에서 라벨 클릭, 또는 콘솔에서 `window.__navTo('<route.id>')` 실행.
3. 모바일 프레임(앱) + 웹 프레임이 좌우 동시 렌더. 📱 표시는 앱 전용 (웹 프레임 없음).

## 카테고리 공통 규약

- **ASYNC 패턴**: `POST` 가 `{ id, status }` 즉시 반환 → 클라가 `.../status` 폴링(1.5~2초). status 는 DB 영속. 세부 진행 단계는 휘발성(캐시 표시만).
- **AI 분석 원본** (추정치·raw 응답)은 S3 보관. DB 에는 사용자 확정 값만.
- **영양 재계산**: 100g(ml) 기준 × (grams ÷ 100). 식약처 데이터 전체가 100g/ml 기준이라 별도 컬럼 없음.
- **저장·통계 반영**: 별도 confirm API 없음. 음식 항목 추가·그램 수정·삭제 요청이 성공하면 변경 내용과 해당 날짜의 통계가 같은 트랜잭션에서 즉시 반영된다.
- **날짜 제한**: MVP에서는 `Asia/Seoul` 기준 오늘 식사만 등록·수정·삭제 가능. 과거·미래 날짜 요청은 `409 MEAL_DATE_NOT_ALLOWED`.

---

### capture1 — STEP 1 식사+사진(1장)

- **prototype.id**: `capture1`
- **prototype label**: STEP 1 식사+사진(1장)
- **app component**: `CaptureV1`
- **web component**: `CaptureWebV1`
- **vue file**: `frontend/src/features/capture/pages/CaptureStep1Page.vue` ✅
- **route**: `/capture`
- **transitions**:
  - → [capture2](#capture2) — 사진 슬롯 탭 (앱)
  - → [capture3](#capture3) — [등록] CTA
- **behavior**: 끼니 라디오(아침/점심/저녁/간식) + 시각 Input + 사진 슬롯 1개. 슬롯 탭 → 파일 선택(웹은 `<input type=file>`, 앱 갤러리(capture2)는 _planned_). [등록] → `POST /meals`(multipart) → 성공 시 `/home` + 전역 분석 스낵바([capture3](#capture3)) 폴링 시작. `eaten_at` = **오늘 날짜 + 입력 시각**으로 합성(STEP1엔 날짜 입력이 없어 "오늘 기록" 전제 — 자정 이후 전날 끼니 기록·과거일 기록은 날짜 입력 도입 시 후속).
- **QA TODO**: 사진 미선택·시각 미입력·진행 중 분석 존재 시 [등록] 비활성 ✅ / 파일 형식·크기 동기 클라 검증(JPEG·PNG·≤10MB) ✅, 해상도 ≤30MP는 서버 `PhotoValidator` 권위 검증(초과 시 422→안전 문구) / 업로드 실패 시 안전 문구 표시·머무름(서버 detail 미노출) ✅ · (cross-page: 새로고침 중 분석 유실은 #2 범위 밖)

---

### capture2 — STEP 2 갤러리 (앱·1장) 📱

- **prototype.id**: `capture2`
- **prototype label**: STEP 2 갤러리 (앱·1장)
- **app component**: `CaptureV2`
- **web component**: _(앱 전용)_
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 시스템 갤러리. 1장 선택 후 [완료].
- **QA TODO**: (페이지 PR 에서 채움)

---

### capture3 — STEP 3 하단 스낵바

- **prototype.id**: `capture3`
- **prototype label**: STEP 3 하단 스낵바
- **app component**: `CaptureV3`
- **web component**: `CaptureWebV2`
- **vue file**: `frontend/src/features/capture/components/GlobalAnalysisSnackbar.vue` ✅ (App.vue 상주 전역 호스트 — 라우트 없음)
- **route**: _(전역 호스트 · 라우트 없음)_
- **behavior**: 업로드 성공 후 `/home`에 상주하는 하단 스낵바가 라우트를 가로질러 "분석 중…" 표시(`useAsyncJob` 폴링). `done` 시 "분석 완료 · 확인" → 탭하면 결과 `/meals/:id`(이슈 #3), 미탭 시 홈에 머무름. `failed`는 reason별 문구.
- **QA TODO**: 폴링 done까지 스낵바 노출·완료 CTA ✅ / 서버 failed·네트워크·타임아웃 구분(reason) ✅ / 결과 페이지 본체는 #3(현재 placeholder 라우트)

---

### photoAnalysis — 사진 분석 결과

- **prototype.id**: `photoAnalysis`
- **prototype label**: 사진 분석 결과
- **app component**: `PhotoAnalysisV1`
- **web component**: `PhotoAnalysisWebV1`
- **vue file**: `capture/pages/MealResultPage.vue`
- **route**: `/meals/:id`
- **behavior**: 추정 음식 리스트(신뢰도, 영양). 원본은 S3, DB 엔 사용자 확정 값만. 수정/확정 분기.
- **QA TODO**: analyzing·failed 상태 분기 표시 ✅ / 404 끼니 없음·403 비소유 오류 분기 ✅ / 항목 리스트·AI 추정 배지·끼니 총 영양 표시 ✅ / "수정하기" → 편집 모드 진입 ✅ (cross-page: 새로고침 시 analyzing → done 전이는 MSW 폴링 시뮬레이션 범위 밖)

---

### photoAnalysisEdit — 분석 결과 수정

- **prototype.id**: `photoAnalysisEdit`
- **prototype label**: └ 분석 결과 수정
- **app component**: `PhotoAnalysisEditV1`
- **web component**: `PhotoAnalysisEditWebV1`
- **vue file**: `capture/components/PhotoAnalysisEditV1.vue`
- **route**: `/meals/:id` (같은 라우트, 편집 모드 토글)
- **behavior**: 항목별 grams 인라인 편집. blur 시 `PATCH /meals/{mealId}/items/{foodItemId}`를 호출하며 성공 즉시 식사 영양 합계와 통계를 재집계한다. ⊕로 음식을 추가한다. 별도 확정 API는 없으며 화면의 완료 버튼은 편집 모드만 종료한다.
- **QA TODO**: grams blur → PATCH 성공 시 영양 갱신 ✅ / PATCH 실패 시 grams 원복·오류 메시지 ✅ / 항목 삭제 → 끼니 총량 갱신·빈 상태 표시 ✅ / ⊕ FoodAddSheet 진입 ✅

---

### foodAdd — 음식 추가 (검색)

- **prototype.id**: `foodAdd`
- **prototype label**: └└ 음식 추가 (검색)
- **app component**: `FoodAddV1`
- **web component**: `FoodAddWebV1`
- **vue file**: `capture/components/FoodAddSheet.vue`
- **route**: BottomSheet (라우트 없음)
- **behavior**: `/foods/search` 호출(식약처 DB 적재). 디바운스 + 무한 스크롤. 선택 → 항목 추가.
- **QA TODO**: 300ms 디바운스 → 한 번만 호출 ✅ / blank-q 억제 ✅ / 음식 선택 → POST 100g 기본값 ✅ / @added·@close 이벤트 ✅ (a11y 부채: focus trap·visible 닫기 버튼 미구현 → _followup.md Item 5)
