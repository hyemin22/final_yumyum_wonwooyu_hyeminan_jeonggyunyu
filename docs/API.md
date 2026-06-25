# 냠냠 API 명세

> ERD v6.5 기반. 모든 ASYNC 엔드포인트는 즉시 status 반환 후 백그라운드 처리 + 폴링.

## 규약 (공통)

- **페이지네이션**: 목록/피드는 **cursor 방식**으로 통일 — `?cursor=&limit=`. 응답에 `next_cursor`(없으면 마지막 페이지). 오프셋(`page`) 방식은 사용하지 않음. `limit`은 1~100 범위(기본 20), 범위 밖이면 400.
  - 예외: `GET /foods/search`는 커서를 지원하지 않는다. prefix→부분일치→시맨틱(임베딩) 관련도 랭킹 결과라 안정적인 정렬 키로 페이징할 수 없어, 항상 `limit`개까지의 단일 페이지(`next_cursor` 없음)로 응답한다. 무한 스크롤이 필요 없다고 합의된 화면(검색 자동완성류)이라 추가 조회 UX는 제공하지 않는다.
- **ASYNC 패턴**: `POST`가 즉시 `{ id, status }`를 반환하고 백그라운드 처리 → 클라가 `.../status`를 폴링(권장 1.5~2초). status는 작업의 **영속 상태**이며 DB에 저장됨. 세부 진행단계(예: import의 download/transcript/…)는 **DB에 저장하지 않는 휘발성 진행률 표시값**으로, status 엔드포인트가 캐시에서 읽어 내려줄 뿐임.
- **음식 DB**: `/foods/search`의 음식 데이터는 **외부 연동(식품의약품안전처 식품영양성분DB)을 자체 `food` 테이블에 적재**한 것을 조회. 식약처 API 실시간 호출 아님.

---

## 1. 인증 · 계정
ENT: USER · AUTH_IDENTITY
카카오와 이메일은 동등 취급. 이메일 가입은 `(provider, email)` 유니크로 중복 차단(중복 시 409).
탈퇴 유예기간(30일, `users.deleted_at`) 중 본인 인증(비밀번호·카카오 OAuth)에 성공해 로그인하면
신규 가입이 아닌 **계정 복구**(`deleted_at = NULL`)로 처리 — 본인 확인 없는 가입 경로에서는 복구하지 않음(계정 탈취 방지).

| METHOD | PATH | 설명 · 요청 본문 |
|---|---|---|
| POST | /auth/kakao | 카카오 OAuth 로그인/가입 (없으면 USER 자동생성, 탈퇴 유예기간 내 계정이면 복구) · body { code, redirect_uri } → { access, refresh, is_onboarded } |
| POST | /auth/email/signup | 이메일 회원가입 · body { email, password(min 8자), agree_terms } → { access, refresh, is_onboarded:false } (가입 즉시 로그인 처리, 이메일 중복 시 409) |
| POST | /auth/email/login | 이메일 로그인 (탈퇴 유예기간 내 계정이면 복구 후 로그인) · body { email, password } → { access, refresh, is_onboarded } |
| POST | /auth/password/forgot | 재설정 링크 메일 발송(가입 여부 무관 항상 204, 계정 열거 방지) · body { email } · 로컬/데모는 Mailpit(:8025)에서 메일 확인 |
| POST | /auth/password/reset | 메일 링크의 1회용 토큰으로 새 비밀번호 설정(성공 시 기존 세션 전부 폐기) · body { reset_token, new_password(min 8) } |
| POST | /auth/password/change | 로그인 상태 비밀번호 변경(현재 비번 확인 후 교체, 성공 시 기존 세션 전부 폐기) · body { current_password, new_password(min 8) } · 현재 비번 불일치 422 INVALID_PASSWORD · 새 비번<8 422 INVALID_NEW_PASSWORD · 카카오 전용 계정 409 |
| POST | /auth/token/refresh | access 토큰 재발급 · body { refresh } |
| POST | /auth/logout | refresh 토큰 폐기 |

