# F5 프로토타입 페이지 카탈로그

`냠냠 프로토타입 (F5 디자인) · standalone.html` 에 정의된 **51개 화면**의 카탈로그.

이 문서는 후속 페이지 구현 PR이 어느 화면부터 시작하든 곧바로 참조할 수 있도록 만든 단일 인덱스다. 페이지별 컴포넌트 식별자(`AppF5` / `WebF5` 등)는 프로토타입 코드 내부 이름이며, Vue 구현 시 동일 이름을 쓸 필요는 없다(예: `AppF5` → `HomePage.vue`). 식별자는 **프로토타입과 우리 코드 사이의 매핑 키** 역할만 한다.

---

## 1. 프로토타입 공통 selector

프로토타입은 단일 React 페이지에서 좌측 네비게이션으로 화면을 전환한다. 화면별 UI를 캡처할 때 사용하는 공통 selector는 다음과 같다 (각 페이지에서 동일하게 동작).

| 영역 | selector |
|---|---|
| 좌측 네비게이션 + 상단 헤더 (모든 페이지의 진입점) | `#root > div > div:nth-child(1)` |
| 모바일 화면 (진입 시작 화면 기준) | `#root > div > div:nth-child(2) > div:nth-child(2) > div:nth-child(1) > div:nth-child(2) > div > div:nth-child(4)` |
| 웹 화면 (진입 시작 화면 기준) | `#root > div > div:nth-child(2) > div:nth-child(2) > div:nth-child(2) > div:nth-child(2) > div > div > div:nth-child(2) > div:nth-child(1)` |
| 다음 페이지 이동 카드 | `#root > div > div:nth-child(3) > div:nth-child(N)` (N = 3, 4, 5, …) |

> 모바일/웹 selector는 "시작 화면" 기준이며, React가 페이지마다 다른 컴포넌트(`AppF5`, `AuthV1`, `CaptureV1` 등)를 렌더하므로 **내부 DOM 깊이는 페이지마다 다르다**. 한 페이지의 콘텐츠를 직접 캡처하려면 모바일/웹 컬럼의 **최외곽** selector(`...:nth-child(2) > div:nth-child(2) > div:nth-child(1)` 또는 `:nth-child(2)`)를 사용하고 그 아래는 페이지별로 탐색한다.

---

## 2. 페이지 표 — 카테고리별

### 2.1 AUTH · 진입 (8개)

| 라벨 | 앱 컴포넌트 | 웹 컴포넌트 | 다음 화면 | 핵심 동작 |
|---|---|---|---|---|
| 진입 (시작 화면) | `AuthV2` | `WebV5` | → 이메일 로그인 (`AuthV1/WebV5`)<br>→ 이메일 가입 STEP1 (`AuthV3/WebSignupStep1V1`)<br>→ 홈 (`AppF5/WebF5`, 트리거: 카카오/이메일로 계속) | 첫 진입: 카카오 로그인 CTA(primary), 이메일 로그인/가입 텍스트 링크. 인증 토큰 보유 시 `/home`으로 리다이렉트. |
| 이메일 로그인 | `AuthV1` | `WebV5` | → 홈 (`AppF5/WebF5`)<br>→ 비밀번호 찾기 (`AuthForgotV1/WebAuthForgotV1`) | email·password Input → 로그인 Button. 빈 값/형식 오류 → 인라인 에러. 401 → "이메일 또는 비밀번호가 맞지 않습니다". |
| └ 비밀번호 찾기 (이메일) | `AuthForgotV1` | `WebAuthForgotV1` | → 비밀번호 재설정 (`AuthForgotV2/WebAuthResetV1`)<br>→ 이메일 로그인 (`AuthV1/WebV5`) | email 입력 → 발송 Button. 성공 시 안내 토스트, 재설정 화면으로 이동. |
| └ 비밀번호 재설정 | `AuthForgotV2` | `WebAuthResetV1` | → 이메일 로그인 (`AuthV1/WebV5`) | 새 비번 + 확인 Input → 변경 Button. 정책 미충족 시 인라인 에러. 성공 시 로그인으로. |
| 이메일 가입 STEP1 | `AuthV3` | `WebSignupStep1V1` | → 개인정보 STEP1 (`Onboard1/WebOnboardV1`) | email·password·password-confirm Input → 다음 Button. 동일 이메일은 `UNIQUE(provider,email)`로 409. 다음 단계 진입 전에 이메일 중복 사전 체크. |
| 개인정보 STEP1 (닉네임) | `Onboard1` | `WebOnboardV1` | → 앱 STEP2 신체정보 (`Onboard2`, 앱만)<br>→ 홈 (`AppF5/WebF5`) | 닉네임 Input → 다음 Button. 앱에선 STEP2/STEP3가 이어지고, 웹에선 곧장 홈으로. |
| └ 앱 STEP2 (신체정보) 📱 | `Onboard2` | — | → 앱 STEP3 목표 (`Onboard3`) | 키·체중·생년 입력. 단위 토글(cm/kg). 웹에는 없음(웹은 가입 후 홈에서 설정으로 유도). |
| └ 앱 STEP3 (목표) 📱 | `Onboard3` | — | → 홈 (`AppF5/WebF5`) | 목표 칼로리 슬라이더 + 활동량 칩. 완료 시 토큰 발급 후 `/home`. |

