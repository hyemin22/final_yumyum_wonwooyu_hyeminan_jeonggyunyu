# 페이지 명세 — 스토리

기반 프로토타입: `docs/prototype/f5-standalone.html` (런타임 SPA)

> **작성 상태.** 스토리 그룹 **4화면 전체 작성 완료**(Step 4 그룹 루프 6/6 · 루프 마지막). `story` · `storyShareSheet` · `storyPick` · `storyDone`. 각 블록 = 9불릿 스키마 + 구조 요약 · 구현 매핑 2항목. **4화면 모두 미구현(planned)** — FE 라우트/컴포넌트 부재(`frontend/src/features/story/` 없음)이나 **스토리 BE는 전부 실재**(`StoryController`·`MyStoryController`: `GET /stories/photo-sources` · `POST /stories` · `GET`/`DELETE /stories/{id}` · `GET /me/stories`, `docs/API.md §10`). FE 부재 시 권위 = BE·API.md. 공유(`storyShareSheet`)는 네이티브/Web Share API·SDK라 BE 불요. 진행 추적은 `_structure-rebuild-plan.md` §6.2. ⚠️ 라이브러리 화면(`storyLib`·`storyLibActions`·`shareSheet`)은 **별개 그룹** — `my.md`(마이②) 참조.
>>>>>>> develop

## 프로토타입 진입 방법

1. `docs/prototype/냠냠 프로토타입 (F5 디자인) · standalone.html` 을 브라우저로 연다.
2. 좌측 사이드바에서 라벨 클릭, 또는 콘솔에서 `window.__navTo('<route.id>')` 실행.
3. 모바일 프레임(앱) + 웹 프레임이 좌우 동시 렌더. 📱 표시는 앱 전용 (웹 프레임 없음).
4. 기계 추출 근거 — 구조: `node docs/prototype/extract-structure.mjs <id>` → `docs/prototype/structure/<id>.json`(아웃라인·인터랙티브·a11y) · 캡처: `node docs/prototype/capture-screens.mjs <id>` → `docs/design-pages-spec/captures/<id>-{app,web}.png`. 레지스트리 권위는 `structure/_routes.json`(`{ id, group, label, app, web, to }`).

## 카테고리 공통 규약

