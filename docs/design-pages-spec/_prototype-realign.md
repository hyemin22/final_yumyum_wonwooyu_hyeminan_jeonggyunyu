# 프로토타입(f5-standalone) 재분석 · UI 정합성

기반: `docs/prototype/냠냠 프로토타입 (F5 디자인) · standalone.html` 를 **브라우저로 실제 렌더링**해 검증한 결과(2026-06-18).
화면 캡처 ground truth: [`captures/`](captures/_index.md) · 재생성 스크립트: [`../prototype/capture-screens.mjs`](../prototype/capture-screens.mjs).

## 0. 왜 다시 분석했나

- `냠냠 프로토타입 (F5 디자인) · standalone.html` 은 24MB 규모의 **런타임 SPA**(`<PrototypeApp>` + `<script>` 다수, 정적 DOM 은
  `#root` 한 칸뿐). **정적 텍스트 grep 으로는 화면을 읽을 수 없다** — 반드시 렌더링해야 한다.
- 사용자가 지적한 불일치("헤더가 모든 페이지에서 고정 안 됨" 등)는 *문서 vs 프로토타입* 이 아니라
  **구현된 UI vs 프로토타입** 의 문제다. 그래서 프로토타입 화면을 캡처해 ground truth 로 고정하고,
  현재 구현과의 mismatch 를 §5 에 정리했다.

## 1. 프로토타입은 어떻게 동작하나 (검증된 사실)

브라우저 콘솔/DOM 으로 확인한 런타임 구조:

- `window.ROUTES` — **화면 레지스트리(51개)**. 각 항목 `{ id, group, label, app, web, to }`.
  - `app` = 앱(모바일) 컴포넌트명, `web` = 웹 컴포넌트명(**없으면 앱 전용 화면**), `to` = "다음 화면" 전이 목록.
- `window.__navTo(id)` — 해당 화면으로 전환(내부적으로 `setRouteId(id)`).
- 화면 레이아웃 3컬럼: **좌측 라우트 점프 nav** · **중앙 스테이지(앱 프레임 위 / 웹 프레임 아래로 세로 배치)** ·
  **우측 "다음 화면으로 이동" 컨트롤**(= `ROUTES.to` 의 시각화).
- 중앙 스테이지에서 실제 화면은 **"📱 APP" / "🖥 WEB" 캡션의 다음 형제 요소**다(앱 390×844, 웹 844×788 device frame).
  이 요소만 클립 캡처하면 쇼케이스 크롬을 배제한 순수 앱/웹 화면을 얻는다.
- `window.__resources` — 임베드 이미지 리소스 사전(예: `fabCamera`). 화면 레지스트리가 아니다.

> **기존 spec 진입 안내 검증**: `design-pages-spec/*.md` 의 "콘솔에서 `window.__navTo('<route.id>')` 실행" 안내는
> 런타임에서 **정상 동작함을 확인**했다(정적 grep 으로 안 보였을 뿐 — 번들이 런타임에 전역을 생성). 문서 드리프트 아님.

## 2. 화면 인벤토리 (window.ROUTES = 51, 검증본)

`구현`: ✅ 완료 · ◑ 구현됨(체크 보류) · ☐ 미구현 (출처: [design-pages-checklist.md](design-pages-checklist.md), 15/51).
`web` 빈칸 = 앱 전용(📱).

### Auth · 진입 (8)
| id | 라벨 | app | web | 구현 |
|---|---|---|---|---|
| `auth` | 진입 (시작 화면) | AuthV2 | WebV5 | ✅ |
| `authLogin` | 이메일 로그인 | AuthV1 | WebV5 | ✅ |
| `authForgot1` | └ 비밀번호 찾기 (이메일) | AuthForgotV1 | WebAuthForgotV1 | ☐ |
| `authForgot2` | └ 비밀번호 재설정 | AuthForgotV2 | WebAuthResetV1 | ☐ |
| `authSignup` | 이메일 가입 STEP1 | AuthV3 | WebSignupStep1V1 | ✅ |
| `onboard` | 개인정보 STEP1 (닉네임) | Onboard1 | WebOnboardV1 | ◑ |
| `onboard2` | └ 앱 STEP 2 (신체정보) 📱 | Onboard2 | — | ✅ |
| `onboard3` | └ 앱 STEP 3 (목표) 📱 | Onboard3 | — | ✅ |

### Main (9)
| id | 라벨 | app | web | 구현 |
|---|---|---|---|---|
| `home` | 홈 · 대시보드 (F5) | AppF5 | WebF5 | ✅ |
| `fabPicker` | └ FAB 탭 시 선택 시트 📱 | FabPickerV1 | — | ☐ |
| `feed` | 레시피 | FeedV1 | WebV2 | ✅ |
| `feedSearch` | └ 검색 (앱+웹) | FeedSearchV1 | WebSearchV1 | ✅ |
| `recommend` | 요리 추천 | RecommendV1 | WebV6 | ☐ |
| `detail` | 영상/레시피 상세 | DetailV1 | WebV3 | ✅ |
| `detailChapter` | └ 따라 만들기 탭 | DetailChapterV1 | WebDetailChapter | ✅ |
| `detailNutrition` | └ 영양 탭 | DetailNutritionV1 | WebDetailNutrition | ✅ |
| `chatbot` | └ 츄츄츄 챗봇 | ChatbotV1 | ChatbotWebV1 | ☐ |