### 2.2 MAIN (9개)

| 라벨 | 앱 컴포넌트 | 웹 컴포넌트 | 다음 화면 | 핵심 동작 |
|---|---|---|---|---|
| 홈 · 대시보드 (F5) | `AppF5` | `WebF5` | → FAB 시트 (`FabPickerV1`, 앱만)<br>→ STEP1 식사+사진 (`CaptureV1/CaptureWebV1`, 트리거: 하단 ＋ 기록 FAB)<br>→ 요리 추천 (`RecommendV1/WebV6`, 바텀탭 [추천] · 상단 nav)<br>→ 레시피 (`FeedV1/WebV2`, 바텀탭 [레시피])<br>→ 월간 통계 (`MyV1/WebV4`, 바텀탭 [마이])<br>→ 스토리 제작 (`StoryV1/WebV7`, ＋ 스토리 만들기) | 모바일: 상단 인사 + 영양 도넛 + 끼니 타임라인 카드 + TabBar(4탭) + accent FAB. 웹: 좌측 nav + 상단 검색 + 2-column(영양 합계/추세 / 타임라인 + AI 추천). 미기록 끼니에 ＋ 기록 액션. |
| └ FAB 탭 시 선택 시트 📱 | `FabPickerV1` | — | → STEP1 식사+사진 (`CaptureV1/CaptureWebV1`)<br>→ 스토리 제작 (`StoryV1/WebV7`) | BottomSheet 안에 "끼니 기록" / "스토리 만들기" 2개 액션. 백드롭/ESC 닫기. 웹은 상단 ＋ 끼니 기록 / ＋ 스토리 만들기 버튼으로 대체. |
| 레시피 | `FeedV1` | `WebV2` | → 검색 (`FeedSearchV1/WebSearchV1`)<br>→ 영상/레시피 상세 (`DetailV1/WebV3`, 카드 탭) | 카테고리 칩(TAG) + 무한 스크롤 카드 그리드. cursor 페이지네이션(`?cursor=&limit=`). 상단 검색 진입. |
| └ 검색 (앱+웹) | `FeedSearchV1` | `WebSearchV1` | → 레시피 (`FeedV1/WebV2`)<br>→ 영상/레시피 상세 (`DetailV1/WebV3`) | 검색 Input + 최근 검색어 + 결과 리스트. 입력 디바운스 300ms. 빈 결과 → 추천 영상으로. |
| 요리 추천 | `RecommendV1` | `WebV6` | → 영상/레시피 상세 (`DetailV1/WebV3`, 카드 탭) | 오늘 부족 영양 기반 카드. 가로 스크롤 컬렉션 + 새로고침. |
| 영상/레시피 상세 | `DetailV1` | `WebV3` | → 따라 만들기 탭 (`DetailChapterV1/WebDetailChapter`, 탭 [챕터·따라 만들기])<br>→ 영양 탭 (`DetailNutritionV1/WebDetailNutrition`, 탭 [영양])<br>→ 츄츄츄 챗봇 (`ChatbotV1/ChatbotWebV1`) | 영상 플레이어 + 탭 3종(레시피·따라 만들기·영양) + 챗봇 진입. 저장 토글 → `saved_recipes`. |
| └ 따라 만들기 탭 | `DetailChapterV1` | `WebDetailChapter` | → 영상 상세 (`DetailV1/WebV3`, 탭 [레시피])<br>→ 영양 탭 (`DetailNutritionV1/WebDetailNutrition`) | 챕터 리스트(시점·재료·동작). 챕터 탭 → 영상 seek. |
| └ 영양 탭 | `DetailNutritionV1` | `WebDetailNutrition` | → 영상 상세 (`DetailV1/WebV3`, 탭 [레시피])<br>→ 따라 만들기 탭 (`DetailChapterV1/WebDetailChapter`) | kcal·탄단지·미량성분. base_amount_g 기준 grams 입력 → 즉시 재계산. |
| └ 츄츄츄 챗봇 | `ChatbotV1` | `ChatbotWebV1` | → 영상 상세 (`DetailV1/WebV3`) | 메시지 입력 + AI 응답 스트리밍. 상태: 입력중/응답중/오류/재시도. |