> **비밀번호 재설정 흐름**: `/forgot` → 1회용 토큰을 만들어 메일로 `{frontend}/auth/reset?token=...` 링크 발송(원본은 메일에만, DB엔 SHA-256 해시·짧은 만료·1회용). 사용자가 링크의 토큰으로 `/reset` 호출 → 비번 교체. 변경(`POST /auth/password/change`)·재설정 모두 성공 시 해당 유저 refresh를 전부 폐기해 기존 세션을 무효화한다.
> **메일 발송**: 로컬/데모는 Mailpit(가짜 SMTP, compose 서비스)로 보내 `http://localhost:8025`에서 확인한다. 운영은 `SPRING_MAIL_*`만 실 SMTP로 바꾸면 코드 변경 없이 전환된다.

## 2. 온보딩 · 프로필 · 목표
ENT: USER

| METHOD | PATH | 설명 · 요청 본문 |
|---|---|---|
| GET | /me | 내 프로필 전체 (닉네임·아바타·신체·목표·is_onboarded) |
| PATCH | /me | 닉네임·아바타 수정 · body { nickname?, avatar_url? } |
| POST | /me/avatar | 프로필 사진 업로드 (multipart) |
| POST | /me/goal/preview | AI 신체정보로 추천 목표 계산(저장X) · body { height_cm, weight_kg, target_weight_kg } → { target_kcal, macro_carb/protein/fat_pct, macro_g } |
| PUT | /me/goal | 목표 확정/수정 · body { target_kcal, macro_carb_pct, macro_protein_pct, macro_fat_pct(각 ≤100, 합계 100) } |
| PATCH | /me/body | 신체정보 수정 · body { height_cm?, weight_kg?, target_weight_kg? } |
| POST | /me/onboarding/complete | 온보딩 종료 → is_onboarded=true |
| DELETE | /me | 회원 탈퇴 → soft delete(`deleted_at` 기록), 30일 후 연관 데이터 hard delete (단, 레시피는 콘텐츠 보존·업로더 정보만 NULL 처리) |
| GET | /me/summary | 마이페이지 허브 집계 → { photo_count, video_count, saved_count, story_count, streak_days }(각 개수 및 연속 기록). 각 도메인 개수만 모아 한 번에 반환 |
| GET | /me/photos?cursor=&limit= | 내 사진 목록 — **분석완료(done)·사진 있는** 끼니 최신순(`eaten_at` DESC). 항목: { id, photo_url(presigned), slot, slot_label, eaten_at, kcal, carb_g, protein_g, fat_g, status } |

> 마이페이지 4종(사진·영상·저장·스토리)의 개수는 `/me/summary`로 한 번에, 목록은 각 엔드포인트(`/me/photos` §2 · `/me/recipes` §8 · `/me/saved` §7 · `/me/stories` §10)로 조회한다.

## 3. 식사 기록 · 분석
ENT: MEAL_ENTRY · MEAL_FOOD_ITEM · FOOD
AI 분석 원본(추정치·raw 응답)은 S3 보관. MEAL_FOOD_ITEM은 유저에게 보이는 **최종/수정 가능 상태**.

| METHOD | PATH | 설명 · 요청 본문 |
|---|---|---|
| POST | /meals | ASYNC 한 끼 등록(사진+끼니) → { meal_id, status:"analyzing" } 즉시반환 · multipart { photo, slot, slot_label?, eaten_at } |
| GET | /meals?date=YYYY-MM-DD | 하루치 끼니 목록(분석상태 포함) · 응답 각 항목에 `food_names: string[]`(삽입순 음식명 배열, 없으면 `[]`) 포함 |
| GET | /meals/{mealId} | 분석 결과 상세 (kcal·탄단지·음식별 items) |
| GET | /meals/{mealId}/status | ASYNC 분석 진행 상태 폴링 uploaded→analyzing→done/failed |
| PATCH | /meals/{mealId} | 끼니 슬롯 정보 수정 · body { slot?, slot_label? } (kcal·탄단지 등 총량은 항상 음식 항목 합계로 자동 산출되며 직접 수정 불가) |
| DELETE | /meals/{mealId} | 기록 삭제 |
| POST | /meals/{mealId}/items | 음식 항목 추가 · body { food_id?, name, grams } (food_id 있으면 food 기준 자동 영양 계산) |
| PATCH | /meals/{mealId}/items/{foodItemId} | 음식별 그램 수정 → food 기준 영양 자동 재계산 · body { grams? } |
| DELETE | /meals/{mealId}/items/{foodItemId} | 음식 항목 삭제 |
| GET | /foods/search?q=&limit= | 음식 DB 검색 (식약처 적재 food 테이블 · 음식명/브랜드 · 기준량당 kcal·탄단지) · prefix→부분일치→시맨틱 관련도 랭킹, 커서 미지원(단일 페이지) |

