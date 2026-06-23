# 페이지 명세 — 스토리

기반 프로토타입: `docs/prototype/f5-standalone.html` (런타임 SPA)

> **작성 상태.** 스토리 그룹 **4화면 전체 작성 완료**(Step 4 그룹 루프 6/6 · 루프 마지막). `story` · `storyShareSheet` · `storyPick` · `storyDone`. 각 블록 = 9불릿 스키마 + 구조 요약 · 구현 매핑 2항목. **4화면 모두 구현 완료**(origin/develop 기준) — `features/story/` 신설, FE 라우트/컴포넌트 구현됨. **스토리 BE는 전부 실재**(`StoryController`·`MyStoryController`: `GET /stories/photo-sources` · `POST /stories` · `GET`/`DELETE /stories/{id}` · `GET /me/stories`, `docs/API.md §10`). FE 부재 시 권위 = BE·API.md. 공유(`storyShareSheet`)는 네이티브/Web Share API·SDK라 BE 불요. 진행 추적은 `_structure-rebuild-plan.md` §6.2. ⚠️ 라이브러리 화면(`storyLib`·`storyLibActions`·`shareSheet`)은 **별개 그룹** — `my.md`(마이②) 참조.
>
> **권위 재정렬(2026-06-23).** 본 명세의 **설계 권위 = F5 캡처(`captures/<id>-{app,web}.png`) + 구조(`structure/<id>.json`)**다. 각 화면의 **프로토타입 대비 델타는 "현 구현이 정답"이 아니라 캡처에 맞춰야 할 정합 대상(구현 갭)**으로 읽으며 `[LAYOUT]`/`[VISUAL]`/`[FUNCTIONAL]`/`[COSMETIC]`/`[PLANNED]` 태그로 분류한다. **`[IMPROVE]` 항목 없음**(스토리 그룹). **인벤토리 권위**(어떤 화면이 존재하나 = `window.ROUTES`)와 **반영 모드**(`실동작|모킹|미구현`, 현 코드 상태의 사실 진술)는 본 재정렬과 무관. 정합 구현은 이슈 #41~#45 추적, **이번 변경은 문서만(코드 0)**.

## 프로토타입 진입 방법

1. `docs/prototype/냠냠 프로토타입 (F5 디자인) · standalone.html` 을 브라우저로 연다.
2. 좌측 사이드바에서 라벨 클릭, 또는 콘솔에서 `window.__navTo('<route.id>')` 실행.
3. 모바일 프레임(앱) + 웹 프레임이 좌우 동시 렌더. 📱 표시는 앱 전용 (웹 프레임 없음).
4. 기계 추출 근거 — 구조: `node docs/prototype/extract-structure.mjs <id>` → `docs/prototype/structure/<id>.json`(아웃라인·인터랙티브·a11y) · 캡처: `node docs/prototype/capture-screens.mjs <id>` → `docs/design-pages-spec/captures/<id>-{app,web}.png`. 레지스트리 권위는 `structure/_routes.json`(`{ id, group, label, app, web, to }`).

## 카테고리 공통 규약

