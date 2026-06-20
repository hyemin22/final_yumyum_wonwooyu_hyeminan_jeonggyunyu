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

`web` 칸 `—` = 앱 전용(📱, `web:null`). `app`/`web` 은 컴포넌트명. *(FE/BE 작업 상태·반영 컬럼은 후속 커밋에서 §2 에 추가.)*

### Auth · 진입 (8)
| id | 라벨 | app | web |
|---|---|---|---|
| `auth` | 진입 (시작 화면) | AuthV2 | WebV5 |
| `authLogin` | 이메일 로그인 | AuthV1 | WebV5 |
| `authForgot1` | └ 비밀번호 찾기 (이메일) | AuthForgotV1 | WebAuthForgotV1 |
| `authForgot2` | └ 비밀번호 재설정 | AuthForgotV2 | WebAuthResetV1 |
| `authSignup` | 이메일 가입 STEP1 | AuthV3 | WebSignupStep1V1 |
| `onboard` | 개인정보 STEP1 (닉네임) | Onboard1 | WebOnboardV1 |
| `onboard2` | └ 앱 STEP 2 (신체정보) | Onboard2 | — |
| `onboard3` | └ 앱 STEP 3 (목표) | Onboard3 | — |

### Main (10)
| id | 라벨 | app | web |
|---|---|---|---|
| `home` | 홈 · 대시보드 (F5) | AppF5 | WebF5 |
| `fabPicker` | └ FAB 탭 시 선택 시트 | FabPickerV1 | — |
| `feed` | 레시피 | FeedV1 | WebV2 |
| `feedSearch` | └ 검색 (앱+웹) | FeedSearchV1 | WebSearchV1 |
| `searchResults` | └ 검색 결과 (목록) | FeedSearchV3 | WebSearchResultsV1 |
| `recommend` | 요리 추천 | RecommendV1 | WebV6 |
| `detail` | 영상/레시피 상세 | DetailV1 | WebV3 |
| `detailChapter` | └ 따라 만들기 탭 | DetailChapterV1 | WebDetailChapter |
| `detailNutrition` | └ 영양 탭 | DetailNutritionV1 | WebDetailNutrition |
| `chatbot` | └ 츄츄츄 챗봇 | ChatbotV1 | ChatbotWebV1 |

### 기록 플로우 (6)
| id | 라벨 | app | web |
|---|---|---|---|
| `capture1` | STEP 1 식사+사진(1장) | CaptureV1 | CaptureWebV1 |
| `capture2` | STEP 2 갤러리 (앱·1장) | CaptureV2 | — |
| `capture3` | STEP 3 하단 스낵바 | CaptureV3 | CaptureWebV2 |
| `photoAnalysis` | 사진 분석 결과 | PhotoAnalysisV1 | PhotoAnalysisWebV1 |
| `photoAnalysisEdit` | └ 분석 결과 수정 | PhotoAnalysisEditV1 | PhotoAnalysisEditWebV1 |
| `foodAdd` | └└ 음식 추가 (검색) | FoodAddV1 | FoodAddWebV1 |

### 마이 (24)
| id | 라벨 | app | web |
|---|---|---|---|
| `mypage` | 월간 통계 | MyV1 | WebV4 |
| `settings` | └ 설정 | SettingsV1 | WebSettingsV1 |
| `setAccount` | └└ 설정 · 프로필 편집 | SettingsAccountV1 | WebSettingsAccount |
| `setPassword` | └└ 설정 · 비밀번호 변경 | SettingsPasswordV1 | WebSettingsPassword |
| `setLinked` | └└ 설정 · 연결된 계정 | SettingsLinkedV1 | WebSettingsLinked |
| `setGoal` | └└ 설정 · 목표 다시 설정 | SettingsGoalV1 | WebSettingsGoal |
| `setExport` | └└ 설정 · 데이터 내보내기 | SettingsExportV1 | WebSettingsExport |
| `setTerms` | └└ 설정 · 이용약관 | SettingsTermsV1 | WebSettingsTerms |
| `setPrivacy` | └└ 설정 · 개인정보 처리방침 | SettingsPrivacyV1 | WebSettingsPrivacy |
| `photos` | 내 사진 | PhotosV1 | WebV9 |
| `saved` | 저장한 레시피 | SavedV1 | WebV8 |
| `myVideos` | 내 영상 | MyVideosV1 | WebMyVideosV1 |
| `myVideoDetail` | └ 내 영상 상세 (레시피) | MyVideoDetailV1 | MyVideoDetailWebV1 |
| `myVideoDetailChapter` | └└ 내 영상 · 따라 만들기 | MyVideoDetailChapterV1 | MyVideoDetailWebChapter |
| `myVideoDetailNutrition` | └└ 내 영상 · 영양 | MyVideoDetailNutritionV1 | MyVideoDetailWebNutrition |
| `importVideo` | └ 영상 가져오기 (링크 입력) | UploadV1 | WebImportV1 |
| `importVideo2` | └ 영상 가져오기 (진행 중) | UploadV2 | WebImportV2 |
| `importVideo3` | └ 영상 가져오기 (등록 후 수정) | UploadV3 | WebImportV3 |
| `importEditNutrition` | └└ 칼로리·영양성분 편집 (풀스크린) | UploadV3CalEdit | — |
| `importEditIng` | └└ 재료 편집 (풀스크린) | UploadV3IngEdit | — |
| `importEditStep` | └└ 조리단계 편집 (풀스크린) | UploadV3StepEdit | — |
| `storyLib` | 스토리 라이브러리 | StoryLibV1 | WebV10 |
| `storyLibActions` | └ 스토리 꾹 누름 (액션 메뉴) | StoryLibV2 | — |
| `shareSheet` | └ 공유 선택 (카톡/인스타) | ShareSheetV1 | ShareSheetWebV1 |

### 스토리 (4)
| id | 라벨 | app | web |
|---|---|---|---|
| `story` | 스토리 제작 (9:16) | StoryV1 | WebV7 |
| `storyShareSheet` | └ 공유 선택 팝업 (앱) | StoryV1ShareSheet | — |
| `storyPick` | └ 앱 사진 선택 (최대3장) | StoryPhotoPickV1 | — |
| `storyDone` | └ 완성 스토리 확인 (저장됨) | StoryDoneV1 | WebStoryDoneV1 |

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
