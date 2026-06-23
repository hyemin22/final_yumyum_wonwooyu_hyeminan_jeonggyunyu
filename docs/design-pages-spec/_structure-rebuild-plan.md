# 구조 추출 · 인벤토리 재정립 — 진행 헌장 & 체크리스트

이 문서는 갱신된 `docs/prototype/f5-standalone.html`(F5 프로토타입)을 기준으로, 화면별 **셀렉터/DOM
구조**를 추출해 `docs/design-pages-spec/*.md`의 구현 근거로 보강하는 **전체 작업의 진행 헌장**이다.
화면이 많아 한 번에 못 하므로, 아래 체크리스트로 **순차 진행·추적**한다.

> **이 문서의 성격(중요).** 여기엔 *무엇을(what) · 어떤 프로세스로(process) · 무엇을 산출물로(deliverable)*
> 내야 하는지만 **추상 수준**으로 적는다. 직렬화 스키마·셀렉터 규칙·섹션별 재작성 내용·화면별 매핑/델타
> 같은 **구체 분석은 이 문서가 하지 않고, 각 Step 실행에 위임**한다(§5). 한 Step을 시작할 때 그 Step의
> 구체 설계를 그 자리에서 결정한다.

---

## 1. 목표 · 배경

- **배경**: `f5-standalone.html`은 24MB 런타임 SPA로 정적 DOM이 `#root` 하나뿐 → grep/Read로는 화면 구조가 안 보인다. 반드시 브라우저로 렌더한 뒤 런타임 전역(`window.ROUTES`, `window.__navTo`)으로 순회·추출해야 한다. 이 브랜치(`feat/yuwon/design-update-f5`)에선 구 파생 문서(`_prototype-realign.md`·per-page spec·captures)가 **삭제**됐고(develop 히스토리에 보존 — 참조 베이스), 갱신된 html이 기준이다.
- **목표**: 화면별 렌더된 DOM 구조(아웃라인·인터랙티브·a11y)를 기계 추출해 산출물로 고정하고, 그 구조 + 캡처 + 구 문서(참조)를 근거로 `design-pages-spec/*.md` 각 화면 블록을 작성·보강한다. 스크린샷(픽셀)만으로는 마크업·컴포넌트 구조를 알 수 없으므로 **구조 추출이 핵심**이다.

## 2. 원칙 · 제약

- **인벤토리 권위 = 새 `window.ROUTES`.** 마크다운 표가 아니라 렌더된 레지스트리가 ground truth다. **화면 수를 하드코딩하지 않는다**(이전 51, 변동 가능).
- **단일 상류 소스.** ROUTES 덤프(`structure/_routes.json`) 하나가 재작성 인벤토리와 per-screen 체크리스트를 함께 만들어 두 표가 드리프트하지 않게 한다.
- **앱/웹 구분은 자동.** 프로토타입의 "📱 APP" / "🖥 WEB" 캡션 다음 형제가 실제 화면이며, `capture-screens.mjs`의 `tagFrames()`가 `[data-cap=app]`/`[data-cap=web]`로 태깅한다. → 사람이 판단·질문하지 않는다.
- **surgical.** spec 보강 시 해당 화면 블록에만 항목을 추가하고 인접 내용·형식은 건드리지 않는다.
- **새 브랜치.** `develop` 직접 커밋 금지. 실행은 작업 브랜치(`docs/yuwon/f5-proto-structure`)에서.
- **자동 vs 협업.** 구조 추출(Step 1·2)은 개입 없이 일괄. 화면별 확정(Step 4)만 사용자와 협업한다.
- **구 문서 = 참조 베이스.** 이 브랜치에서 삭제된 구 realign/spec은 develop 히스토리에 있다(`git show develop:docs/design-pages-spec/<file>`). 컴포넌트명·vue 경로·behavior·QA·mismatch 등 html 비파생 지식의 참조 베이스로 쓰되, 구조·인벤토리는 새 추출/ROUTES로 갱신한다.

## 3. 프로세스 (Step별: 작업 / 방식 / 산출물)