> 영양 재계산: `food.kcal·탄단지`는 100g(ml) 기준이다. 항목 영양은 기준값 × (grams ÷ 100)으로 계산한다.
> 음식 항목 추가·수정·삭제와 식사 삭제는 기존 요청의 DB 트랜잭션 안에서 일간·주간·월간 통계를 즉시 재집계한다.
> AI 분석 완료로 식사가 `done` 상태가 될 때도 해당 식사 날짜의 통계를 재집계한다.
> 최초 목표 설정 시 완료 식사가 있는 전체 날짜의 통계 점수를 계산한다. 이후 목표 변경 시에는 `Asia/Seoul` 기준 오늘 날짜의 통계 점수만 새 목표 기준으로 재계산하고, 과거 날짜 점수는 기존 값으로 유지한다.
> 별도의 식사 확정 API는 없다. 프론트의 완료 버튼은 편집 모드 종료 용도이며 각 변경 요청은 성공 즉시 저장된다.
> MVP에서는 `Asia/Seoul` 기준 오늘 날짜의 식사만 등록·수정·삭제할 수 있다. 과거·미래 날짜 변경은 `422 MEAL_DATE_NOT_ALLOWED`를 반환한다.
> AI 분석은 GMS 비전 모델(이미지 입력) 호출로 음식명·항목별 영양을 추정하고, 총 kcal·탄단지는 항목 합산으로 산출한다.
> 사진이 음식이 아니거나 GMS 호출/응답 파싱이 실패하면 동일하게 `status=failed`로 처리(현재 두 경우를 구분하는 별도 상태는 없음).
> raw 응답(GMS 원문)은 DB에 저장하지 않고 S3에만 보관(키 저장 실패는 분석 자체를 막지 않는 best-effort).

## 4. 통계 · 대시보드
ENT: DAILY_SUMMARY

모든 통계 API는 로그인이 필요하며 `status=done`인 식사만 집계한다.
시간대와 날짜 경계는 `Asia/Seoul`을 기준으로 한다.
상세 응답 계약과 프론트 연동 방법은 `API_STATISTICS_SPEC.md`를 참고한다.

기록이 없는 날짜는 API 응답에서 영양값을 0으로 채우고 `balance_score`는 `null`로 반환한다.
월평균은 해당 월의 전체 날짜 수가 아니라 실제 기록일 수(`recorded_days`)로 나눈다.

| METHOD | PATH | 설명 |
|---|---|---|
| GET | /summaries/daily?date=YYYY-MM-DD | 일간 영양 합계·영양소 비율·균형 점수 |
| GET | /summaries/weekly?week_start=YYYY-MM-DD | 월요일부터 일요일까지의 주간 합계·일별 통계 |
| GET | /summaries/monthly?year=&month= | 월간 합계·일평균·전체 달력·요청 월 포함 6개월 추이 |
| GET | /stats/top-foods?year=&month= | 지정 월에 가장 자주 먹은 음식 상위 5개 |
| GET | /stats/meal-times?year=&month= | 지정 월의 아침·점심·저녁 평균 식사 시각 |
| GET | /insights | 홈·마이용 일·주·월 AI 영양 인사이트 → { daily, weekly, monthly, generated_at } |

