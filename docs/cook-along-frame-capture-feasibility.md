# 따라 만들기 탭 — 타이밍별 영상 자동 캡처 피저빌리티

## 요청

"따라 만들기" 탭(`DetailChapterTab.vue`)에서 각 챕터의 `start_sec` 시점에 맞는 영상 프레임 이미지를 자동으로 캡처해 썸네일로 표시하는 기능.

## 결론: 클라이언트 단에서 자동 캡처 불가

현재 아키텍처에서 브라우저 측 자동 캡처는 다음 이유로 구현할 수 없다.

### 1. 영상이 크로스오리진 YouTube `<iframe>`

`youtube.ts`의 `embedUrl()` 함수는 `youtube-nocookie.com/embed/{id}` URL을 생성하고, `RecipeDetailPage.vue`는 이를 `<iframe :src="playerSrc">`로 렌더한다. 페이지에 `<video>` 요소가 없고, YouTube IFrame Player API도 연동하지 않는다(seek은 iframe `src` 교체로 구현).

### 2. 크로스오리진 iframe에서 픽셀 읽기 불가

- 브라우저의 Same-Origin Policy: 부모 페이지에서 크로스오리진 iframe 내부의 DOM·픽셀에 접근 불가.
- `canvas.drawImage(iframe)` / `captureStream()`: 동작 안 함 — 크로스오리진 리소스를 canvas에 그리면 즉시 taint 처리되고, `getImageData` / `toBlob` 호출이 `SecurityError`를 던짐.
- YouTube ToS: 유저가 보는 영상 외 별도 방식의 프레임 추출을 금지.

### 3. YouTube 정적 썸네일 API의 한계

`https://img.youtube.com/vi/{id}/hqdefault.jpg` 등 YouTube의 공식 이미지 API는 영상 전체의 대표 프레임(0/1/2/3 인덱스) 만 제공하며, 임의 `start_sec` 시점의 프레임을 반환하는 공개 API가 없다. storyboard 스프라이트 URL은 비공식이고 언제든 변경될 수 있어 프로덕션 의존 부적합.

## 데이터 모델 준비 상태

서버 측 구현을 위한 슬롯은 이미 존재한다.

- `RecipeChapter` (`api.ts`, `recipe_chapter` 테이블): `start_sec`, `end_sec`, `thumbnail_url VARCHAR(2000) NULL`.
- `DetailChapterTab.vue`: `chapter.thumbnail_url`이 있으면 `<img>`를, 없으면 🍳 이모지 placeholder를 표시.

즉, **서버에서 `thumbnail_url`을 채워주기만 하면 프론트엔드는 추가 수정 없이 썸네일을 표시**한다.

## 유일한 구현 경로 — 서버 파이프라인

| 단계 | 내용 |
|------|------|
| 트리거 | 챕터 생성·갱신 시 또는 별도 관리자 API |
| 다운로드 | `yt-dlp`로 원본 영상 스트림 취득 |
| 프레임 추출 | `ffmpeg -ss {start_sec} -i {input} -frames:v 1 frame.jpg` |
| 스토리지 | S3 / MinIO 등에 업로드 |
| DB 기록 | `recipe_chapter.thumbnail_url` 갱신 |

**추가 검토 사항:** YouTube ToS §4.1 (콘텐츠 다운로드 제한), 저작권 귀속(저장 vs 링크), 챕터 없는 레시피의 자동 챕터 분석 연계.

## 권고

- 이번 MR 범위 **외**: 코드 변경 없음.
- 백엔드 별도 이슈로 추적 — 서버 파이프라인 설계 + ToS/저작권 검토 + `GET /recipes/{id}/chapters` write 경로 추가.
- 프론트엔드는 **현재도 `thumbnail_url` 렌더 준비 완료** — 백엔드에서 값을 채우면 즉시 반영.
