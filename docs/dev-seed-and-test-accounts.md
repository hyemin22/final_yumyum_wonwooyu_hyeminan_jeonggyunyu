# dev 시드 데이터 · 테스트 계정 · 실백엔드 연동 가이드

프론트/백엔드 통합을 **실데이터**로 검증하기 위한 dev 시드와 테스트 계정 문서.
mock(MSW) 대신 실제 백엔드에 붙여 화면 구현 여부·데이터 정합을 확인한다.

> 주의: 모두 **dev 전용**이다. 비밀번호 해시·계정은 운영에 절대 사용하지 말 것.
>
> 포트: 아래 예시는 커밋 기본값(백엔드 `8080` · DB `3306`)을 쓴다. 본인 `BACKEND_HOST_PORT`/
> `DB_HOST_PORT`가 다르면 그 값으로 치환할 것(§3 참고).

---

## 1. 테스트 계정

공유 비밀번호: **`nyamnyam1234`** (BCrypt, `db/seed-demo.sql`에 시드)

| 이메일 | 상태 | 데이터 | 용도 |
|---|---|---|---|
| `demo@nyam.test`  | 온보딩 완료(목표 2000kcal) | 60일치 식사·6개월 통계·스토리·저장 4·챗봇·내영상 6 | 전 화면 풀데이터 |
| `fresh@nyam.test` | 미온보딩(닉네임만) | 없음 | 온보딩 플로우·가드 검증 |
| `empty@nyam.test` | 온보딩 완료·활동 0 | 없음 | 빈 상태 화면 검증 |

로그인:
```bash
curl -s -X POST http://localhost:8080/auth/email/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"demo@nyam.test","password":"nyamnyam1234"}'
# → { "access": "...", "refresh": "...", "is_onboarded": true }
```

---

## 2. 시드 적재 / 재적재

시드 파일은 4개, **적재 순서가 중요**하다(데모가 레시피·음식을 참조).

| 파일 | 내용 | 멱등 키 |
|---|---|---|
| `backend/src/main/resources/db/seed-foods-full.sql` | 식약처 전체 음식 마스터 19495 (food_embedding 백필 대상) | `food.food_code` (INSERT IGNORE) |
| `db/seed-dev.sql`   | 레시피 9 + 태그 10 | `recipe.source_url` |
| `db/seed-foods.sql` | dev 음식 마스터 40 | `food.food_code` (INSERT IGNORE) |
| `db/seed-demo.sql`  | 데모 유저 3 + 활동 + 6개월 통계 | 유저 90001~3 DELETE 캐스케이드 후 재삽입 |

주입 경로:
- **신규 볼륨**: `compose.yaml`의 initdb 마운트(`01-schema`→`02-seed-foods-full`→`03-seed-dev`→`04-seed-foods`→`05-seed-demo`)가 자동 1회 실행.
- **기존 볼륨**: `./dev seed` (멱등, `./dev up` 시 자동 호출). `cmd_seed`가 위 순서대로 주입.

```bash
./dev up            # 신규 볼륨이면 스키마+4시드 자동, 기존 볼륨이면 seed 재주입
./dev seed          # 수동 재주입(멱등)
./dev reset && ./dev up   # 볼륨 초기화 후 처음부터(스키마 드리프트 해소)
```

### dev 스크립트 없이 직접 실행 (docker compose)

`./dev`는 「루트 `.env` 로드 + `docker compose` 기동 + 시드 주입」 래퍼일 뿐이다. 직접 실행:

```bash
# 1) 스택 기동 — compose가 루트 .env를 자동 substitution.
#    신규 볼륨이면 initdb 마운트가 schema + 4시드를 자동 1회 주입.
docker compose up -d --build

# 2) 기존 볼륨에 시드 재주입 (멱등). 순서 중요: foods-full → dev → foods → demo.
#    비밀번호는 db 컨테이너 env(MYSQL_ROOT_PASSWORD)를 그대로 써 호스트에 노출 안 함.
for f in backend/src/main/resources/db/seed-foods-full.sql db/seed-dev.sql db/seed-foods.sql db/seed-demo.sql; do
  docker compose exec -T db sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"' < "$f"
done

# 3) 처음부터(볼륨 초기화) — 주의: dev DB 전체 삭제
docker compose down -v && docker compose up -d --build

# 상태 / 로그 / DB 접속
docker compose ps
docker compose logs -f backend
docker compose exec db sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"'
```

> 포트: 백엔드 호스트 포트 = 루트 `.env`의 `BACKEND_HOST_PORT`(커밋 기본 `8080`).
> DB 호스트 포트 = `DB_HOST_PORT`(커밋 기본 `3306`). 본인 `.env`가 다르면 그 값으로 치환. 프론트는 §3 참고.

프론트는 dev 스크립트와 무관하게 `cd frontend && npm install && npm run dev`(Vite). 로그인은 §1.

### 음식 임베딩 백필

