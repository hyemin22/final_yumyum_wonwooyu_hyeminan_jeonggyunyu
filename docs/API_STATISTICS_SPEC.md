# 통계 API 연동 명세

> 프론트엔드 연동용 상세 계약 문서. 전체 API 카탈로그는 `docs/API.md`를 기준으로 한다.

## 1. 공통 정책

### 인증

통계 API 5개는 모두 로그인이 필요하다.

```http
Authorization: Bearer {accessToken}
```

인증 정보가 없거나 유효하지 않으면 `401`을 반환한다.

### 집계 대상

- `meal_entry.status=done`인 식사만 집계
- `analyzing`, `failed` 식사는 제외
- `breakfast`, `lunch`, `dinner`, `snack`, `custom` 식사는 영양 합계에 모두 포함
- 식사 시간 통계에서만 `snack`, `custom` 제외
- 날짜와 월 범위는 `Asia/Seoul` 기준

### 빈 통계 처리

통계 테이블에는 완료된 식사가 있는 날짜만 `daily_summary` 행을 저장한다.
완료된 식사가 없어지면 해당 일간 summary를 삭제한다.

주간·월간 응답은 `daily_summary`를 조회 시점에 합산해서 만든다.
API는 누락된 날짜와 월을 다음과 같이 보정한다.

- 열량과 탄단지: `0`
- `actual_pct`: `0`
- 목표가 설정되어 있으면 `target_pct`는 목표값 유지
- `balance_score`: `null`
- 음식 순위: `items: []`
- 식사 시간 기록 없음: `average_time: null`, `meal_count: 0`

### 영양 응답

```json
{
  "kcal_total": 2000,
  "carb": {
    "grams": 250.0,
    "actual_pct": 50.0,
    "target_pct": 50
  },
  "protein": {
    "grams": 125.0,
    "actual_pct": 25.0,
    "target_pct": 25
  },
  "fat": {
    "grams": 55.6,
    "actual_pct": 25.0,
    "target_pct": 25
  }
}
```

| 필드 | 설명 |
|---|---|
| `kcal_total` | 음식 DB와 분석 결과에 저장된 실제 열량 합계 |
| `grams` | 해당 영양소 섭취량(g) |
| `actual_pct` | 탄수화물·단백질·지방 환산 열량 중 해당 영양소 비율 |
| `target_pct` | 현재 사용자 목표 비율, 목표 미설정 시 `null` |

`actual_pct` 계산에만 다음 환산값을 사용한다.

```text
탄수화물 kcal = carb_g × 4
단백질 kcal   = protein_g × 4
지방 kcal     = fat_g × 9
```

`kcal_total`은 위 세 값을 다시 더해서 계산하지 않는다.
식이섬유·당류 등으로 인해 탄단지 환산 열량의 합과 실제 음식 열량이 다를 수 있기 때문이다.

응답 숫자는 소수점 첫째 자리까지 반올림한다.

## 2. 균형 점수

균형 점수는 일간 섭취량과 사용자 목표를 비교한 `0~100` 정수다.

| 구성 | 최대 점수 |
|---|---:|
| 목표 열량 | 40 |
| 탄수화물 목표 비율 | 20 |
| 단백질 목표 비율 | 20 |
| 지방 목표 비율 | 20 |

### 열량 점수

```text
40 × max(0, 1 - |실제 열량 - 목표 열량| ÷ (목표 열량 × 0.5))
```

### 영양소별 점수

```text
20 × max(0, 1 - |실제 비율 - 목표 비율| ÷ 25)
```

- 최종 점수는 반올림 후 `0~100`으로 제한
- 목표 열량과 탄단지 목표 비율이 모두 있어야 계산
- 목표가 불완전하면 `balance_score: null`
- 주간·월간 점수는 기록된 일간 점수의 평균
- 기록이 없는 날짜의 `null` 점수는 평균에서 제외

## 3. 일간 통계

```http
GET /summaries/daily?date=2026-06-10
```

### 쿼리 파라미터

| 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|
| `date` | `YYYY-MM-DD` | 예 | 조회 날짜 |

### 성공 응답

```json
{
  "date": "2026-06-10",
  "nutrition": {
    "kcal_total": 2000,
    "carb": {
      "grams": 250.0,
      "actual_pct": 50.0,
      "target_pct": 50
    },
    "protein": {
      "grams": 125.0,
      "actual_pct": 25.0,
      "target_pct": 25
    },
    "fat": {
      "grams": 55.6,
      "actual_pct": 25.0,
      "target_pct": 25
    }
  },
  "balance_score": 100
}
```