### 2.3 기록 플로우 (6개)

| 라벨 | 앱 컴포넌트 | 웹 컴포넌트 | 다음 화면 | 핵심 동작 |
|---|---|---|---|---|
| STEP1 식사+사진(1장) | `CaptureV1` | `CaptureWebV1` | → STEP2 갤러리 (`CaptureV2`, 앱만, 사진 슬롯 탭)<br>→ STEP3 스낵바 (`CaptureV3/CaptureWebV2`, [등록] CTA) | 끼니 라디오(아침/점심/저녁/간식) + 시각 Input + 사진 슬롯 1개. 슬롯 탭 → 갤러리. [등록] → 업로드 + 스낵바. |
| STEP2 갤러리 (앱·1장) 📱 | `CaptureV2` | — | → STEP3 스낵바 (`CaptureV3/CaptureWebV2`, [완료] 액션) | 시스템 갤러리. 1장 선택 후 [완료]. |
| STEP3 하단 스낵바 | `CaptureV3` | `CaptureWebV2` | → 사진 분석 결과 (`PhotoAnalysisV1/PhotoAnalysisWebV1`)<br>→ 홈 (`AppF5/WebF5`, 자동 이동 — 백그라운드 분석) | "분석 중…" 토스트 노출. 백그라운드 분석 시작(ASYNC 패턴). 클릭 시 결과로, 미클릭 시 홈으로 복귀. |
| 사진 분석 결과 | `PhotoAnalysisV1` | `PhotoAnalysisWebV1` | → 분석 결과 수정 (`PhotoAnalysisEditV1/PhotoAnalysisEditWebV1`)<br>→ 홈 (`AppF5/WebF5`) | 추정 음식 리스트(신뢰도, 영양). 원본은 S3, DB엔 사용자 확정 값만. 수정/확정 분기. |
| └ 분석 결과 수정 | `PhotoAnalysisEditV1` | `PhotoAnalysisEditWebV1` | → 음식 추가 검색 (`FoodAddV1/FoodAddWebV1`, ⊕ 음식 추가 로우)<br>→ 사진 분석 결과 (`PhotoAnalysisV1/PhotoAnalysisWebV1`) | 항목별 grams 인라인 편집. 자동 재계산. ⊕로 음식 추가. |
| └└ 음식 추가 (검색) | `FoodAddV1` | `FoodAddWebV1` | → 분석 결과 수정 (`PhotoAnalysisEditV1/PhotoAnalysisEditWebV1`, 검색 결과 선택·완료) | `/foods/search` 호출(식약처 DB 적재). 디바운스 + 무한 스크롤. 선택 → 항목 추가. |

### 2.4 마이 (24개)