서빙 백엔드는 기본적으로 자동 백필하지 않는다(`food.embedding.backfill-on-startup=false`).
시맨틱 검색·사진 매칭을 쓰려면 아래 1회성 잡을 별도로 실행한다(**GMS_API_KEY 필요**, 19,495건 기준 ≈ 150회 GMS 호출).

```bash
# 누락 음식만 채움 (기본 · 멱등 · 재실행 안전)
docker compose run --rm backend \
  --app.task=embedding-backfill \
  --spring.main.web-application-type=none

# 전체 재생성 (모델·차원 변경 후: 기존 행 삭제 → 전건 재임베딩)
docker compose run --rm backend \
  --app.task=embedding-backfill \
  --app.embedding.mode=full \
  --spring.main.web-application-type=none

# db만 이미 떠 있으면 --no-deps로 transcript·mailpit 기동 생략 가능
docker compose run --rm --no-deps backend \
  --app.task=embedding-backfill \
  --spring.main.web-application-type=none
```

잡은 백필 완료 후 **exit 0** 종료. 실패(GMS 오류 등)는 **exit 1**으로 가시화된다.
임베딩 없이 기동해도 `FoodEmbeddingIndex`가 빈 인덱스로 시작해 검색은 prefix 폴백으로 동작한다.

### 성능
대량 적재는 볼륨당 1회(initdb). `./dev up`마다 도는 멱등 재주입은 전체 < 600행이라 1초 미만.
6개월 추이를 더 길게/촘촘히 늘릴 때만 `daily_summary`에 count-guard를 고려한다.

---

## 3. 실백엔드 직결 (MSW 끄기)

런타임 MSW worker는 제거됐다(`main.ts`). 이제 `npm run dev`는 `VITE_API_BASE_URL`의 실백엔드로 직접 붙는다.

- **base URL**: 커밋 기본값은 `http://localhost:8080` (`frontend/.env.development` · 루트 `.env.example`의 `BACKEND_HOST_PORT=8080`과 일치, `/api` 프리픽스 없음).
  **본인 `BACKEND_HOST_PORT`가 다르면**(예: 루트 `.env`에서 8082) gitignore된 `frontend/.env.development.local`에
  `VITE_API_BASE_URL=http://localhost:<포트>`로 오버라이드한다(루트 `.env`로 backend 포트를 바꾸는 것과 대칭, Vite 우선순위상 최우선).
- **CORS**: 백엔드 허용 origin에 `http://localhost:5173`(vite dev) 포함됨.
- **테스트용 MSW는 유지**: `src/mocks/{server,handlers,db}.ts` + `vitest.setup.ts`는 단위테스트 스텁으로 남는다.
  브라우저에서 특정 엔드포인트만 다시 모킹하려면 `setupWorker`를 쓰는 4줄짜리 `browser.ts`를
  복구해 `main.ts`에서 기동하면 된다(기본은 실서버 직결).

순서: `./dev up`(백엔드+DB 기동) → `cd frontend && npm run dev` → 위 계정으로 로그인.

---

## 4. 통계 검증 (Swagger / curl)

> **중요: 프론트 통계 화면(MyHubPage·Home 통계 섹션)은 아직 '준비중' 플레이스홀더**라 차트가
> 렌더되지 않는다. 통계 API는 정상 동작하므로 **Swagger/curl로 검증**한다.

Swagger UI: `http://localhost:8080/swagger-ui/index.html`

```bash
ACCESS=$(curl -s -X POST http://localhost:8080/auth/email/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"demo@nyam.test","password":"nyamnyam1234"}' | python3 -c 'import sys,json;print(json.load(sys.stdin)["access"])')

TODAY=$(date +%F)
MONDAY=$(date -v-mon +%F 2>/dev/null || date -d "last monday" +%F)   # 이번 주 월요일
Y=$(date +%Y); M=$(date +%-m)

curl -s "http://localhost:8080/summaries/daily?date=$TODAY"        -H "Authorization: Bearer $ACCESS"
curl -s "http://localhost:8080/summaries/weekly?week_start=$MONDAY" -H "Authorization: Bearer $ACCESS"  # 월요일 아니면 400
curl -s "http://localhost:8080/summaries/monthly?year=$Y&month=$M"  -H "Authorization: Bearer $ACCESS"  # six_month_trend 6개월 채워짐
curl -s "http://localhost:8080/stats/top-foods?year=$Y&month=$M"    -H "Authorization: Bearer $ACCESS"  # Top5(계란·백미밥·현미밥…)
curl -s "http://localhost:8080/stats/meal-times?year=$Y&month=$M"   -H "Authorization: Bearer $ACCESS"  # 아침/점심/저녁 평균 시각
```