### 기록 플로우 (6)
| id | 라벨 | app | web | 구현 |
|---|---|---|---|---|
| `capture1` | STEP 1 식사+사진(1장) | CaptureV1 | CaptureWebV1 | ✅ |
| `capture2` | STEP 2 갤러리 (앱·1장) 📱 | CaptureV2 | — | ☐ |
| `capture3` | STEP 3 하단 스낵바 | CaptureV3 | CaptureWebV2 | ✅ |
| `photoAnalysis` | 사진 분석 결과 | PhotoAnalysisV1 | PhotoAnalysisWebV1 | ☐ |
| `photoAnalysisEdit` | └ 분석 결과 수정 | PhotoAnalysisEditV1 | PhotoAnalysisEditWebV1 | ☐ |
| `foodAdd` | └└ 음식 추가 (검색) | FoodAddV1 | FoodAddWebV1 | ☐ |

### 마이 (24)
| id | 라벨 | app | web | 구현 |
|---|---|---|---|---|
| `mypage` | 월간 통계 (마이 허브) | MyV1 | WebV4 | ◐ 셸(통계 준비중) |
| `settings` | └ 설정 | SettingsV1 | WebSettingsV1 | ☐ |
| `setAccount` | └└ 프로필 편집 | SettingsAccountV1 | WebSettingsAccount | ☐ |
| `setPassword` | └└ 비밀번호 변경 | SettingsPasswordV1 | WebSettingsPassword | ☐ |
| `setLinked` | └└ 연결된 계정 | SettingsLinkedV1 | WebSettingsLinked | ☐ |
| `setGoal` | └└ 목표 다시 설정 | SettingsGoalV1 | WebSettingsGoal | ☐ |
| `setExport` | └└ 데이터 내보내기 | SettingsExportV1 | WebSettingsExport | ☐ |
| `setTerms` | └└ 이용약관 | SettingsTermsV1 | WebSettingsTerms | ☐ |
| `setPrivacy` | └└ 개인정보 처리방침 | SettingsPrivacyV1 | WebSettingsPrivacy | ☐ |
| `photos` | 내 사진 | PhotosV1 | WebV9 | ☐ |
| `saved` | 저장한 레시피 | SavedV1 | WebV8 | ✅ |
| `myVideos` | 내 영상 | MyVideosV1 | WebMyVideosV1 | ☐ |
| `myVideoDetail` | └ 내 영상 상세 | MyVideoDetailV1 | MyVideoDetailWebV1 | ☐ |
| `myVideoDetailChapter` | └└ 내 영상 · 따라 만들기 | MyVideoDetailChapterV1 | MyVideoDetailWebChapter | ☐ |
| `myVideoDetailNutrition` | └└ 내 영상 · 영양 | MyVideoDetailNutritionV1 | MyVideoDetailWebNutrition | ☐ |
| `importVideo` | └ 영상 가져오기 (링크) | UploadV1 | WebImportV1 | ☐ |
| `importVideo2` | └ 영상 가져오기 (진행 중) | UploadV2 | WebImportV2 | ☐ |
| `importVideo3` | └ 영상 가져오기 (등록 후 수정) | UploadV3 | WebImportV3 | ☐ |
| `importEditNutrition` | └└ 칼로리·영양 편집 📱 | UploadV3CalEdit | — | ☐ |
| `importEditIng` | └└ 재료 편집 📱 | UploadV3IngEdit | — | ☐ |
| `importEditStep` | └└ 조리단계 편집 📱 | UploadV3StepEdit | — | ☐ |
| `storyLib` | 스토리 라이브러리 | StoryLibV1 | WebV10 | ☐ |
| `storyLibActions` | └ 스토리 꾹 누름 📱 | StoryLibV2 | — | ☐ |
| `shareSheet` | └ 공유 선택 (카톡/인스타) | ShareSheetV1 | ShareSheetWebV1 | ☐ |

### 스토리 (4)
| id | 라벨 | app | web | 구현 |
|---|---|---|---|---|
| `story` | 스토리 제작 (9:16) | StoryV1 | WebV7 | ☐ |
| `storyShareSheet` | └ 공유 선택 팝업 📱 | StoryV1ShareSheet | — | ☐ |
| `storyPick` | └ 앱 사진 선택 (최대3장) 📱 | StoryPhotoPickV1 | — | ☐ |
| `storyDone` | └ 완성 스토리 확인 | StoryDoneV1 | WebStoryDoneV1 | ☐ |