| 라벨 | 앱 컴포넌트 | 웹 컴포넌트 | 다음 화면 | 핵심 동작 |
|---|---|---|---|---|
| 월간 통계 | `MyV1` | `WebV4` | → 내 사진 (`PhotosV1/WebV9`, 서브탭)<br>→ 저장한 레시피 (`SavedV1/WebV8`)<br>→ 내 영상 (`MyVideosV1/WebMyVideosV1`)<br>→ 스토리 라이브러리 (`StoryLibV1/WebV10`)<br>→ 설정 (`SettingsV1/WebSettingsV1`) | 월 캘린더(끼니/달성률 색), 추세 차트. 서브탭으로 사진/저장/영상/스토리 라이브러리 진입. |
| └ 설정 | `SettingsV1` | `WebSettingsV1` | → 프로필 편집·비번 변경·연결된 계정·목표 재설정·데이터 내보내기·이용약관·개인정보처리방침 7개<br>→ 월간 통계 (`MyV1/WebV4`) | 섹션형 리스트. 각 행 탭 → 서브 페이지. 로그아웃 행은 마지막. |
| └└ 설정 · 프로필 편집 | `SettingsAccountV1` | `WebSettingsAccount` | → 설정 (`SettingsV1/WebSettingsV1`) | 닉네임·아바타·이메일(읽기). 저장 시 PATCH `/me`. |
| └└ 설정 · 비밀번호 변경 | `SettingsPasswordV1` | `WebSettingsPassword` | → 설정 (`SettingsV1/WebSettingsV1`) | 현재/새/확인. 정책 검사. POST `/me/password`. |
| └└ 설정 · 연결된 계정 | `SettingsLinkedV1` | `WebSettingsLinked` | → 설정 (`SettingsV1/WebSettingsV1`) | 카카오·이메일 IDP 토글(USER 1:N AUTH_IDENTITY). 연결 해제는 1개 남기면 차단. |
| └└ 설정 · 목표 다시 설정 | `SettingsGoalV1` | `WebSettingsGoal` | → 설정 (`SettingsV1/WebSettingsV1`) | Onboard3와 동일 슬라이더. 저장 즉시 홈/통계에 반영. |
| └└ 설정 · 데이터 내보내기 | `SettingsExportV1` | `WebSettingsExport` | → 설정 (`SettingsV1/WebSettingsV1`) | 기간 선택 → POST 비동기 작업, 완료 시 다운로드 알림. |
| └└ 설정 · 이용약관 | `SettingsTermsV1` | `WebSettingsTerms` | → 설정 (`SettingsV1/WebSettingsV1`) | 정적 문서. 스크롤. |
| └└ 설정 · 개인정보 처리방침 | `SettingsPrivacyV1` | `WebSettingsPrivacy` | → 설정 (`SettingsV1/WebSettingsV1`) | 정적 문서. 스크롤. |
| 내 사진 | `PhotosV1` | `WebV9` | → 월간 통계 (`MyV1/WebV4`, ← 통계로) | 사진 그리드. 탭 → 끼니 상세 (외부 화면). |
| 저장한 레시피 | `SavedV1` | `WebV8` | → 영상/레시피 상세 (`DetailV1/WebV3`, 리스트 탭)<br>→ 월간 통계 (`MyV1/WebV4`) | 저장 목록. 빈 상태 → "레시피 탐색" CTA. |
| 내 영상 | `MyVideosV1` | `WebMyVideosV1` | → 내 영상 상세 (`MyVideoDetailV1/MyVideoDetailWebV1`)<br>→ 영상 가져오기 링크 (`UploadV1/WebImportV1`)<br>→ 월간 통계 (`MyV1/WebV4`) | 내가 가져온 영상 카드. ＋ 가져오기 CTA. |
| └ 내 영상 상세 (레시피) | `MyVideoDetailV1` | `MyVideoDetailWebV1` | → 따라 만들기 탭 (`MyVideoDetailChapterV1/MyVideoDetailWebChapter`)<br>→ 영양 탭 (`MyVideoDetailNutritionV1/MyVideoDetailWebNutrition`)<br>→ 영상 가져오기 수정 (`UploadV3/WebImportV3`, ✎ 수정)<br>→ 내 영상 (`MyVideosV1/WebMyVideosV1`) | 영상 + 탭 3종. 수정 진입은 ✎ 버튼. |
| └└ 내 영상 · 따라 만들기 | `MyVideoDetailChapterV1` | `MyVideoDetailWebChapter` | → 내 영상 상세 (`MyVideoDetailV1`, 탭 [레시피])<br>→ 영양 탭 (`MyVideoDetailNutritionV1`)<br>→ 영상 가져오기 수정 (`UploadV3`, ✎ 수정) | 챕터 + seek. |
| └└ 내 영상 · 영양 | `MyVideoDetailNutritionV1` | `MyVideoDetailWebNutrition` | → 내 영상 상세 (`MyVideoDetailV1`)<br>→ 따라 만들기 탭 (`MyVideoDetailChapterV1`)<br>→ 영상 가져오기 수정 (`UploadV3`, ✎ 수정) | grams 재계산. |
| └ 영상 가져오기 (링크 입력) | `UploadV1` | `WebImportV1` | → 진행 중 (`UploadV2/WebImportV2`) | YouTube/IG URL Input + 가져오기 CTA. POST `/videos/import` → `{id, status}` 반환. |
| └ 영상 가져오기 (진행 중) | `UploadV2` | `WebImportV2` | → 등록 후 수정 (`UploadV3/WebImportV3`)<br>→ 내 영상 (`MyVideosV1/WebMyVideosV1`, [내 영상 목록으로] CTA) | 폴링(1.5~2초). 진행 단계(download/transcript/...) 캐시 기반 휘발성 표시. 완료 시 수정으로. |
| └ 영상 가져오기 (등록 후 수정) | `UploadV3` | `WebImportV3` | → 풀스크린 편집 3개 (앱만)<br>→ 내 영상 (`MyVideosV1/WebMyVideosV1`) | 칼로리·재료·조리단계 섹션 카드. 행 탭 → 풀스크린 편집(앱). 웹은 인라인 편집. |
| └└ 칼로리·영양성분 편집 (풀스크린) 📱 | `UploadV3CalEdit` | — | → 등록 후 수정 (`UploadV3/WebImportV3`) | 풀스크린 모달. 영양 표 편집 + 저장. |
| └└ 재료 편집 (풀스크린) 📱 | `UploadV3IngEdit` | — | → 등록 후 수정 (`UploadV3/WebImportV3`) | 행 추가/삭제 + 정렬. |
| └└ 조리단계 편집 (풀스크린) 📱 | `UploadV3StepEdit` | — | → 등록 후 수정 (`UploadV3/WebImportV3`) | 단계 추가/삭제 + 정렬. |
| 스토리 라이브러리 | `StoryLibV1` | `WebV10` | → 꾹 누름 액션 메뉴 (`StoryLibV2`, 앱만)<br>→ 스토리 제작 (`StoryV1/WebV7`, ＋ 새로 만들기)<br>→ 월간 통계 (`MyV1/WebV4`) | 9:16 카드 그리드. 앱은 long-press → 액션 메뉴. |
| └ 스토리 꾹 누름 (액션 메뉴) 📱 | `StoryLibV2` | — | → 공유 선택 시트 (`ShareSheetV1/ShareSheetWebV1`)<br>→ 스토리 제작 (`StoryV1/WebV7`)<br>→ 스토리 라이브러리 (`StoryLibV1/WebV10`) | BottomSheet: 공유·수정·삭제·취소. |
| └ 공유 선택 (카톡/인스타) | `ShareSheetV1` | `ShareSheetWebV1` | → 스토리 라이브러리 (`StoryLibV1/WebV10`) | 카톡/인스타/링크 복사. OS Share Sheet 트리거(앱). 웹은 Web Share API + 폴백 모달. |