기대값:
- `daily/weekly/monthly` + `six_month_trend`(6개월): `daily_summary`로 **전 구간** 채워짐(현재월·이전월은 실식사 집계, 그 이전은 합성). `balance_score`는 탄·단·지 비율이 목표(50/25/25)에 얼마나 맞는지를 0~100점으로 나타내며 **총 칼로리 달성률과 독립**. 실식사 구간은 음식 구성에 따라 변동, 합성 구간은 kcal와 별개의 주기로 비율이 흔들려 두 지표가 다른 궤적을 그림.
- `top-foods`/`meal-times`는 `meal_entry`(done)+`meal_food_item`(food_id) 실집계라 **현재월·이전월(최근 60일)만 풍부**. 그 이전 월로 이동하면 요약·추이는 나오지만 Top5/식사시간대는 비어있다(월 스코프 한계).
- `empty@`/`fresh@` 계정: 요약 0·balance NULL·Top5/시간대 빈 응답(빈 상태).

---

## 5. 엔드포인트 커버리지 (MSW 오프 후)

worker를 끄면 **백엔드 미구현 엔드포인트 화면은 깨진다 — 그게 구현 여부 진단 정보다.**
(`backend/.../*Controller.java` ↔ `frontend/src/**/api.ts` 대조)

**실데이터로 동작(BE 구현 + 시드됨)**: 로그인/회원가입/로그아웃, 온보딩, 홈(오늘 끼니·합계),
캡처(`/meals`·items·`/foods/search`)·끼니결과, 피드/검색/상세/챕터/저장, 태그, 마이 프로필,
내 사진(`/meals` 순회), 저장 레시피, 스토리(소스/생성/목록/상세), 챗봇, 추천(+keywords),
영상 가져오기(`/my-recipes/import`·status), **통계 API 5종**(UI는 준비중).

**MSW 오프 후 깨지는 화면(BE 미구현)**:

| 화면 | 호출 | 상태 |
|---|---|---|
| 비밀번호 변경/찾기/재설정 | `POST /auth/password/change\|forgot\|reset` | BE 컨트롤러 없음 → 404 |
| 내 영상 목록(MyVideosPage) | `GET /me/recipes` | BE 미구현(FE도 주석 명시). 단 `import`·status 폴링은 동작, 시드된 `live` 영상은 피드/상세엔 노출 |

> 시드된 내영상 6건(live×3/review/processing/failed, uploader=90001)은 `GET /me/recipes`가
> 생기면 바로 목록에 뜨도록 준비된 데이터다. 현재는 재귀속 `live` 3건(seed-dev 레시피 재활용)이
> 공개 피드/상세에서 보인다.

---

## 6. AI 기능 활성화 (GMS 키 배선)

AI 기능(끼니 사진 분석·레시피 챗봇·추천/영양 인사이트·유튜브 자막→레시피 import)은 전부 SSAFY GMS 게이트웨이로 동작한다. **GMS_API_KEY가 없으면 AI 기능이 전부 비동작하지만 앱 자체는 정상 기동된다.**

### GMS 키 발급 및 설정

1. SSAFY GMS 포털에서 API 키 발급
2. 루트 `.env`(gitignore됨)의 `GMS_API_KEY=`에 키 입력:
   ```
   GMS_API_KEY=your_key_here
   ```
3. `./dev up` 재시작 → AI 기능 활성화

키 없이 기동 시 `./dev up`이 경고를 출력한다:
```
[dev] AI 기능 비활성(GMS_API_KEY 미설정) — .env에 키 입력 시 활성화
```

> **주의:** 실제 GMS 키를 `.env.example`이나 다른 추적 파일에 절대 커밋하지 말 것. `.env`는 `.gitignore`에 포함되어 있다.

### transcript-service (유튜브 자막 추출)

`transcript-service`(Python FastAPI)는 이제 **`transcript` 컨테이너로 compose에 포함**된다. `./dev up` 시 자동으로 함께 기동하며, backend가 `http://transcript:8000`으로 내부에서 도달한다.

```bash
# transcript 컨테이너 상태 확인
docker compose ps transcript

# /health 직접 확인 (exec 경로)
docker compose exec transcript python -c "import urllib.request; print(urllib.request.urlopen('http://localhost:8000/health').read())"
```

> **⚠️ 유튜브 import 제약:** `youtube-transcript-api`는 클라우드/데이터센터 IP에서 봇차단 대상이다. **유튜브 import는 로컬/residential IP에서 띄운 compose에서만 안정적**이며, 클라우드 배포 호스트에서는 실패할 수 있다.

---

## 7. 리치 계정(demo@) 시드 요약

- 식사: 최근 60일 `meal_entry`(status=done), 끼당 1~2 `meal_food_item`(대부분 food_id 연결, 오늘 끼니엔 AI추정 항목 혼합). 끼니 합계 = 항목 합.
- 통계: `daily_summary` 6개월(실집계 + 합성), 일/주/월 요약·6개월 추이·Top5·식사시간대.
- 스토리 2(오늘+주간), 저장 레시피 4(정렬용 saved_at 변동), 챗봇 세션 1·메시지 10, insight 3(daily/weekly/monthly), 내영상 6(live 3/review/processing/failed).
- 이미지: 아바타=Unsplash 고정 인물 사진, 끼니=Wikimedia Commons 960px 썸네일(슬롯별 3장 회전), 레시피 썸네일=YouTube(공개/내영상 live)·Wikimedia Commons(review).