기록이 없는 날짜도 `200 OK`로 반환한다.

```json
{
  "date": "2026-06-09",
  "nutrition": {
    "kcal_total": 0,
    "carb": {
      "grams": 0.0,
      "actual_pct": 0.0,
      "target_pct": 50
    },
    "protein": {
      "grams": 0.0,
      "actual_pct": 0.0,
      "target_pct": 25
    },
    "fat": {
      "grams": 0.0,
      "actual_pct": 0.0,
      "target_pct": 25
    }
  },
  "balance_score": null
}
```

## 4. 주간 통계

```http
GET /summaries/weekly?week_start=2026-06-08
```

`week_start`는 반드시 월요일이어야 한다.
월요일이 아니면 `400 INVALID_INPUT`을 반환한다.

### 성공 응답

```json
{
  "week_start": "2026-06-08",
  "week_end": "2026-06-14",
  "total": {
    "kcal_total": 5400,
    "carb": {
      "grams": 650.0,
      "actual_pct": 48.5,
      "target_pct": 50
    },
    "protein": {
      "grams": 340.0,
      "actual_pct": 25.4,
      "target_pct": 25
    },
    "fat": {
      "grams": 155.0,
      "actual_pct": 26.1,
      "target_pct": 25
    }
  },
  "balance_score": 84,
  "days": [
    {
      "date": "2026-06-08",
      "nutrition": {
        "kcal_total": 1800,
        "carb": {
          "grams": 220.0,
          "actual_pct": 49.0,
          "target_pct": 50
        },
        "protein": {
          "grams": 110.0,
          "actual_pct": 24.5,
          "target_pct": 25
        },
        "fat": {
          "grams": 53.0,
          "actual_pct": 26.5,
          "target_pct": 25
        }
      },
      "balance_score": 88
    }
  ]
}
```

- `days`는 월요일부터 일요일까지 항상 7개
- 미기록 날짜도 영양값 0으로 포함
- 주간 응답에는 `recorded_days`가 없음
- `week_end`는 `week_start + 6일`

## 5. 월간 통계

```http
GET /summaries/monthly?year=2026&month=6
```

### 쿼리 파라미터

| 이름 | 타입 | 필수 | 제한 |
|---|---|---|---|
| `year` | integer | 예 | 1900~2100 |
| `month` | integer | 예 | 1~12 |

### 성공 응답 구조

```json
{
  "year": 2026,
  "month": 6,
  "recorded_days": 12,
  "total": {
    "kcal_total": 21600,
    "carb": {
      "grams": 2700.0,
      "actual_pct": 50.0,
      "target_pct": 50
    },
    "protein": {
      "grams": 1350.0,
      "actual_pct": 25.0,
      "target_pct": 25
    },
    "fat": {
      "grams": 600.0,
      "actual_pct": 25.0,
      "target_pct": 25
    }
  },
  "average": {
    "kcal_total": 1800,
    "carb": {
      "grams": 225.0,
      "actual_pct": 50.0,
      "target_pct": 50
    },
    "protein": {
      "grams": 112.5,
      "actual_pct": 25.0,
      "target_pct": 25
    },
    "fat": {
      "grams": 50.0,
      "actual_pct": 25.0,
      "target_pct": 25
    }
  },
  "balance_score": 84,
  "calendar": [],
  "six_month_trend": [
    {
      "year": 2026,
      "month": 1,
      "kcal_achievement_rate": null,
      "balance_score": null
    },
    {
      "year": 2026,
      "month": 6,
      "kcal_achievement_rate": 90,
      "balance_score": 84
    }
  ]
}
```

### 필드 정책

- `recorded_days`: 일간 summary가 존재하는 날짜 수
- `average`: 월 합계를 `recorded_days`로 나눈 일평균
- `calendar`: 요청 월의 모든 날짜를 포함
- 6월이면 30개, 7월이면 31개
- 미기록 날짜도 0으로 포함
- `six_month_trend`: 요청 월을 포함한 이전 6개월
- 오래된 월부터 요청 월 순서
- 기록 없는 월도 포함
- 추이의 `kcal_achievement_rate`는 `average_kcal / target_kcal * 100`을 반올림한 값
- 기록이 없거나 `target_kcal`이 없으면 `kcal_achievement_rate: null`

## 6. 자주 먹은 음식

```http
GET /stats/top-foods?year=2026&month=6
```

### 성공 응답