### 2.5 스토리 (4개)

| 라벨 | 앱 컴포넌트 | 웹 컴포넌트 | 다음 화면 | 핵심 동작 |
|---|---|---|---|---|
| 스토리 제작 (9:16) | `StoryV1` | `WebV7` | → 공유 팝업 (`StoryV1ShareSheet`, 앱만, 공유 버튼)<br>→ 사진 선택 (`StoryPhotoPickV1`, 앱만)<br>→ 완성 확인 (`StoryDoneV1/WebStoryDoneV1`, 저장)<br>→ 스토리 라이브러리 (`StoryLibV1/WebV10`, 저장 → 라이브러리) | 9:16 캔버스 + 텍스트/스티커. 사진 슬롯 최대 3장. 저장 시 PNG + 메타 → 라이브러리. |
| └ 공유 선택 팝업 (앱) 📱 | `StoryV1ShareSheet` | — | → 스토리 제작 (`StoryV1/WebV7`)<br>→ 스토리 라이브러리 (`StoryLibV1/WebV10`) | 작성 중 즉시 공유 옵션. |
| └ 앱 사진 선택 (최대3장) 📱 | `StoryPhotoPickV1` | — | → 스토리 제작 (`StoryV1/WebV7`) | OS 갤러리. 3장 제한. |
| └ 완성 스토리 확인 (저장됨) | `StoryDoneV1` | `WebStoryDoneV1` | → 공유 팝업 (`StoryV1ShareSheet`, 앱만)<br>→ 스토리 라이브러리 (`StoryLibV1/WebV10`) | 저장 완료 미리보기. 공유/라이브러리로 이동. |

---

## 3. FLOW 가이드 (프로토타입 발췌)

- 진입: `auth → home`
- 기록: `home → capture1 → capture3 → home`
- 탐색: `home → feed/recommend → detail`
- 스토리: `home/storyLib → story → storyLib`
- 마이: `home → mypage → photos/saved`

---

## 4. 이번 PR에서 구현되는 5페이지 (Vue 매핑)

| 프로토타입 식별자 | Vue 컴포넌트 | 라우트 |
|---|---|---|
| `AuthV2` / `WebV5` | `IntroPage.vue` | `/` |
| `AuthV1` / `WebV5` | `EmailLoginPage.vue` | `/auth/login` |
| `AuthV3` / `WebSignupStep1V1` | `EmailSignupPage.vue` | `/auth/signup` |
| `AppF5` / `WebF5` | `HomePage.vue` | `/home` |
| `CaptureV1` / `CaptureWebV1` | `CaptureStep1Page.vue` | `/capture` |

나머지 46개 페이지는 후속 PR에서 카테고리 단위로 진행하며, 본 카탈로그가 진척 체크리스트 역할을 한다.