- **작성 플로우(앱 ↔ 웹 차이)**: 앱은 다단계 — [storyPick](#storypick)(끼니 사진 선택, 앱 전용) → [story](#story)(9:16 작성) → [storyDone](#storydone)(완성 확인), [storyShareSheet](#storysharesheet)는 작성 중 오버레이. **웹은 단일 [story](#story) 페이지에 사진 picker·공유를 인라인 통합**(별도 `storyPick`/`storyShareSheet` 화면 없음 — 둘 다 `web: null`). 웹 공통 헤더는 `AppLayout` 글로벌 바(로고·홈/레시피/추천·검색·끼니/영상/스토리 액션).
- **이미지 합성·공유 = 전적으로 클라이언트 책임**(API.md §10): BE는 **선택 끼니 + 합계 데이터만 제공·저장**(서버 렌더 없음). 합계(kcal·탄단지)는 생성 시점 **스냅샷 고정**(불변). `photos`를 `order_idx` 순 **세로 3×1 스택**(1~3장) → 클라가 canvas 합성(좌상단 날짜·우상단 로고·하단 총kcal·탄단지 바). ⚠️ `photo_url`은 끼니 원본의 **presigned S3 URL**(짧은 TTL) — 과거 스토리 재합성/공유 시 `GET /stories/{id}`로 **URL 재발급** 후 그린다(장기 캐시·하드코딩 금지).
- **실 BE 표면**: `StoryController`(`GET /stories/photo-sources?date=` · `POST /stories` · `GET /stories/{id}` · `DELETE /stories/{id}`) + `MyStoryController`(`GET /me/stories`, 라이브러리는 `my.md`). `photo_ids`(=meal_entry_id)는 **해당 날짜·본인 소유·status=done·사진 있음** 끼니여야 하며 중복/미충족이면 400. 공유 자체는 네이티브/Web Share API·Kakao SDK라 전용 BE 불요.
- **반영 모드**: 4화면 모두 **FE 미구현(planned)** — 라우트/컴포넌트/`features/story/` 부재. BE는 위 표면 실재(공유 제외). FE 부재 시 권위 = BE·API.md(`§10`). 새 BE wiring은 범위 외.

---

### story — 스토리 제작 (9:16)

- **prototype.id**: `story`
- **prototype label**: 스토리 제작 (9:16)
- **app component**: `StoryV1` (ROUTES `app`)
- **web component**: `WebV7` (ROUTES `web`)
- **vue file**: _미구현(planned)_ — 라우트/컴포넌트 없음
- **route**: _미구현_ — 진입 미연결(작성 플로우 · [storyLib](my.md#storylib) "＋ 새로 만들기" / [storyLibActions](my.md#storylibactions) "수정"에서 진입 예정)
- **transitions**:
  - → [storyPick](#storypick) — (앱) "🖼 사진 선택" → 끼니 사진 선택
  - → [storyShareSheet](#storysharesheet) — "↗ 공유" → 공유 시트(앱 오버레이)
  - → [storyDone](#storydone) — "📚 저장"(`POST /stories`) → 완성 확인
  - → [storyLib](my.md#storylib) — 저장 후 라이브러리 복귀
  - (프로토타입 ROUTES `to`: `storyShareSheet` · `storyPick` · `storyDone` · `storyLib`)
- **behavior**: **미구현.** 프로토타입 — 9:16 캔버스(720×1280) 스토리 작성. 끼니 탭(아침/점심/저녁) + 합계(예 `1,420 KCAL`·탄단지). **앱**은 헤더(× / "스토리 만들기" / 📚 저장) + 사진 슬롯(≤3, "🖼 사진 선택" → [storyPick](#storypick)) + 하단 "↓ 기기에 저장"·"↗ 공유". **웹**은 페이지 내 사진 picker 인라인("식단 사진 선택, 최대 3장, 선택 3/3") + 미리보기 + 저장/공유. 현 상태 — **생성 BE(`POST /stories`, body `{ kind:"today|weekly", photo_ids:[≤3, 배열 순서=표시 순서], date }`)·소재 목록(`GET /stories/photo-sources?date=`)은 실재**하나 FE 라우트/컴포넌트 미구현. **이미지 합성은 클라이언트(canvas)** — 응답 `photos`(`order_idx` 순) 세로 3×1 스택 + 합계 오버레이(§10).
- **QA TODO**:
  - (페이지 구현 PR 에서 작성)
  - **반영=미구현(planned)** — FE☐ · 생성/소재 BE 실재(`POST /stories`·`GET /stories/photo-sources`). 캔버스 합성·PNG 다운로드·웹 인라인 picker UX 정의 필요.
- **구조 요약** (추출 `docs/prototype/structure/story.json` · 캡처 `captures/story-{app,web}.png`):
  - **app 아웃라인**: 상태바(9:41) → 헤더(× · "스토리 만들기" · 📚 저장) → 캔버스(720×1280, 끼니 탭 아침/점심/저녁 + `1,420 KCAL`) → 하단 액션(↓ 기기에 저장 · ↗ 공유).
  - **web 아웃라인**: 공통 헤더(로고 · 홈/레시피/추천 · 🔍 레시피 검색 · ＋끼니/＋영상/✨스토리) → 사진 picker("식단 사진 선택, 최대 3장 · 선택 3/3") → 스토리 미리보기(끼니 탭) → 내보내기(📚 저장 · ↓ 기기에 저장 · K 카카오톡으로 공유).
  - **인터랙티브(tap)**: app 5 — × / 📚 저장 / 🖼 사진 선택 / ↓ 기기에 저장 / ↗ 공유. web 12 — 글로벌 nav · 📚 저장 · ↓ 기기에 저장 · K 카카오톡으로 공유 등.
- **구현 매핑**:
  - **가져갈 영역**: 9:16 캔버스(끼니 탭 + KCAL·탄단지 오버레이) + 사진 슬롯(≤3) + 기기 저장(PNG)/공유 CTA.
  - **frontend 경로**: 빌드 시 신설(예: `features/story/pages/StoryComposePage.vue`) · `POST /stories`·`GET /stories/photo-sources`(실재) 의존 · canvas 합성 클라이언트.
  - **프로토타입 대비 델타**:
    - **전체 미구현 FE** — 생성/소재 BE는 실재(이미지 합성은 클라).
    - 웹 split-hero 공통 미구현(단일 컬럼); **앱은 사진 선택 분리([storyPick](#storypick))·웹은 페이지 내 인라인 picker**.
    - 저장 시 메타 → 라이브러리([storyLib](my.md#storylib)); presigned `photo_url`은 재합성 시 `GET /stories/{id}` 재발급(§10).

---

### storyShareSheet — 공유 선택 팝업 (앱) 📱

- **prototype.id**: `storyShareSheet`
- **prototype label**: └ 공유 선택 팝업 (앱)
- **app component**: `StoryV1ShareSheet` (ROUTES `app`)
- **web component**: _(앱 전용)_ — ROUTES `web: null` (웹은 [story](#story) 페이지 내 공유로 흡수)
- **vue file**: _미구현(planned)_ — 라우트/컴포넌트 없음
- **route**: _미구현_ — **별도 라우트 아님** — [story](#story) 작성 중 공유 오버레이(`foodAdd`·`storyLibActions` 선례 동형)
- **transitions**:
  - → [story](#story) — "닫기"/배경 → 작성 복귀
  - → [storyLib](my.md#storylib) — 공유 완료 → 라이브러리
  - (프로토타입 ROUTES `to`: `story` · `storyLib`)
- **behavior**: **미구현.** 프로토타입 — 앱 전용. [story](#story) 작성 중 "↗ 공유" → BottomSheet "어디로 공유할까요?"(스토리 메타 `1,420 KCAL · TODAY` + 📷 인스타 스토리로 바로 공유 / K 카카오톡으로 공유). 현 상태 — **공유는 네이티브/Web Share API·Kakao SDK라 전용 BE 불요**; 과거 스토리 재공유 시 presigned `photo_url`은 `GET /stories/{id}`로 갱신(§10). FE 라우트/컴포넌트 미구현. **[my.md `shareSheet`](my.md#sharesheet)(라이브러리/완성본 공유)와 공용 공유 오버레이 컴포넌트로 통합 가능**(앵커는 별개 유지).
- **QA TODO**:
  - (페이지 구현 PR 에서 작성)
  - **반영=미구현(planned)** — FE☐ · BE 불요(`—`, 네이티브 공유/Web Share API). 인스타/카톡 SDK 연동·이미지 다운로드 폴백은 구현 시 정의.
- **구조 요약** (추출 `docs/prototype/structure/storyShareSheet.json` · 캡처 `captures/storyShareSheet-app.png`):
  - **app 아웃라인**: 상태바 → 헤더(× · "스토리 만들기" · 저장) → 미리보기(`1,420 KCAL · TODAY`) → 공유 시트 팝업("어디로 공유할까요?" + 📷 인스타 스토리로 바로 공유 / K 카카오톡으로 공유).
  - **web 아웃라인**: 없음(앱 전용) — 웹은 [story](#story) 페이지 내 공유 버튼(K 카카오톡)으로 동일 기능.
  - **인터랙티브(tap)**: app 0~ — 인스타 / 카카오 / 배경(닫기) (와이어프레임 시맨틱 미검출).
- **구현 매핑**:
  - **가져갈 영역**: "어디로 공유할까요?" 시트(📷 인스타 스토리 / K 카카오톡) + 스토리 메타(KCAL·날짜).
  - **frontend 경로**: 빌드 시 [story](#story) 페이지 BottomSheet(`shared/design-system/BottomSheet.vue` 재사용, `foodAdd` 선례) · **[my.md `shareSheet`](my.md#sharesheet)와 공용** · BE 불요.
  - **프로토타입 대비 델타**:
    - **전체 미구현 FE** — 전용 BE 없음(네이티브 공유).
    - **별도 라우트 아님** — story 작성 플로우 오버레이 · 앱 전용(웹은 story 인라인 공유로 흡수) · 인스타/카톡 SDK는 후속.

---

### storyPick — 앱 사진 선택 (최대3장) 📱

- **prototype.id**: `storyPick`
- **prototype label**: └ 앱 사진 선택 (최대3장)
- **app component**: `StoryPhotoPickV1` (ROUTES `app`)
- **web component**: _(앱 전용)_ — ROUTES `web: null` (웹은 [story](#story) 페이지 인라인 picker로 흡수)
- **vue file**: _미구현(planned)_ — 라우트/컴포넌트 없음
- **route**: _미구현_ — **별도 라우트 아님 / planned** — [story](#story) 진입 전 앱 사진 선택 단계(앱 전용)
- **transitions**:
  - → [story](#story) — "다음 →" 선택 확정 → 작성 캔버스
  - (프로토타입 ROUTES `to`: `story`)
- **behavior**: **미구현.** 프로토타입 — 앱 전용. [story](#story) "🖼 사진 선택" → "사진 선택"(× · "다음 →"). 안내("스토리에 넣을 사진, 오늘 내가 올린 식단 사진 중 최대 3장" · "💡 선택한 순서대로 스토리에 배치됩니다") + 선택 순서 리스트("선택 순서 3/3": 아침-1·점심-2·저녁-3, × 제거) + 오늘 갤러리("오늘 (5월 15일)" 끼니별 사진). 현 상태 — **소재 BE(`GET /stories/photo-sources?date=`, `StoryController`)는 실재** — 그날 **분석완료·사진 있는 끼니**만 반환(`{ meal_entry_id, slot, slot_label, photo_url, eaten_at, kcal, carb_g, protein_g, fat_g }`); FE 라우트/컴포넌트 미구현. **OS 갤러리 아님** — 새 업로드 없이 기존 분석완료 끼니에서 선택(§10).
- **QA TODO**:
  - (페이지 구현 PR 에서 작성)
  - **반영=미구현(planned)** — FE☐ · 소재 BE 실재(`GET /stories/photo-sources`). ≤3 선택·순서 지정·중복/미충족(400) 처리 UX 정의 필요.
- **구조 요약** (추출 `docs/prototype/structure/storyPick.json` · 캡처 `captures/storyPick-app.png`):
  - **app 아웃라인**: 상태바 → 헤더(× · "사진 선택" · 다음 →) → 안내(최대 3장 · 💡 선택 순서대로 배치) → 선택 순서 리스트("선택 순서 3/3": 아침-1·점심-2·저녁-3 · × 제거) → 오늘 갤러리("오늘 (5월 15일)" 끼니별 12장).
  - **web 아웃라인**: 없음(앱 전용) — 웹은 [story](#story) 페이지 인라인 picker("식단 사진 선택, 최대 3장")로 흡수.
  - **인터랙티브(tap)**: app 3 — × / 다음 → / 스토리 만들기 →.
- **구현 매핑**:
  - **가져갈 영역**: 오늘 끼니 사진 갤러리(끼니별 그룹) + 선택 순서 리스트(≤3, 순서 배지·× 제거) + "다음 →".
  - **frontend 경로**: 빌드 시 신설(예: `features/story/pages/StoryPhotoPickPage.vue`) · `GET /stories/photo-sources?date=`(실재) 의존.
  - **프로토타입 대비 델타**:
    - **전체 미구현 FE** — 소재 BE는 실재.
    - **앱 전용**(웹은 story 인라인 picker로 흡수) · 소스 = OS 갤러리 아닌 **그날 분석완료 끼니 사진**(BE 한정) · **선택 순서 = 표시 순서**(`photo_ids` 배열 순).

---

### storyDone — 완성 스토리 확인 (저장됨)

- **prototype.id**: `storyDone`
- **prototype label**: └ 완성 스토리 확인 (저장됨)
- **app component**: `StoryDoneV1` (ROUTES `app`)
- **web component**: `WebStoryDoneV1` (ROUTES `web`)
- **vue file**: _미구현(planned)_ — 라우트/컴포넌트 없음
- **route**: _미구현_ — 진입 미연결([story](#story) 저장 후 / [storyLib](my.md#storylib) 카드 진입 예정)
- **transitions**:
  - → [storyShareSheet](#storysharesheet) — "↗ 공유" → 공유 시트
  - → [storyLib](my.md#storylib) — ← / 삭제(`DELETE /stories/{id}`) 후 → 라이브러리
  - (프로토타입 ROUTES `to`: `storyShareSheet` · `storyLib`)
- **behavior**: **미구현.** 프로토타입 — 완성·저장된 스토리 확인. **앱** 헤더(← · "완성된 스토리" · 720×1280 · 🗑 삭제) + 미리보기(720×1280 끼니 탭) + 잠금 안내("🔒 완성된 스토리는 수정할 수 없어요. 다시 저장하거나 공유만 할 수 있어요.") + 하단(↓ 기기에 저장 · ↗ 공유). **웹** 완성 카드(✓ 완성됨 · 720×1280) + 메타("2026년 5월 15일 · 단일 템플릿 · 라이브러리 저장됨") + 동일 잠금 안내 + 액션(↓ 기기에 저장 · K 카카오톡으로 공유 · 🗑 스토리 삭제). 현 상태 — **단건 조회 BE(`GET /stories/{id}`, 재렌더·공유용 photos+합계)·삭제(`DELETE /stories/{id}`)는 실재**; FE 라우트/컴포넌트 미구현. 완성본 **read-only(편집 불가)** — 재저장/공유만. presigned `photo_url`은 `GET /stories/{id}`로 갱신해 재합성(§10).
- **QA TODO**:
  - (페이지 구현 PR 에서 작성)
  - **반영=미구현(planned)** — FE☐ · 상세/삭제 BE 실재(`GET`·`DELETE /stories/{id}`). 재합성(presigned 갱신)·삭제 확인·다운로드 UX 정의 필요.
- **구조 요약** (추출 `docs/prototype/structure/storyDone.json` · 캡처 `captures/storyDone-{app,web}.png`):
  - **app 아웃라인**: 상태바 → 헤더(← · "완성된 스토리" · 720×1280 · 🗑 삭제) → 미리보기(720×1280 끼니 탭 + 합계) → 잠금 안내(🔒 수정 불가) → 하단 액션(↓ 기기에 저장 · ↗ 공유).
  - **web 아웃라인**: 공통 헤더 → 완성 카드(✓ 완성됨 · "완성된 스토리" · 720×1280) → 메타("2026년 5월 15일 · 단일 템플릿 · 라이브러리 저장됨") → 잠금 안내 → 액션(↓ 기기에 저장 · K 카카오톡으로 공유 · 🗑 스토리 삭제).
  - **인터랙티브(tap)**: app 4 — ← / 🗑 삭제 / ↓ 기기에 저장 / ↗ 공유. web 12 — 글로벌 nav · ↓ 기기에 저장 · K 카카오톡으로 공유 · 🗑 스토리 삭제.
- **구현 매핑**:
  - **가져갈 영역**: 완성 스토리 미리보기(720×1280) + 잠금 안내(수정 불가 · 재저장/공유만) + 기기 저장/공유/삭제.
  - **frontend 경로**: 빌드 시 신설(예: `features/story/pages/StoryDonePage.vue`) · `GET /stories/{id}`·`DELETE /stories/{id}`(실재) 의존.
  - **프로토타입 대비 델타**:
    - **전체 미구현 FE** — 상세/삭제 BE는 실재.
    - 완성본 read-only(편집 불가); 웹은 메타 카드(생성일·템플릿·라이브러리 저장됨) + 동일 액션.
    - 공유는 [storyShareSheet](#storysharesheet)/[shareSheet](my.md#sharesheet) 위임; presigned `photo_url`은 `GET /stories/{id}` 재발급 후 재합성.
