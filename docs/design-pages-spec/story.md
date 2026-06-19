# 페이지 명세 — 스토리

기반 프로토타입: `docs/prototype/냠냠 프로토타입 (F5 디자인) · standalone.html`

## 프로토타입 진입 방법

1. `docs/prototype/냠냠 프로토타입 (F5 디자인) · standalone.html` 을 브라우저로 연다.
2. 좌측 사이드바에서 라벨 클릭, 또는 콘솔에서 `window.__navTo('<route.id>')` 실행.
3. 모바일 프레임(앱) + 웹 프레임이 좌우 동시 렌더. 📱 표시는 앱 전용 (웹 프레임 없음).

---

### story — 스토리 제작 (9:16)

- **prototype.id**: `story`
- **prototype label**: 스토리 제작 (9:16)
- **app component**: `StoryV1`
- **web component**: `WebV7`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 9:16 캔버스 + 텍스트/스티커. 사진 슬롯 최대 3장. 저장 시 PNG + 메타 → 라이브러리.
- **QA TODO**: (페이지 PR 에서 채움)

---

### storyShareSheet — 공유 선택 팝업 (앱) 📱

- **prototype.id**: `storyShareSheet`
- **prototype label**: └ 공유 선택 팝업 (앱)
- **app component**: `StoryV1ShareSheet`
- **web component**: _(앱 전용)_
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 작성 중 즉시 공유 옵션.
- **QA TODO**: (페이지 PR 에서 채움)

---

### storyPick — 앱 사진 선택 (최대3장) 📱

- **prototype.id**: `storyPick`
- **prototype label**: └ 앱 사진 선택 (최대3장)
- **app component**: `StoryPhotoPickV1`
- **web component**: _(앱 전용)_
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: OS 갤러리. 3장 제한.
- **QA TODO**: (페이지 PR 에서 채움)

---

### storyDone — 완성 스토리 확인 (저장됨)

- **prototype.id**: `storyDone`
- **prototype label**: └ 완성 스토리 확인 (저장됨)
- **app component**: `StoryDoneV1`
- **web component**: `WebStoryDoneV1`
- **vue file**: _planned_
- **route**: _planned_
- **behavior**: 저장 완료 미리보기. 공유/라이브러리로 이동.
- **QA TODO**: (페이지 PR 에서 채움)