> 균형 점수: 일간 점수는 목표 열량 40점, 탄수화물·단백질·지방 목표 비율 각 20점으로 계산한다. 목표가 완전하게 설정되지 않았다면 `null`이다. 주·월 점수는 기록된 일간 점수의 평균이다.
>
> **AI 인사이트(`/insights`)**: 오늘·이번 주(월~오늘)·이번 달(1일~오늘) 일별 통계를 GMS에 한 번에 보내 기간별 1~2문장 인사이트를 생성한다.
> 결과는 INSIGHT(scope='nutrition')에 하루 1회만 캐싱하고 같은 날 재호출 시 캐시를 반환한다(추천 키워드 §6과 별도 scope·별도 캐시).
> 전 기간 기록이 없으면 GMS를 호출하지 않고 안내 문구를 반환한다(캐시도 하지 않아 첫 기록 직후 바로 생성). GMS 호출 실패 시 502.

## 5. 레시피 탐색 · 상세
ENT: RECIPE · RECIPE_INGREDIENT/STEP/CHAPTER · TAG
좋아요·댓글 없음, 저장(북마크)만. 업로더 본인은 OWNER 인가로 편집/삭제. 분류는 TAG로만 처리(별도 category 없음).
목록·검색·공개 상세는 비로그인 조회 허용. 상세 연동 규격은 `API_RECIPE_SPEC.md` 참고.

| METHOD | PATH | 설명 · 쿼리 |
|---|---|---|
| GET | /recipes | 레시피 목록(피드) · ?tags=&difficulties=&max_minutes=&sort=latest\|popular\|shortest&cursor=&limit= |
| GET | /recipes/search | 제목 키워드+필터 검색 · ?q=김치&tags=한식,고단백&difficulties=&max_minutes=&sort=&cursor=&limit= (매칭건수·관련태그 포함) |
| GET | /recipes/search/suggestions | 공개 레시피 제목 자동완성 · ?q=김치&limit=5 (동일 제목 공개 레시피 수 포함) |
| GET | /recipes/{recipeId} | 상세 (메타·전체 분량 영양·재료·조리단계) · live 공개, 그 외 OWNER |
| GET | /recipes/{recipeId}/chapters | 영상 챕터 (start_sec·end_sec·썸네일) · 상세과 동일한 공개 범위 |
| PATCH | /recipes/{recipeId} | OWNER 메타 수정 · body { title?, tags? } · processing/review/live |
| PATCH | /recipes/{recipeId}/nutrition | OWNER 전체 분량 칼로리·영양성분 편집 · processing/review/live |
| PUT | /recipes/{recipeId}/ingredients | OWNER 재료 일괄 교체 · 배열 순서로 order_idx 자동 부여 |
| PUT | /recipes/{recipeId}/steps | OWNER 조리 단계 일괄 교체 · 배열 순서로 order_idx 자동 부여 |
| POST | /recipes/{recipeId}/publish | OWNER 검토 완료 후 공개 · review→live (영상 가져오기 기능에서 구현) |
| DELETE | /recipes/{recipeId} | OWNER 레시피 하드 삭제 · 모든 상태 가능 · 동일 URL 재등록 허용 |
| GET | /tags | 공개 레시피 기준 인기 태그 · ?limit=8 (기본 8, 최대 15) |

## 6. 요리 추천
ENT: RECIPE + 식단 분석
로그인 필요. 응답 카드 구조·페이지네이션은 §5 `GET /recipes`와 동일(items[] + next_cursor).

| METHOD | PATH | 설명 · 쿼리 |
|---|---|---|
| GET | /recommendations | 추천 영상 목록 · ?max_minutes=&difficulty=&exclude=&sort=latest\|popular\|shortest&window=daily\|weekly&cursor=&limit= |
| GET | /recommendations/keywords | 오늘 추천 키워드 + 지난 7일 인사이트 + 이번 주 영양 밸런스 → { keywords:[], insight, balance:[{ label, percent, status }], generated_at } |