각 Step은 추상 정의다. 구체 설계는 해당 Step 실행 시 결정(§5 위임).

### Step 0 — 환경
- **작업**: 작업 브랜치 생성 + 추출 런타임(playwright/chromium) 준비.
- **방식**: `develop`에서 브랜치 분기. 레포 루트 기준 playwright 1회 설치(설치 부산물 `node_modules`·`package.json`/lock은 커밋 제외).
- **산출물**: 작업 브랜치, 실행 가능한 추출 런타임.

### Step 1 — 추출 도구
- **작업**: 화면별 DOM 구조를 직렬화하는 추출 스크립트 작성.
- **방식**: `docs/prototype/capture-screens.mjs`를 미러링(런타임 전역 대기 · `__navTo` 순회 · `tagFrames()` 재사용 · 화면 전환 안정화 대기). 시작 시 `window.ROUTES` 전체를 덤프하고, 화면별 `[data-cap=app/web]` 서브트리에서 ①DOM 아웃라인 ②인터랙티브 요소 ③a11y 트리를 뽑아 화면별 JSON으로 저장.
- **산출물**: `docs/prototype/extract-structure.mjs`.
- **위임**: 직렬화 스키마·가지치기 한도·대표 셀렉터 산출 규칙·a11y 옵션은 구현 시 결정. 본 실행 전 1~2화면 시범으로 출력 충실도 검증.

### Step 2 — 일괄 추출
- **작업**: 추출 스크립트와 캡처 스크립트를 전 화면에 실행.
- **방식**: `extract-structure.mjs`(전체) → ROUTES 덤프 + 화면별 구조 JSON. `capture-screens.mjs`(전체) → 누락 포함 캡처 전체 재생성.
- **산출물**: `structure/_routes.json` · `structure/<id>.json`(전 화면) · `captures/<id>-{app,web}.png`(전체).