```json
{
  "year": 2026,
  "month": 6,
  "items": [
    {
      "rank": 1,
      "food_id": 15,
      "name": "닭가슴살",
      "meal_count": 8
    }
  ]
}
```

### 집계 정책

- 요청한 연월의 `done` 식사만 집계
- `food_id` 기준으로 동일 음식 통합
- 한 끼에 동일 음식이 여러 항목이어도 1회
- 먹은 끼니 수(`meal_count`) 내림차순
- 횟수가 같으면 음식명 오름차순
- 최대 5개
- 기록이 없으면 `items: []`
- `food_id=null`인 음식 항목은 현재 집계에서 제외
- AI 인식 음식도 최종 저장 시 음식 DB에 등록되어 `food_id`가 연결된다는 전제로 사용

## 7. 식사 시간

```http
GET /stats/meal-times?year=2026&month=6
```

### 성공 응답

```json
{
  "year": 2026,
  "month": 6,
  "items": [
    {
      "slot": "breakfast",
      "average_time": "08:20",
      "meal_count": 10
    },
    {
      "slot": "lunch",
      "average_time": null,
      "meal_count": 0
    },
    {
      "slot": "dinner",
      "average_time": "00:30",
      "meal_count": 8
    }
  ]
}
```

### 집계 정책

- 항상 `breakfast`, `lunch`, `dinner` 순서로 3개 반환
- 사용자가 선택한 `slot` 기준으로 분류
- 실제 식사 시각은 `eaten_at` 사용
- 오전 10시에 먹었더라도 `slot=lunch`이면 점심 통계에 포함
- `snack`, `custom`은 이 API에서만 제외
- 기록이 없으면 `average_time: null`, `meal_count: 0`
- `average_time` 형식은 `HH:mm`

### 자정 이후 저녁 처리

`dinner`의 `00:00~04:59`는 전날 저녁의 연장으로 간주한다.

```text
23:30 → 23:30
00:30 → 24:30으로 변환
평균 → 24:00
응답 → 00:00
```

평균 결과가 24시 이상이면 24시간을 빼서 응답한다.

## 8. 오류

| 상태 | code | 조건 |
|---|---|---|
| 400 | `INVALID_INPUT` | 날짜 형식 오류, 연도가 1900~2100 범위 밖, 월이 1~12 범위 밖, 주 시작일이 월요일이 아님 |
| 401 | `UNAUTHORIZED` 또는 `INVALID_TOKEN` | 인증 없음 또는 토큰 오류 |
| 404 | `USER_NOT_FOUND` | 인증 사용자가 존재하지 않음 |

오류 응답은 RFC 7807 `ProblemDetail` 형식을 사용한다.

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "잘못된 요청입니다",
  "instance": "/summaries/weekly",
  "code": "INVALID_INPUT"
}
```

## 9. 통계 재집계

다음 작업이 성공하면 같은 DB 트랜잭션에서 해당 식사 날짜의 `daily_summary`를 다시 계산한다.
주간·월간 응답은 조회 시 `daily_summary`에서 파생하므로 별도 캐시를 갱신하지 않는다.

- AI 분석 완료로 식사가 `done` 상태가 됨
- 음식 항목 추가
- 음식 항목 수정
- 음식 항목 삭제
- 식사 삭제
- 최초 목표 설정: 완료 식사가 있는 전체 날짜의 `daily_summary` 점수를 계산한다.
- 이후 목표 변경: `Asia/Seoul` 기준 오늘 날짜의 `daily_summary`만 새 목표 기준으로 다시 계산하고, 과거 날짜 점수는 유지한다.

식사 유형 변경은 영양 합계를 바꾸지 않으므로 summary를 재집계하지 않는다.
식사 시간 통계는 `meal_entry`를 실시간 조회하므로 변경된 slot이 다음 조회에 즉시 반영된다.

별도의 `/confirm` API는 없다.
음식 변경 API가 성공하면 변경 내용과 summary가 이미 저장된 상태다.

## 10. 화면별 호출

### 홈 일간 영역

```text
GET /meals?date={date}
GET /summaries/daily?date={date}
```

### 홈 주간 영역

```text
GET /summaries/weekly?week_start={monday}
```

프론트에서 선택 날짜가 포함된 주의 월요일을 계산해 전달한다.

### 월간 통계 화면

선택한 연월을 세 API에 동일하게 전달한다.

```text
GET /summaries/monthly?year={year}&month={month}
GET /stats/top-foods?year={year}&month={month}
GET /stats/meal-times?year={year}&month={month}
```

연월이 변경되면 세 요청을 모두 다시 실행한다.