> **추천 로직(규칙 기반 + 폴백)**: `window=weekly`(기본, 미지정 시 적용)는 최근 7일(오늘 포함, Asia/Seoul)
> 평균 섭취 매크로, `window=daily`는 오늘 1일 섭취 매크로를 목표 그램과 비교해 가장 부족한 매크로(탄/단/지)를
> 구하고, 그 매크로가 **지배 매크로**(kcal 기여 최대: 탄·단 4kcal/g, 지방 9kcal/g)인 공개 레시피만 후보로
> 매칭한다(실제 `carb_g`/`protein_g`/`fat_g` 함량 기준 — 태그·제목 키워드 매칭이 아님). weekly 평균은 기록일
> 수로 나눈다(빈 날을 0으로 끼우지 않음). 목표 미설정·해당 기간 기록 없음(콜드스타트)이거나 매칭 결과가 0건이면
> **인기순(저장 많은 순) 공개 레시피로 폴백**한다. AI는 추천 레시피 선택에는 쓰지 않는다(매크로 매칭만 규칙 기반).
> `window`은 1페이지 요청에서만 의미가 있고(어떤 기간 기준으로 매크로를 산정할지) 다음 페이지부터는 1페이지에서
> 정해진 모드가 커서에 담겨 유지된다(중간에 바뀌지 않음). 홈 화면은 `window=daily`, 추천 페이지는 기본값(weekly)을 쓴다.
> `difficulty`는 단수(easy\|medium\|hard), `max_minutes`는 §5의 15/30/60 화이트리스트를 적용하지 않고 양의 정수를 그대로 허용한다.
> `exclude`는 제외할 레시피 id를 쉼표 구분 또는 반복 파라미터로 전달한다. `limit`은 공통 규약(1~100, 기본 20)을 따른다.
> `sort`는 §5와 동일(latest=최신순·popular=저장 많은 순·shortest=조리시간 짧은 순), 미지정 시 기본 `popular`. 매크로 매칭·폴백 모두 동일 정렬을 적용한다.
> 정렬·폴백 여부는 페이지 커서에 포함되어 다음 페이지에서도 같은 조회 모드를 유지한다(페이지 중간에 정렬/모드가 바뀌지 않음).
>
> **키워드(`/recommendations/keywords`)**: 위 추천 로직과는 별도로 **오늘(1일) 기준** 부족 매크로를 판정해
> GMS 프롬프트의 힌트로 쓰고, 지난 7일 일간 통계를 함께 보내 오늘 추천 키워드 3개와 1~2문장 인사이트를 생성한다.
> 결과는 INSIGHT(scope='daily')에 하루 1회만 캐싱하고, 같은 날 재호출 시 캐시를 그대로 반환한다(GMS 미호출). GMS 호출 실패 시 502.
> **balance**(이번 주 영양 밸런스)는 캐시하지 않고 매 호출 산출한다 — 지난 7일 탄·단·지 섭취 평균(기록일 수로 나눔)을
> 목표 그램(목표 kcal × 매크로 비율 ÷ g당 kcal[탄·단 4, 지 9])으로 나눈 달성률. `status`는 부족(<70%)·보통(70~99%)·충분(≥100%),
> `percent`는 100 초과 가능. 목표 미설정·기록 없음이면 빈 배열(FE가 카드 숨김).

## 7. 레시피 저장(북마크)
ENT: SAVED_RECIPE
로그인이 필요하며 `live` 레시피만 저장 가능. 중복 저장과 미저장 취소는 성공 처리하되 `save_count`는 변경하지 않는다. 저장 관계와 `save_count` 변경은 하나의 트랜잭션으로 처리한다.
저장 목록의 `recent`는 사용자가 저장한 시각(`saved_recipe.saved_at`) 기준이다. 공개 레시피 목록의 `latest`는 레시피 생성 시각(`recipe.created_at`) 기준이므로 의미가 달라 별도 정렬값을 사용한다.

| METHOD | PATH | 설명 |
|---|---|---|
| POST | /recipes/{recipeId}/save | 저장 · 중복 저장 멱등 처리 → { is_saved:true, save_count } |
| DELETE | /recipes/{recipeId}/save | 저장 취소 · 미저장 취소 멱등 처리 → { is_saved:false, save_count } |
| GET | /me/saved?sort=&cursor=&limit= | 저장한 live 레시피 목록 · sort=recent(저장 시각)\|popular(저장 수)\|shortest(조리시간), 기본 recent |