- **작성 플로우(앱 ↔ 웹 차이)**: 앱은 다단계 — [storyPick](#storypick)(끼니 사진 선택, 앱 전용) → [story](#story)(9:16 작성) → [storyDone](#storydone)(완성 확인), [storyShareSheet](#storysharesheet)는 작성 중 오버레이. **웹은 단일 [story](#story) 페이지에 사진 picker·공유를 인라인 통합**(별도 `storyPick`/`storyShareSheet` 화면 없음 — 둘 다 `web: null`). 웹 공통 헤더는 `AppLayout` 글로벌 바(로고·홈/레시피/추천·검색·끼니/영상/스토리 액션).
- **이미지 합성·공유 = 전적으로 클라이언트 책임**(API.md §10): BE는 **선택 끼니 + 합계 데이터만 제공·저장**(서버 렌더 없음). 합계(kcal·탄단지)는 생성 시점 **스냅샷 고정**(불변). `photos`를 `order_idx` 순 **세로 3×1 스택**(1~3장) → 클라가 canvas 합성(좌상단 날짜·우상단 로고·하단 총kcal·탄단지 바). ⚠️ `photo_url`은 끼니 원본의 **presigned S3 URL**(짧은 TTL) — 과거 스토리 재합성/공유 시 `GET /stories/{id}`로 **URL 재발급** 후 그린다(장기 캐시·하드코딩 금지).
- **실 BE 표면**: `StoryController`(`GET /stories/photo-sources?date=` · `POST /stories` · `GET /stories/{id}` · `DELETE /stories/{id}`) + `MyStoryController`(`GET /me/stories`, 라이브러리는 `my.md`). `photo_ids`(=meal_entry_id)는 **해당 날짜·본인 소유·status=done·사진 있음** 끼니여야 하며 중복/미충족이면 400. 공유 자체는 네이티브/Web Share API·Kakao SDK라 전용 BE 불요.
- **반영 모드**: 4화면 모두 **FE 구현 완료**(origin/develop 기준) — `features/story/` 신설, 라우트/컴포넌트 구현됨. BE도 실재(공유 제외). 실 BE wiring 완료.

---

### story — 스토리 제작 (9:16)

- **prototype.id**: `story`
- **prototype label**: 스토리 제작 (9:16)
- **app component**: `StoryV1` (ROUTES `app`)
- **web component**: `WebV7` (ROUTES `web`)
- **vue file**: `frontend/src/features/story/pages/StoryEditorPage.vue` ✅
- **route**: `/stories/new` (`name: story-new`) — [storyLib](my.md#storylib) "＋ 새로 만들기" / [storyLibActions](my.md#storylibactions) "수정"에서 진입
- **transitions**:
  - → [storyPick](#storypick) — (앱) "🖼 사진 선택" → 끼니 사진 선택
  - → [storyShareSheet](#storysharesheet) — "↗ 공유" → 공유 시트(앱 오버레이)
  - → [storyDone](#storydone) — "📚 저장"(`POST /stories`) → 완성 확인
  - → [storyLib](my.md#storylib) — 저장 후 라이브러리 복귀
  - (프로토타입 ROUTES `to`: `storyShareSheet` · `storyPick` · `storyDone` · `storyLib`)
- **behavior**: **구현 완료.** 프로토타입 — 9:16 캔버스(720×1280) 스토리 작성. 끼니 탭(아침/점심/저녁) + 합계(예 `1,420 KCAL`·탄단지). **앱**은 헤더(× / "스토리 만들기" / 📚 저장) + 사진 슬롯(≤3, "🖼 사진 선택" → [storyPick](#storypick)) + 하단 "↓ 기기에 저장"·"↗ 공유". **웹**은 페이지 내 사진 picker 인라인("식단 사진 선택, 최대 3장, 선택 3/3") + 미리보기 + 저장/공유. 현 상태 — **생성 BE(`POST /stories`, body `{ kind:"today|weekly", photo_ids:[≤3, 배열 순서=표시 순서], date }`)·소재 목록(`GET /stories/photo-sources?date=`)은 실재**하며 FE `StoryEditorPage.vue` + 라우트 구현 완료. **이미지 합성은 클라이언트(canvas)** — 응답 `photos`(`order_idx` 순) 세로 3×1 스택 + 합계 오버레이(§10).
- **QA TODO**:
  - (페이지 구현 PR 에서 작성)
  - **반영=실동작** — FE☑(`StoryEditorPage.vue` 구현) · BE☑(`POST /stories`·`GET /stories/photo-sources` 실재). canvas 합성 클라이언트.
- **구조 요약** (추출 `docs/prototype/structure/story.json` · 캡처 `captures/story-{app,web}.png`):
  - **app 아웃라인**: 상태바(9:41) → 헤더(× · "스토리 만들기" · 📚 저장) → 캔버스(720×1280, 끼니 탭 아침/점심/저녁 + `1,420 KCAL`) → 하단 액션(↓ 기기에 저장 · ↗ 공유).
  - **web 아웃라인**: 공통 헤더(로고 · 홈/레시피/추천 · 🔍 레시피 검색 · ＋끼니/＋영상/✨스토리) → 사진 picker("식단 사진 선택, 최대 3장 · 선택 3/3") → 스토리 미리보기(끼니 탭) → 내보내기(📚 저장 · ↓ 기기에 저장 · K 카카오톡으로 공유).
  - **인터랙티브(tap)**: app 5 — × / 📚 저장 / 🖼 사진 선택 / ↓ 기기에 저장 / ↗ 공유. web 12 — 글로벌 nav · 📚 저장 · ↓ 기기에 저장 · K 카카오톡으로 공유 등.
- **구현 매핑**:
  - **가져갈 영역**: 9:16 캔버스(끼니 탭 + KCAL·탄단지 오버레이) + 사진 슬롯(≤3) + 기기 저장(PNG)/공유 CTA.
  - **frontend 경로**: 빌드 시 신설(예: `features/story/pages/StoryComposePage.vue`) · `POST /stories`·`GET /stories/photo-sources`(실재) 의존 · canvas 합성 클라이언트.
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] **이미지 합성 클라이언트** — BE는 선택 끼니+합계 데이터만 제공·저장, canvas 합성은 클라이언트 책임. presigned `photo_url` TTL 주의(재합성 시 `GET /stories/{id}` 재발급).
    - [LAYOUT] 웹 split-hero 공통 미구현(단일 컬럼); **앱은 사진 선택 분리([storyPick](#storypick))·웹은 페이지 내 인라인 picker**.
    - [FUNCTIONAL] 저장 시 메타 → 라이브러리([storyLib](my.md#storylib)); presigned `photo_url`은 재합성 시 `GET /stories/{id}` 재발급(§10).

---

### storyShareSheet — 공유 선택 팝업 (앱) 📱

- **prototype.id**: `storyShareSheet`
- **prototype label**: └ 공유 선택 팝업 (앱)
- **app component**: `StoryV1ShareSheet` (ROUTES `app`)
- **web component**: _(앱 전용)_ — ROUTES `web: null` (웹은 [story](#story) 페이지 내 공유로 흡수)
- **vue file**: `frontend/src/features/story/components/StoryShareSurface.vue` ✅ (BottomSheet 오버레이, story 페이지 내)
- **route**: **별도 라우트 아님** — [story](#story) 작성 중 BottomSheet 오버레이, `foodAdd`·`storyLibActions` 선례 동형
- **transitions**:
  - → [story](#story) — "닫기"/배경 → 작성 복귀
  - → [storyLib](my.md#storylib) — 공유 완료 → 라이브러리
  - (프로토타입 ROUTES `to`: `story` · `storyLib`)
- **behavior**: **구현 완료.** 프로토타입 — 앱 전용. [story](#story) 작성 중 "↗ 공유" → BottomSheet "어디로 공유할까요?"(스토리 메타 `1,420 KCAL · TODAY` + 📷 인스타 스토리로 바로 공유 / K 카카오톡으로 공유). 현 상태 — **공유는 네이티브/Web Share API·Kakao SDK라 전용 BE 불요**; 과거 스토리 재공유 시 presigned `photo_url`은 `GET /stories/{id}`로 갱신(§10). FE `StoryShareSurface.vue` 구현 완료. **[my.md `shareSheet`](my.md#sharesheet)(라이브러리/완성본 공유)와 공용 공유 오버레이 컴포넌트로 통합 가능**(앵커는 별개 유지).
- **QA TODO**:
  - (페이지 구현 PR 에서 작성)
  - **반영=실동작** — FE☑(`StoryShareSurface.vue` 구현) · BE 불요(`—`, Web Share API). 인스타/카톡 SDK 연동·이미지 다운로드 폴백은 후속.
- **구조 요약** (추출 `docs/prototype/structure/storyShareSheet.json` · 캡처 `captures/storyShareSheet-app.png`):
  - **app 아웃라인**: 상태바 → 헤더(× · "스토리 만들기" · 저장) → 미리보기(`1,420 KCAL · TODAY`) → 공유 시트 팝업("어디로 공유할까요?" + 📷 인스타 스토리로 바로 공유 / K 카카오톡으로 공유).
  - **web 아웃라인**: 없음(앱 전용) — 웹은 [story](#story) 페이지 내 공유 버튼(K 카카오톡)으로 동일 기능.
  - **인터랙티브(tap)**: app 0~ — 인스타 / 카카오 / 배경(닫기) (와이어프레임 시맨틱 미검출).
- **구현 매핑**:
  - **가져갈 영역**: "어디로 공유할까요?" 시트(📷 인스타 스토리 / K 카카오톡) + 스토리 메타(KCAL·날짜).
  - **frontend 경로**: 빌드 시 [story](#story) 페이지 BottomSheet(`shared/design-system/BottomSheet.vue` 재사용, `foodAdd` 선례) · **[my.md `shareSheet`](my.md#sharesheet)와 공용** · BE 불요.
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] **카카오·인스타 SDK 연동 미구현** — Web Share API + 폴백 구현됨. 전용 BE 불요(네이티브 공유). 후속.
    - [LAYOUT] **별도 라우트 아님** — story 작성 플로우 오버레이 · 앱 전용(웹은 story 인라인 공유로 흡수) · 인스타/카톡 SDK는 후속.

---

### storyPick — 앱 사진 선택 (최대3장) 📱

- **prototype.id**: `storyPick`
- **prototype label**: └ 앱 사진 선택 (최대3장)
- **app component**: `StoryPhotoPickV1` (ROUTES `app`)
- **web component**: _(앱 전용)_ — ROUTES `web: null` (웹은 [story](#story) 페이지 인라인 picker로 흡수)
- **vue file**: `frontend/src/features/story/pages/StoryPhotoPickerPage.vue` ✅
- **route**: `/stories/new/photos` (`name: story-photo-picker`) — [story](#story) 진입 전 앱 사진 선택 단계(앱 전용)
- **transitions**:
  - → [story](#story) — "다음 →" 선택 확정 → 작성 캔버스
  - (프로토타입 ROUTES `to`: `story`)
- **behavior**: **구현 완료.** 프로토타입 — 앱 전용. [story](#story) "🖼 사진 선택" → "사진 선택"(× · "다음 →"). 안내("스토리에 넣을 사진, 오늘 내가 올린 식단 사진 중 최대 3장" · "💡 선택한 순서대로 스토리에 배치됩니다") + 선택 순서 리스트("선택 순서 3/3": 아침-1·점심-2·저녁-3, × 제거) + 오늘 갤러리("오늘 (5월 15일)" 끼니별 사진). 현 상태 — **소재 BE(`GET /stories/photo-sources?date=`, `StoryController`)는 실재** — 그날 **분석완료·사진 있는 끼니**만 반환(`{ meal_entry_id, slot, slot_label, photo_url, eaten_at, kcal, carb_g, protein_g, fat_g }`); FE `StoryPhotoPickerPage.vue` + 라우트 구현 완료. **OS 갤러리 아님** — 새 업로드 없이 기존 분석완료 끼니에서 선택(§10).
- **QA TODO**:
  - (페이지 구현 PR 에서 작성)
  - **반영=실동작** — FE☑(`StoryPhotoPickerPage.vue` 구현) · BE☑(`GET /stories/photo-sources` 실재). ≤3 선택·순서 지정·400 처리 구현됨.
- **구조 요약** (추출 `docs/prototype/structure/storyPick.json` · 캡처 `captures/storyPick-app.png`):
  - **app 아웃라인**: 상태바 → 헤더(× · "사진 선택" · 다음 →) → 안내(최대 3장 · 💡 선택 순서대로 배치) → 선택 순서 리스트("선택 순서 3/3": 아침-1·점심-2·저녁-3 · × 제거) → 오늘 갤러리("오늘 (5월 15일)" 끼니별 12장).
  - **web 아웃라인**: 없음(앱 전용) — 웹은 [story](#story) 페이지 인라인 picker("식단 사진 선택, 최대 3장")로 흡수.
  - **인터랙티브(tap)**: app 3 — × / 다음 → / 스토리 만들기 →.
- **구현 매핑**:
  - **가져갈 영역**: 오늘 끼니 사진 갤러리(끼니별 그룹) + 선택 순서 리스트(≤3, 순서 배지·× 제거) + "다음 →".
  - **frontend 경로**: 빌드 시 신설(예: `features/story/pages/StoryPhotoPickPage.vue`) · `GET /stories/photo-sources?date=`(실재) 의존.
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] **OS 갤러리 아닌 그날 분석완료 끼니 사진 한정** — `GET /stories/photo-sources` BE 한정, 새 사진 업로드 불가. 캡처 기준 정합 확인 필요.
    - [FUNCTIONAL] **앱 전용**(웹은 story 인라인 picker로 흡수) · 소스 = OS 갤러리 아닌 **그날 분석완료 끼니 사진**(BE 한정) · **선택 순서 = 표시 순서**(`photo_ids` 배열 순).

---

### storyDone — 완성 스토리 확인 (저장됨)

- **prototype.id**: `storyDone`
- **prototype label**: └ 완성 스토리 확인 (저장됨)
- **app component**: `StoryDoneV1` (ROUTES `app`)
- **web component**: `WebStoryDoneV1` (ROUTES `web`)
- **vue file**: `frontend/src/features/story/pages/StoryCompletePage.vue` ✅
- **route**: `/stories/:id/complete` (`name: story-complete`) — [story](#story) 저장 후 진입 / [storyLib](my.md#storylib) 카드 진입
- **transitions**:
  - → [storyShareSheet](#storysharesheet) — "↗ 공유" → 공유 시트
  - → [storyLib](my.md#storylib) — ← / 삭제(`DELETE /stories/{id}`) 후 → 라이브러리
  - (프로토타입 ROUTES `to`: `storyShareSheet` · `storyLib`)
- **behavior**: **구현 완료.** 프로토타입 — 완성·저장된 스토리 확인. **앱** 헤더(← · "완성된 스토리" · 720×1280 · 🗑 삭제) + 미리보기(720×1280 끼니 탭) + 잠금 안내("🔒 완성된 스토리는 수정할 수 없어요. 다시 저장하거나 공유만 할 수 있어요.") + 하단(↓ 기기에 저장 · ↗ 공유). **웹** 완성 카드(✓ 완성됨 · 720×1280) + 메타("2026년 5월 15일 · 단일 템플릿 · 라이브러리 저장됨") + 동일 잠금 안내 + 액션(↓ 기기에 저장 · K 카카오톡으로 공유 · 🗑 스토리 삭제). 현 상태 — **단건 조회 BE(`GET /stories/{id}`, 재렌더·공유용 photos+합계)·삭제(`DELETE /stories/{id}`)는 실재**; FE `StoryCompletePage.vue` + 라우트 구현 완료. 완성본 **read-only(편집 불가)** — 재저장/공유만. presigned `photo_url`은 `GET /stories/{id}`로 갱신해 재합성(§10).
- **QA TODO**:
  - (페이지 구현 PR 에서 작성)
  - **반영=실동작** — FE☑(`StoryCompletePage.vue` 구현) · BE☑(`GET`·`DELETE /stories/{id}` 실재). presigned `photo_url` 재발급 후 재합성.
- **구조 요약** (추출 `docs/prototype/structure/storyDone.json` · 캡처 `captures/storyDone-{app,web}.png`):
  - **app 아웃라인**: 상태바 → 헤더(← · "완성된 스토리" · 720×1280 · 🗑 삭제) → 미리보기(720×1280 끼니 탭 + 합계) → 잠금 안내(🔒 수정 불가) → 하단 액션(↓ 기기에 저장 · ↗ 공유).
  - **web 아웃라인**: 공통 헤더 → 완성 카드(✓ 완성됨 · "완성된 스토리" · 720×1280) → 메타("2026년 5월 15일 · 단일 템플릿 · 라이브러리 저장됨") → 잠금 안내 → 액션(↓ 기기에 저장 · K 카카오톡으로 공유 · 🗑 스토리 삭제).
  - **인터랙티브(tap)**: app 4 — ← / 🗑 삭제 / ↓ 기기에 저장 / ↗ 공유. web 12 — 글로벌 nav · ↓ 기기에 저장 · K 카카오톡으로 공유 · 🗑 스토리 삭제.
- **구현 매핑**:
  - **가져갈 영역**: 완성 스토리 미리보기(720×1280) + 잠금 안내(수정 불가 · 재저장/공유만) + 기기 저장/공유/삭제.
  - **frontend 경로**: 빌드 시 신설(예: `features/story/pages/StoryDonePage.vue`) · `GET /stories/{id}`·`DELETE /stories/{id}`(실재) 의존.
  - **프로토타입 대비 델타**:
    - [FUNCTIONAL] **재합성 presigned URL 갱신** — 과거 스토리 재공유/다운로드 시 `GET /stories/{id}` 재발급 후 canvas 재합성 필요(TTL 만료 대응).
    - [FUNCTIONAL] 완성본 read-only(편집 불가); 웹은 메타 카드(생성일·템플릿·라이브러리 저장됨) + 동일 액션.
    - [FUNCTIONAL] 공유는 [storyShareSheet](#storysharesheet)/[shareSheet](my.md#sharesheet) 위임; presigned `photo_url`은 `GET /stories/{id}` 재발급 후 재합성.