## 3. 앱 크롬 패턴 (캡처 기반, 검증)

- **모든 앱 화면 상단 헤더 고정.** 두 종류:
  - **탑레벨 탭 페이지**(`home`/`feed`/`recommend`/`mypage`): 좌측 타이틀 + 우측 액션(검색 등) + **하단 탭바**
    `홈 · 레시피 · [중앙 카메라 FAB] · 추천 · 마이`.
  - **푸시 페이지**(`detail`/`capture1`/`saved`/`feedSearch`): 백 버튼(`←`/`‹`) + 타이틀, 탭바 없음.
    `detail` 은 우하단 **츄츄츄 챗봇 FAB**.
- `auth`/`onboard` 는 헤더·탭바 없이 전체화면 폼(의도된 bare).

## 4. 웹 크롬 패턴 (캡처 기반, 검증)

- **상단 헤더 바 고정**: 로고 `nyamnyam` + nav(`홈`/`레시피`/`추천`) + 중앙 검색 + 액션(`끼니 기록`/`레시피 영상`/
  `스토리 만들기`) + 우측 아바타. 거의 모든 web 화면 공통(하단 탭바 없음).

## 5. 현재 UI ↔ 프로토타입 mismatch (구현된 페이지)

구조적·고신뢰 항목만(픽셀 단위 시각 차이는 캡처를 이용한 페이지별 QA 후속). 코드 근거는 `frontend/src`.

| # | 항목 | 프로토타입 | 현재 구현 | 영향 |
|---|---|---|---|---|
| 1 | **전역 헤더 고정** | 모든 앱/웹 화면 상단 헤더 고정 | ✅ 해소(#9): 공유 `AppLayout`/`AppHeader` 도입 — 라우트 `meta` 기반 크롬으로 상주 헤더 고정. 앱/웹 페이지 전부 마이그레이션, auth/onboard 만 bare 유지(인라인 제각각 헤더 제거) | ✅ |
| 2 | **하단 탭바 일관성** | 탑레벨 4탭 + 중앙 카메라 FAB, 항상 노출 | ✅ 해소(#9): 상주 `TabBar` 가 셸 소유로 `fixed bottom-0`(`z-tabbar`) 고정 — `meta.tab`(home/feed/mypage) 라우트에서 일관 노출 | ✅ |
| 3 | **웹 상단 헤더 고정** | 로고+nav+검색+액션+아바타 고정 바 | ✅ 해소(#9): 공유 `AppHeader` 웹 변형이 셸에서 고정 바를 단일 선언 — 페이지별 `grid-rows-[64px_1fr]` 재선언 제거 | ✅ |
| 4 | **마이 허브 진입** | 아바타 → 마이 허브(`mypage`) | ✅ 해소(#5): 마이 허브(`/me`) 구현 — 웹 헤더 우측 아바타·모바일 TabBar 마이 탭 진입. (통계 본구현은 `/summaries` 미구현으로 준비중) | ✅ |

> 1·2·3 은 동일 근본 원인(**공유 레이아웃 부재**)이었고, 이슈 #9(전역 헤더/레이아웃 — 공유 `AppLayout`/`AppHeader` 도입)에서 함께 해소했다.

## 6. 앱/웹 페이지 추출·반영 방법 (제안)

쇼케이스 래퍼(좌측 점프 nav + 우측 다음화면 컨트롤) 안에서 **순수 앱/웹 화면만** 뽑아 우리 페이지에 반영하는 절차:

1. **목록 확보**: `window.ROUTES` (이 문서 §2) 가 단일 출처. `web` 유무로 앱전용/공통 구분, `to` 로 라우팅 흐름 파악.
2. **캡처**: `node docs/prototype/capture-screens.mjs` — 각 화면을 `__navTo` 로 순회, `📱 APP`/`🖥 WEB` 프레임만
   클립해 `captures/<id>-app|web.png` 생성(쇼케이스 크롬 자동 배제).
3. **반영**: 캡처를 해당 Vue 페이지 구현의 ground truth 로 사용. `ROUTES.to` 를 라우터 네비게이션 근거로,
   앱전용(web 없음) 화면은 모바일 분기에서만 구현. 페이지별 시각 QA 는 캡처와 1:1 대조.

## 7. 관련 이슈

- **#9** ✅ — 전역 헤더 항상 고정(공유 `AppLayout`/`AppHeader` 도입, 라우트 `meta` 기반 크롬, 앱/웹 페이지 전부 마이그레이션, auth/onboard bare 유지). mismatch §5 #1·#2·#3 해소.
- **#10** — 프로토타입(f5-standalone) UI 정합성 정렬(에픽, 본 문서 §5 기반). #9·#5 를 하위로 포함.
- 관련 기존: **#5** 마이 허브 shell + `/me` 헤더·탭 네비(mismatch §5 #4).