## 8. 내 영상 가져오기(Import)
ENT: RECIPE(uploader_user_id) + INGREDIENT/STEP
등록되면 일반 레시피와 동일 리소스 — 편집/삭제는 §5 통합.

**현재 지원 소스**: `youtube`만. `instagram` 등 미지원 소스는 400(INVALID_INPUT).
**자막 필수**: 유튜브 자동자막(auto-captions)이 있는 영상만 분석 가능. 자막 없으면 status=`failed`.
**요리 영상 판별**: 자막이 있어도 AI가 요리 과정(재료·조리 단계)을 인식하지 못하면(음악·토크 영상 등) status=`failed`.

| METHOD | PATH | 설명 · 요청 본문 |
|---|---|---|
| POST | /my-recipes/import | ASYNC 링크 등록 → { recipe_id, status:"processing" } 즉시반환 · body { source:"youtube", source_url } · 중복 URL → 409(RECIPE_URL_DUPLICATE) |
| GET | /my-recipes/{recipeId}/status | ASYNC 등록 상태 폴링 → { status: processing/review/live/failed, stage? } |
| POST | /recipes/{recipeId}/publish | review → live 게시. review 아닌 상태 → 409(RECIPE_NOT_PUBLISHABLE) |
| GET | /me/recipes?cursor=&limit= | 내 영상 목록 (게시 완료 live만, 최신순=id DESC, 저장수·태그 포함) · 처리중·실패 import는 §status 폴링으로 관리 |

> **상태 흐름**: `processing`(분석 중) → `review`(완료, 유저 검토·수정) → `live`(게시). 자막 없거나 요리 영상으로 인식되지 않으면 `failed`.
> status(processing/review/live/failed)는 RECIPE.status에 영속.
> `stage`(transcript/ai)는 **DB 미저장 휘발성 진행률** — 워커가 캐시에 기록, 진행 표시용.
> review 단계 편집은 §5 레시피 편집 엔드포인트(PATCH/PUT)와 통합.
> 추출 파이프라인: 파이썬 transcript-service(자막+메타) → GMS(레시피 JSON 추출) → writer(DB 저장).
> transcript-service는 로컬/residential IP 구동 필수(클라우드 IP 봇차단 주의, README 참고).

## 9. 츄츄츄 챗봇
ENT: CHAT_SESSION · CHAT_MESSAGE
세션은 (user, recipe) 유니크 → get-or-create.

| METHOD | PATH | 설명 · 요청 본문 |
|---|---|---|
| POST | /recipes/{recipeId}/chat | 세션 get-or-create (UK user+recipe) → session 반환 |
| GET | /chat/sessions/{sessionId}/messages?cursor=&limit= | 대화 내역 (role·content·시각) |
| POST | /chat/sessions/{sessionId}/messages | AI 질문 전송 → assistant 응답(단건 JSON) · body { content } |

> 메시지 전송은 **세션 단위로 직렬화** — 같은 세션의 답변이 생성 중이면 새 요청은 대기 없이 **409(CHAT_IN_PROGRESS)**. (동시 전송 시 질문·답변 저장 순서가 뒤섞이는 것 방지)
> 느린 AI 호출은 트랜잭션 밖에서 수행하고, **AI 응답이 성공한 경우에만** 질문·답변을 하나의 짧은 트랜잭션으로 함께 저장한다. 따라서 AI 응답 실패(502) 시에는 질문·답변이 모두 저장되지 않아, 재시도해도 질문이 중복 저장되지 않는다. (출력 토큰은 `gms.max-tokens`로 제한하며, 응답이 비었거나 저장 한도를 넘으면 502)

## 10. 스토리(인스타용 이미지)
ENT: STORY · STORY_MEAL
하루치 **분석완료(done)** 끼니 사진(최대 3장)을 세로 3×1로 쌓은 9:16 카드. **이미지 합성은 클라이언트가 담당**하고, 백엔드는 선택 끼니와 합계 데이터만 제공·저장한다(서버 렌더 없음). 합계(kcal·탄단지)는 생성 시점 **스냅샷으로 고정**(불변).