### Step 3 — 인벤토리 재정립
- **작업**: `_prototype-realign.md`를 새 렌더 기준으로 **신규 작성**(이 브랜치엔 삭제됨 — develop 히스토리의 구 realign을 참조 베이스로).
- **방식**: 새 `window.ROUTES`를 권위로 인벤토리를 작성하고, **develop 히스토리의 구 realign §2**(`git show develop:docs/design-pages-spec/_prototype-realign.md`) 대비 구↔신 변경(추가/삭제/이름·그룹·app·web·전이)을 diff로 명시. 런타임 동작·앱/웹 크롬 패턴·구현↔프로토타입 mismatch를 새 캡처·현 frontend 기준으로 재검증하되, 구 문서의 html 비파생 지식(컴포넌트명·behavior·mismatch 분석·이력)은 참조·승계. 또한 **FE/BE 작업 모드 반영 정책을 §6(반영 방법)에 수록**한다 — FE·BE 둘 다 완료된 화면만 실동작 유지, 그 외(BE만 / FE만 / 둘 다 미완)는 모킹이며 **백엔드 연결은 작업 범위 외**. (화면별 FE/BE 상태 축은 §2 구현 컬럼에서 다룬다.) **설계 권위(캡처) ≠ 반영 모드(구현 상태)** — 설계 권위 재정렬은 `docs/yuwon/spec-capture-realign` 브랜치(이슈 #41)에서 완료됨.
- **산출물**: 신규 작성된 `docs/design-pages-spec/_prototype-realign.md`.
- **위임**: 섹션별 구체 서술·diff 판정·mismatch 재평가·화면별 FE/BE 상태 판정은 그 작업에서 분석.

### Step 4 — 화면별 spec 작성 (루프, 그룹 단위)
- **작업**: 화면마다 spec 블록을 작성 — 구 블록(develop 히스토리)을 참조 베이스로 포팅·갱신하고 구조·구현 매핑을 더한다. 그룹 단위로 순차(Auth → Main → 기록 → 마이 → 스토리).
- **방식**: 화면별로 `structure/<id>.json` + `captures/<id>-{app,web}.png` + **구 spec 블록**(`git show develop:docs/design-pages-spec/<group>.md`)을 근거로 제시하고, **자동으로 못 얻는 것만** 사용자에게 확정 — (a) 가져갈 영역/컴포넌트 (b) `frontend/src/...` 매핑 경로 (c) 프로토타입 대비 델타. (앱/웹 프레임 구분은 자동 — 묻지 않음.) 확정 내용을 화면 블록에 작성(구 9불릿 스키마 + 신규 2항목)하고 §6.2 체크리스트 행을 갱신.
- **산출물**: 신규 작성된 `{auth,main,capture,my,story}.md` + 갱신된 체크리스트.
- **위임**: 화면별 가져갈 영역·매핑·델타의 구체 분석, 구 블록 포팅 범위는 그 화면 작업에서.

## 4. 산출물 정의 (결과물이 담아야 할 것 — 추상)

| 산출물 | 담아야 할 것(추상) |
|---|---|
| `structure/_routes.json` | 렌더된 `window.ROUTES` 레지스트리 전체(화면별 식별·그룹·라벨·앱/웹·전이). |
| `structure/<id>.json` | 화면의 app/web별 DOM 아웃라인 · 인터랙티브 요소 목록(대표 셀렉터·라벨 포함) · a11y 트리. 셀렉터/구조를 살린다(픽셀 요약 금지). |
| `captures/<id>-{app,web}.png` | 쇼케이스 크롬을 배제한 순수 앱/웹 화면 캡처(앱 전용은 app만). |
| `_prototype-realign.md`(신규 작성) | 새 ROUTES 기준 인벤토리 + 구(develop) 대비 diff + 런타임/크롬/mismatch 재검증 + **FE/BE 작업 모드 반영 정책**(둘 다 완료→실동작 유지, 그 외→모킹·백엔드 연결 범위 외; §6 반영 방법/§2 구현 상태에 수록). |
| spec 화면 블록(신규 작성) | 구 9불릿 스키마(prototype.id·app/web 컴포넌트·vue·route·transitions·behavior·QA — develop 히스토리 참조·갱신) + ① 추출 구조 요약(아웃라인·핵심 셀렉터·인터랙티브) ② 구현 매핑(영역 · `frontend/src` 경로 · 델타). |

> 필드 이름·정확한 형식·마크다운 구조는 각 Step 실행에서 정한다(위임).

## 5. 위임 원칙 — 이 문서가 정의하지 **않는** 것

이 문서는 what/process/deliverable만 정의한다. 다음 **구체 분석은 각 Step 실행이 수행**한다:

- 구조 JSON의 직렬화 스키마·필드·가지치기 한도, 대표 CSS 셀렉터 산출 방식, a11y 스냅샷 옵션 (Step 1).
- ROUTES 구↔신 diff의 판정과 인벤토리 표 재구성, `_prototype-realign.md` 섹션별 서술 (Step 3).
- 화면별 "가져갈 영역 / frontend 매핑 / 델타"의 구체 분석과 spec 블록의 최종 마크업 (Step 4).

## 6. 진행 체크리스트

### 6.1 단계(Phase)

- [x] **Step 0** 환경 — playwright 준비 (브랜치: 사용자 결정으로 현재 `feat/yuwon/design-update-f5`에 직접 커밋 — 새 브랜치 없음. 헌장의 'develop 분기'는 전제 파일이 develop에 없어 무효)
- [x] **Step 1** 추출 도구 — `extract-structure.mjs` 작성 + 시범 검증 (authLogin·home) — f5가 와이어프레임이라 인터랙티브는 `cursor:pointer` 어포던스로 탐지, 형제 캡 24
- [x] **Step 2** 일괄 추출 — 전 52화면 `structure/<id>.json`·캡처(app 52 / web 42) 생성. ROUTES 51→52(`searchResults` 신규). 도구가 `ROUTES[cap]==null` 프레임(앱 전용 10화면의 "별도 화면 없음" web placeholder)을 마스킹하도록 수정 — `appWeb.web=false`·`frames.web` 미생성
- [x] **Step 3** 인벤토리 재정립 — `_prototype-realign.md` 신규 작성. 새 ROUTES(52) 권위 인벤토리 + 구↔신 diff(`searchResults` 1건 추가, 삭제·이름변경 없음) + §2 화면별 FE/BE 상태(코드베이스 인덱스 조사) + §6 모킹/실동작 반영 정책. §3~§5 크롬·mismatch 는 구 develop realign 승계 + 스폿 캡처 재검증
- [x] **Step 4** 화면별 spec 작성 — 그룹 단위 루프(아래 §6.2) 완료(Auth·Main·기록·마이①·마이②·스토리 6세션). 산출물 `{auth,main,capture,my,story}.md` 전 화면 `confirmed`·`enriched` ✅

### 6.2 화면별

범례: `✅` 완료 · `☐` 미진행. 열 의미 — **structure**=구조 JSON 추출 · **capture**=캡처 재생성 · **confirmed**=가져갈 영역·매핑·델타 사용자 확정 · **enriched**=spec 블록 2항목 보강.

> **seed 주석.** 아래 표는 본래 develop 히스토리의 구 `_prototype-realign.md` §2(2026-06-15, 구 ROUTES 51개) 기준 last-known seed였고, **Step 2에서 새 `structure/_routes.json`(52개)과 reconcile**해 1:1로 갱신했다 — 추가 `searchResults` 1행(Main), 삭제·이름변경 없음. `📱`=앱 전용(web 없음, 추출 시 `frames.web` 미생성·캡처 없음). 구 파일은 이 브랜치에서 삭제됨(`git show develop:docs/design-pages-spec/_prototype-realign.md`).

#### Auth · 진입 (8)
| id | label | structure | capture | confirmed | enriched | notes |
|---|---|---|---|---|---|---|
| `auth` | 진입 시작 화면 | ✅ | ✅ | ✅ | ✅ | 실동작 |
| `authLogin` | 이메일 로그인 | ✅ | ✅ | ✅ | ✅ | 수직 슬라이스 1화면 (`auth.md`) |
| `authForgot1` | 비밀번호 찾기(이메일) | ✅ | ✅ | ✅ | ✅ | 모킹(BE 미구현) |
| `authForgot2` | 비밀번호 재설정 | ✅ | ✅ | ✅ | ✅ | 모킹(BE 미구현) |
| `authSignup` | 이메일 가입 STEP1 | ✅ | ✅ | ✅ | ✅ | 실동작 |
| `onboard` | 개인정보 STEP1(닉네임) | ✅ | ✅ | ✅ | ✅ | 실동작 |
| `onboard2` | 앱 STEP2(신체정보) | ✅ | ✅ | ✅ | ✅ | 📱 web 없음 · 실동작 |
| `onboard3` | 앱 STEP3(목표) | ✅ | ✅ | ✅ | ✅ | 📱 web 없음 · 실동작 |

#### Main (10)
| id | label | structure | capture | confirmed | enriched | notes |
|---|---|---|---|---|---|---|
| `home` | 홈 · 대시보드 | ✅ | ✅ | ✅ | ✅ | 실동작 (추세·추천 FE 미배선) |
| `fabPicker` | FAB 선택 시트 | ✅ | ✅ | ✅ | ✅ | 📱 web 없음 · 모킹(스토리 미연결) |
| `feed` | 레시피 | ✅ | ✅ | ✅ | ✅ | 실동작 |
| `feedSearch` | 검색(앱+웹) | ✅ | ✅ | ✅ | ✅ | 실동작 |
| `searchResults` | 검색 결과 (목록) | ✅ | ✅ | ✅ | ✅ | ROUTES 신규 · feedSearch 페이지 통합 · 실동작 |
| `recommend` | 요리 추천 | ✅ | ✅ | ✅ | ✅ | 미구현(planned) · `/recommend` dead-link · BE 부재 |
| `detail` | 영상/레시피 상세 | ✅ | ✅ | ✅ | ✅ | 실동작 |
| `detailChapter` | 따라 만들기 탭 | ✅ | ✅ | ✅ | ✅ | 실동작 · 서브탭(라우트 없음) |
| `detailNutrition` | 영양 탭 | ✅ | ✅ | ✅ | ✅ | 실동작 · 서브탭(라우트 없음) |
| `chatbot` | 츄츄츄 챗봇 | ✅ | ✅ | ✅ | ✅ | 실동작 |

#### 기록 플로우 (6)
| id | label | structure | capture | confirmed | enriched | notes |
|---|---|---|---|---|---|---|
| `capture1` | STEP1 식사+사진(1장) | ✅ | ✅ | ✅ | ✅ | 실동작 (분석 stub · 갤러리 file input 통합) |
| `capture2` | STEP2 갤러리(1장) | ✅ | ✅ | ✅ | ✅ | 📱 web 없음 · 미구현(planned, STEP1 file input 대체) |
| `capture3` | STEP3 하단 스낵바 | ✅ | ✅ | ✅ | ✅ | 실동작 · 전역 스낵바(App.vue 상주 · 라우트 없음) |
| `photoAnalysis` | 사진 분석 결과 | ✅ | ✅ | ✅ | ✅ | 실동작 (분석 stub) |
| `photoAnalysisEdit` | 분석 결과 수정 | ✅ | ✅ | ✅ | ✅ | 실동작 (§2 ◐→정정) · 편집 모드 토글(라우트 없음) |
| `foodAdd` | 음식 추가(검색) | ✅ | ✅ | ✅ | ✅ | 실동작 · BottomSheet(라우트 없음) |

#### 마이 (24)
| id | label | structure | capture | confirmed | enriched | notes |
|---|---|---|---|---|---|---|
| `mypage` | 월간 통계(마이 허브) | ✅ | ✅ | ✅ | ✅ | 실동작(허브 셸) · 월간 통계 FE 미배선 (`my.md`) |
| `settings` | 설정 | ✅ | ✅ | ✅ | ✅ | 실동작(네비 허브) · 5행+로그아웃, 연결/내보내기 비활성 placeholder |
| `setAccount` | 프로필 편집 | ✅ | ✅ | ✅ | ✅ | 실동작 (PATCH `/me` · POST `/me/avatar`) |
| `setPassword` | 비밀번호 변경 | ✅ | ✅ | ✅ | ✅ | FE 구현됨(develop `_planned_` 정정) · **모킹**(BE `/auth/password/change` 부재, MSW) |
| `setLinked` | 연결된 계정 | ✅ | ✅ | ✅ | ✅ | 미구현(planned) · 허브 비활성 placeholder · BE 부재 |
| `setGoal` | 목표 다시 설정 | ✅ | ✅ | ✅ | ✅ | 실동작 (POST `/me/goal/preview` · PUT `/me/goal`) |
| `setExport` | 데이터 내보내기 | ✅ | ✅ | ✅ | ✅ | 미구현(planned) · 허브 비활성 placeholder · BE 부재 |
| `setTerms` | 이용약관 | ✅ | ✅ | ✅ | ✅ | 미구현(planned) · 허브 미노출 · 정적 문서(BE 불요) |
| `setPrivacy` | 개인정보 처리방침 | ✅ | ✅ | ✅ | ✅ | 미구현(planned) · 허브 미노출 · 정적 문서(BE 불요) |
| `photos` | 내 사진 | ✅ | ✅ | ✅ | ✅ | 미구현(planned) · 허브 비활성 탭 · 사진 목록 전용 BE 부재(끼니 파생) (`my.md`) |
| `saved` | 저장한 레시피 | ✅ | ✅ | ✅ | ✅ | 실동작 (`GET /me/saved`) · 정렬 query SoT · cursor 무한 스크롤 |
| `myVideos` | 내 영상 | ✅ | ✅ | ✅ | ✅ | FE 구현됨(#22, develop `_planned_` 정정) · **모킹**(`GET /me/recipes` BE 부재, MSW) · `/me/recipes` · status 배지 · 가져오기 CTA 준비중 |
| `myVideoDetail` | 내 영상 상세 | ✅ | ✅ | ✅ | ✅ | 실동작(#22) · `RecipeDetailPage`(`detail`) 재사용 + is_owner 액션(🗑삭제 `DELETE /recipes/{id}` 실배선 · ✎수정 준비중 #23) |
| `myVideoDetailChapter` | 내 영상 · 따라 만들기 | ✅ | ✅ | ✅ | ✅ | 실동작(#22) · `DetailChapterTab` 재사용 · 서브탭(라우트 없음) · `GET /recipes/{id}/chapters` |
| `myVideoDetailNutrition` | 내 영상 · 영양 | ✅ | ✅ | ✅ | ✅ | 실동작(#22) · `DetailNutritionTab` 재사용 · 서브탭(라우트 없음) · 영양 `GET /recipes/{id}` |
| `importVideo` | 영상 가져오기(링크) | ✅ | ✅ | ✅ | ✅ | 미구현(planned) · `POST /my-recipes/import` BE 부재(develop endpoint stale 정정) |
| `importVideo2` | 영상 가져오기(진행 중) | ✅ | ✅ | ✅ | ✅ | 미구현(planned) · ASYNC 폴링 · `GET /my-recipes/{id}/status` BE 부재 |
| `importVideo3` | 영상 가져오기(등록 후 수정) | ✅ | ✅ | ✅ | ✅ | 미구현(planned) · 편집 BE 실재(PATCH·PUT) · `publish` 부재 · 앱 풀스크린/웹 인라인 |
| `importEditNutrition` | 칼로리·영양 편집 | ✅ | ✅ | ✅ | ✅ | 📱 web 없음 · 미구현(planned) · `PATCH /recipes/{id}/nutrition` 실재 |
| `importEditIng` | 재료 편집 | ✅ | ✅ | ✅ | ✅ | 📱 web 없음 · 미구현(planned) · `PUT /recipes/{id}/ingredients` 실재 |
| `importEditStep` | 조리단계 편집 | ✅ | ✅ | ✅ | ✅ | 📱 web 없음 · 미구현(planned) · `PUT /recipes/{id}/steps` 실재 |
| `storyLib` | 스토리 라이브러리 | ✅ | ✅ | ✅ | ✅ | 미구현(planned) · 허브 비활성 탭 · BE 목록/삭제 실재(`GET /me/stories`·`DELETE /stories/{id}`) |
| `storyLibActions` | 스토리 꾹 누름 | ✅ | ✅ | ✅ | ✅ | 📱 web 없음 · 미구현(planned) · 오버레이(라우트 없음, foodAdd 선례) · 삭제 BE 실재 |
| `shareSheet` | 공유 선택(카톡/인스타) | ✅ | ✅ | ✅ | ✅ | 미구현(planned) · 오버레이(라우트 없음) · BE 불요(네이티브/Web Share API) |

#### 스토리 (4)
| id | label | structure | capture | confirmed | enriched | notes |
|---|---|---|---|---|---|---|
| `story` | 스토리 제작(9:16) | ✅ | ✅ | ✅ | ✅ | 미구현(planned) · 생성 BE 실재(`POST /stories`) · 캔버스 클라 합성 |
| `storyShareSheet` | 공유 선택 팝업 | ✅ | ✅ | ✅ | ✅ | 📱 web 없음 · 미구현(planned) · 오버레이(라우트 없음) · BE 불요(네이티브 공유) |
| `storyPick` | 앱 사진 선택(최대3장) | ✅ | ✅ | ✅ | ✅ | 📱 web 없음 · 미구현(planned) · 소스 BE 실재(`GET /stories/photo-sources`) |
| `storyDone` | 완성 스토리 확인 | ✅ | ✅ | ✅ | ✅ | 미구현(planned) · 상세/삭제 BE 실재(`GET`·`DELETE /stories/{id}`) |
