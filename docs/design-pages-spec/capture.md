# 페이지 명세 — 기록 플로우

기반 프로토타입: `docs/prototype/f5-standalone.html`

## 프로토타입 진입 방법

1. `docs/prototype/f5-standalone.html` 을 브라우저로 연다.
2. 좌측 사이드바에서 라벨 클릭, 또는 콘솔에서 `window.__navTo('<route.id>')` 실행.
3. 모바일 프레임(앱) + 웹 프레임이 좌우 동시 렌더. 📱 표시는 앱 전용 (웹 프레임 없음).

## 카테고리 공통 규약

- **ASYNC 패턴**: `POST` 가 `{ id, status }` 즉시 반환 → 클라가 `.../status` 폴링(1.5~2초). status 는 DB 영속. 세부 진행 단계는 휘발성(캐시 표시만).
- **AI 분석 원본** (추정치·raw 응답)은 S3 보관. DB 에는 사용자 확정 값만.
- **영양 재계산**: 100g(ml) 기준 × (grams ÷ 100). 식약처 데이터 전체가 100g/ml 기준이라 별도 컬럼 없음.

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
- **behavior**: 끼니 라디오(아침/점심/저녁/간식) + 시각 Input + 사진 슬롯 1개. 슬롯 탭 → 갤러리. [등록] → 업로드 + 스낵바.
- **QA TODO**: (페이지 PR 에서 채움 — 사진 미선택 상태, 끼니 선택 필수 에러, 파일 크기 제한)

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
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: "분석 중…" 토스트 노출. 백그라운드 분석 시작(ASYNC 패턴). 클릭 시 결과로, 미클릭 시 홈으로 복귀.
- **QA TODO**: (페이지 PR 에서 채움)

---

### photoAnalysis — 사진 분석 결과

- **prototype.id**: `photoAnalysis`
- **prototype label**: 사진 분석 결과
- **app component**: `PhotoAnalysisV1`
- **web component**: `PhotoAnalysisWebV1`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 추정 음식 리스트(신뢰도, 영양). 원본은 S3, DB 엔 사용자 확정 값만. 수정/확정 분기.
- **QA TODO**: (페이지 PR 에서 채움)

---

### photoAnalysisEdit — 분석 결과 수정

- **prototype.id**: `photoAnalysisEdit`
- **prototype label**: └ 분석 결과 수정
- **app component**: `PhotoAnalysisEditV1`
- **web component**: `PhotoAnalysisEditWebV1`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 항목별 grams 인라인 편집. 자동 재계산. ⊕ 로 음식 추가.
- **QA TODO**: (페이지 PR 에서 채움)

---

### foodAdd — 음식 추가 (검색)

- **prototype.id**: `foodAdd`
- **prototype label**: └└ 음식 추가 (검색)
- **app component**: `FoodAddV1`
- **web component**: `FoodAddWebV1`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: `/foods/search` 호출(식약처 DB 적재). 디바운스 + 무한 스크롤. 선택 → 항목 추가.
- **QA TODO**: (페이지 PR 에서 채움)