| METHOD | PATH | 설명 · 요청 본문 |
|---|---|---|
| GET | /stories/photo-sources?date= | 그날 **분석완료·사진 있는** 끼니 목록(끼니별 사진+kcal·탄단지) — 스토리 소재 |
| POST | /stories | 스토리 생성(동기) → { id, kind, date, total_kcal, carb_g, protein_g, fat_g, photos:[{meal_entry_id, photo_url, order_idx}], created_at } 즉시반환 · body { kind:"today\|weekly", photo_ids:[≤3, **배열 순서=표시 순서**], date } |
| GET | /me/stories?cursor=&limit= | 스토리 라이브러리 (최신순) |
| GET | /stories/{storyId} | 스토리 단건 (재렌더·공유용 — photos + 합계) |
| DELETE | /stories/{storyId} | 스토리 삭제 |

> 사진은 이미 업로드·분석 완료된 끼니에서 고른다(새 업로드 없음). `photo_ids`(=meal_entry_id)는 **해당 날짜·본인 소유·status=done·사진 있음** 끼니여야 하며, 중복이거나 미충족이면 400. 합계는 선택 끼니 영양을 합산해 저장(불변 스냅샷).

### 프론트 작업 — 이미지 합성·공유는 전적으로 클라이언트 책임

서버는 **소재 데이터만** 내려준다. 화면에 보이는 9:16 스토리 이미지는 서버가 만들지 않으며, 프론트가 직접 합성한다.

**제작 플로우**

1. `GET /stories/photo-sources?date=` → 그날 분석완료·사진 있는 끼니 목록. 각 항목: `{ meal_entry_id, slot, slot_label, photo_url, eaten_at, kcal, carb_g, protein_g, fat_g }`. 사용자가 **최대 3장** 선택.
2. `POST /stories`에 `{ kind, photo_ids(배열 순서=표시 순서), date }` 전송 → 생성된 스토리 데이터 즉시 반환(동기, 폴링 없음). 이 시점에 서버 저장은 끝난 상태다.
3. 응답의 `photos`(`order_idx` 순)와 합계로 **클라가 canvas 합성** → 미리보기·공유.

**9:16 합성 레이아웃**

- `photos`를 `order_idx` 오름차순으로 **세로 3×1 스택**(1~3장, 선택 장수에 맞춰 높이 분할).
- 오버레이: 좌상단 날짜(`date`) · 우상단 로고 · 하단 총kcal(`total_kcal`)·탄단지 바(`carb_g`/`protein_g`/`fat_g`).
- 합계 숫자는 **서버 값을 그대로** 표기한다(클라 재계산 금지 — 스냅샷 불변).

**응답 필드 의미**

- `photo_url`: 서버 렌더 이미지가 아니라 **끼니 원본 사진의 presigned S3 URL**.
- `total_kcal`·`carb_g`·`protein_g`·`fat_g`: 생성 시점 합계 스냅샷(이후 끼니가 바뀌어도 불변).
- `order_idx`: 스택 순서.

**⚠️ presigned URL 만료** — `photo_url`은 매 조회 시 새로 발급되고 TTL이 짧다. **장기 캐시·하드코딩 금지.** 라이브러리(`GET /me/stories`)에서 과거 스토리를 다시 합성/공유할 땐 `GET /stories/{storyId}`로 **URL을 새로 받은 뒤** 그린다.

**⚠️ 웹 canvas CORS(taint)** — cross-origin presigned 이미지를 canvas에 그린 뒤 `toBlob()`/`toDataURL()`/공유하면 SecurityError(taint)가 난다. **S3 버킷 CORS 허용 + `<img crossorigin="anonymous">`로 로드** 필요(네이티브 앱은 무관).

**공유** — 서버 share 엔드포인트는 없다. 클라가 합성한 PNG를 Web Share API(웹)·네이티브 공유 시트(앱)로 직접 공유한다.
