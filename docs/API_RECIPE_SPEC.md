# 레시피 탐색 API 연동 명세

> 프론트엔드 연동용 상세 계약 문서. 전체 API 카탈로그는 `docs/API.md`를 기준으로 한다.

## 1. 공개 범위

다음 API는 로그인하지 않아도 사용할 수 있다.

- `GET /recipes`
- `GET /recipes/search`
- `GET /recipes/search/suggestions`
- `GET /tags`
- 추후 구현할 공개 레시피 상세·챕터 조회

저장, 업로드, 수정, 삭제, 내 저장 목록, 내 영상 목록은 로그인이 필요하다.
비로그인 사용자가 해당 기능 버튼을 누르면 프론트에서 로그인 화면으로 이동시킨다.

전체 피드와 검색에는 `status=live`인 레시피만 노출된다.

## 2. 공통 값

### 정렬

| API 값 | 화면 문구 | 정렬 기준 |
|---|---|---|
| `latest` | 최신순 | 생성일 내림차순 |
| `popular` | 저장 많은 순 | 저장 수 내림차순 |
| `shortest` | 조리시간 짧은 순 | 조리시간 오름차순, 미등록 레시피는 마지막 |

기본값은 `latest`다. 정렬이 변경되면 기존 `cursor`를 버리고 첫 페이지부터 요청한다.

### 난이도

| API 값 | 화면 문구 |
|---|---|
| `easy` | 쉬움 |
| `medium` | 중간 |
| `hard` | 어려움 |

난이도는 복수 선택할 수 있으며 선택값끼리는 OR로 적용된다.

```text
difficulties=easy,medium
→ 쉬움 또는 중간
```

### 필터 결합

- 복수 태그: 모두 포함해야 함(AND)
- 복수 난이도: 하나 이상 일치(OR)
- 태그·난이도·조리시간: 서로 AND
- 조리시간: `15`, `30`, `60` 중 하나만 선택

```text
tags=한식,고단백
&difficulties=easy,medium
&max_minutes=30

→ 한식과 고단백 태그를 모두 포함
  AND 난이도가 쉬움 또는 중간
  AND 조리시간이 30분 이하
```

### 페이지네이션

- 기본 `limit`: 24
- 최대 `limit`: 60
- 응답의 `next_cursor`를 다음 요청의 `cursor`로 그대로 전달
- `next_cursor=null`이면 마지막 페이지이므로 추가 요청 중단
- 검색어, 태그, 난이도, 조리시간, 정렬이 변경되면 기존 커서 폐기
- 커서 문자열은 프론트에서 해석하거나 수정하지 않음

## 3. 레시피 목록

```http
GET /recipes
```

### 쿼리 파라미터

| 이름 | 타입 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| `tags` | string list | 아니요 | 없음 | 쉼표 구분 또는 반복 전달, 복수 선택 AND |
| `difficulties` | enum list | 아니요 | 없음 | `easy,medium,hard`, 복수 선택 OR |
| `max_minutes` | integer | 아니요 | 없음 | `15`, `30`, `60` |
| `sort` | enum | 아니요 | `latest` | `latest`, `popular`, `shortest` |
| `cursor` | string | 아니요 | 없음 | 이전 응답의 `next_cursor` |
| `limit` | integer | 아니요 | `24` | 1~60 |

### 요청 예시

```http
GET /recipes?tags=한식,고단백&difficulties=easy,medium&max_minutes=30&sort=popular&limit=24
```

태그와 난이도는 반복 파라미터로도 전달할 수 있다.

```http
GET /recipes?tags=한식&tags=고단백&difficulties=easy&difficulties=medium
```

### 성공 응답

```json
{
  "items": [
    {
      "id": 10,
      "title": "고단백 김치볶음밥",
      "thumbnail_url": "https://example.com/thumbnail.jpg",
      "source": "youtube",
      "duration_sec": 420,
      "cook_minutes": 15,
      "difficulty": "easy",
      "kcal": 520,
      "save_count": 127,
      "tags": ["한식", "고단백"],
      "created_at": "2026-06-10T10:30:00"
    }
  ],
  "next_cursor": "eyJzb3J0IjoibGF0ZXN0IiwiaWQiOjEwfQ"
}
```

### 카드 필드

| 필드 | 타입 | nullable | 화면 사용 |
|---|---|---|---|
| `id` | number | 아니요 | 상세 이동 시 recipeId |
| `title` | string | 아니요 | 카드 제목 |
| `thumbnail_url` | string | 예 | 카드 이미지, null이면 기본 이미지 |
| `source` | string | 아니요 | `youtube`, `instagram` |
| `duration_sec` | number | 예 | 영상 길이 |
| `cook_minutes` | number | 예 | 조리시간, null이면 미등록 표시 |
| `difficulty` | string | 예 | 난이도, null이면 미등록 표시 |
| `kcal` | number | 예 | 칼로리 |
| `save_count` | number | 아니요 | 저장 수 |
| `tags` | string[] | 아니요 | 태그 칩, 없으면 빈 배열 |
| `created_at` | string | 아니요 | ISO-8601 생성 시각 |

## 4. 레시피 검색

```http
GET /recipes/search
```

제목에 검색어가 포함된 공개 레시피를 조회한다. 검색과 필터·정렬은 동시에 사용할 수 있다.

### 쿼리 파라미터

목록 API 파라미터에 `q`가 추가된다.

| 이름 | 타입 | 필수 | 제한 | 설명 |
|---|---|---|---|---|
| `q` | string | 예 | 공백 제거 후 1~100자 | 레시피 제목 부분 검색 |

### 요청 예시

```http
GET /recipes/search?q=김치찌개&tags=한식&difficulties=easy,medium&sort=latest&limit=24
```

브라우저가 한글과 공백을 URL 인코딩하도록 `URLSearchParams` 사용을 권장한다.

```ts
const params = new URLSearchParams({
  q: '초간단 김치찌개',
  sort: 'latest',
  limit: '24',
})
```

### 성공 응답

```json
{
  "items": [],
  "match_count": 124,
  "related_tags": [
    {
      "id": 3,
      "name": "집밥",
      "recipe_count": 45
    }
  ],
  "next_cursor": null
}
```

- `match_count`: 현재 검색어와 모든 필터를 적용한 전체 결과 수
- `related_tags`: 전체 검색 결과에 함께 붙은 태그 중 현재 선택하지 않은 태그, 최대 8개
- `related_tags[].recipe_count`: 현재 검색 결과 중 해당 태그를 가진 레시피 수
- `items=[]`이고 `match_count=0`이면 빈 검색 결과 UI 표시
- `next_cursor=null`이면 무한 스크롤 종료

관련 태그를 선택하면 기존 `tags`에 추가하고 `cursor` 없이 다시 검색한다.

## 5. 제목 자동완성

```http
GET /recipes/search/suggestions
```

### 쿼리 파라미터

| 이름 | 타입 | 필수 | 기본값 | 제한 |
|---|---|---|---|---|
| `q` | string | 예 | 없음 | 공백 제거 후 1~100자 |
| `limit` | integer | 아니요 | `5` | 1~10 |

### 요청 예시

```http
GET /recipes/search/suggestions?q=김치&limit=5
```

### 성공 응답

```json
{
  "items": [
    {
      "keyword": "초간단 김치찌개 만들기",
      "match_count": 12
    }
  ]
}
```

- 실제 공개 레시피 제목을 반환
- 동일한 제목은 한 항목으로 묶음
- `match_count`: 제목이 완전히 동일한 공개 레시피 수
- 개수 내림차순, 동률이면 제목 오름차순
- 입력 디바운스 권장값: 300ms
- 자동완성 항목 선택 시 해당 `keyword`를 `q`로 사용해 `/recipes/search` 요청
- 자동완성 선택은 상세 이동이 아니라 검색 결과 카드 목록으로 이동

## 6. 인기 태그

```http
GET /tags?limit=8
```

### 쿼리 파라미터

| 이름 | 타입 | 필수 | 기본값 | 제한 |
|---|---|---|---|---|
| `limit` | integer | 아니요 | `8` | 1~15 |

### 성공 응답

```json
{
  "items": [
    {
      "id": 1,
      "name": "한식",
      "recipe_count": 320
    }
  ]
}
```

전체 공개 레시피에서 많이 사용된 태그 순으로 반환한다. 동률이면 태그 이름 오름차순이다.

## 7. 오류 처리

잘못된 enum, 허용 범위를 벗어난 limit, 빈 검색어, 100자 초과 검색어, 정렬과 맞지 않는 커서는 다음 형식으로 반환된다.

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "잘못된 요청입니다",
  "code": "INVALID_INPUT"
}
```

프론트 처리 기준:

- `400 INVALID_INPUT`: 필터·커서 상태를 확인하고 첫 페이지 재요청
- 네트워크 오류: 재시도 UI 제공
- 첫 페이지 로딩: 카드 스켈레톤
- 다음 페이지 로딩: 기존 카드 유지 + 하단 로더
- 빈 목록: 빈 상태와 필터 초기화 액션 표시

## 8. 레시피 상태

| 상태 | 의미 | 전체 피드·검색 | 내 영상 |
|---|---|---|---|
| `processing` | AI 분석 중 | 숨김 | 진행 중 표시 |
| `review` | 분석 완료, 업로더 검토 대기 | 숨김 | 수정·올리기 표시 |
| `live` | 검토 완료 및 공개 | 표시 | 공개 완료 표시 |
| `failed` | 분석 실패 | 숨김 | 실패·재시도 표시 |

상태 흐름:

```text
processing → review → live
          ↘ failed
```

`POST /recipes/{recipeId}/publish`는 OWNER가 검토를 마친 레시피를 `review`에서 `live`로 전환한다.
이 API는 이번 검색 기능 구현 범위에는 포함되지 않으며 영상 가져오기 기능에서 구현한다.

## 9. 레시피 상세 및 영상 챕터

### 레시피 상세

```http
GET /recipes/{recipeId}
```

- `live`: 로그인 여부와 관계없이 조회 가능
- `processing`, `review`, `failed`: 업로드한 OWNER만 조회 가능
- 다른 사용자가 비공개 레시피에 접근하면 존재 여부를 숨기기 위해 `404 RECIPE_NOT_FOUND`
- 비로그인 응답은 `is_saved=false`, `is_owner=false`
- 삭제된 업로더의 정보는 `uploader=null`
- 아직 AI 분석 결과가 생성되지 않았다면 `tags`, `ingredients`, `steps`는 빈 배열
- `nutrition`은 1인분이나 100g 기준이 아닌 레시피 전체 분량의 예상 합계

```json
{
  "id": 10,
  "title": "닭가슴살 데리야끼 덮밥",
  "source": "youtube",
  "source_url": "https://youtube.com/example",
  "thumbnail_url": "https://example.com/thumbnail.jpg",
  "duration_sec": 272,
  "cook_minutes": 15,
  "difficulty": "easy",
  "save_count": 142,
  "status": "live",
  "nutrition": {
    "kcal": 480,
    "carb_g": 52.0,
    "protein_g": 32.0,
    "fat_g": 14.0
  },
  "uploader": {
    "id": 3,
    "nickname": "김밥햄선생",
    "avatar_url": "https://example.com/avatar.jpg"
  },
  "tags": ["고단백", "한식"],
  "ingredients": [
    {
      "id": 1,
      "name": "닭가슴살",
      "amount": 150.0,
      "unit": "g",
      "order_idx": 1
    }
  ],
  "steps": [
    {
      "id": 1,
      "order_idx": 1,
      "text": "닭가슴살을 한입 크기로 자른다."
    }
  ],
  "is_saved": false,
  "is_owner": false,
  "created_at": "2026-06-10T10:30:00",
  "updated_at": "2026-06-10T10:35:00"
}
```

### 영상 챕터

```http
GET /recipes/{recipeId}/chapters
```

상세 조회와 같은 공개 범위를 적용한다. 챕터는 `order_idx`, `id` 오름차순으로 반환하며 아직 생성되지 않았다면 `items=[]`로 반환한다.

```json
{
  "items": [
    {
      "id": 1,
      "order_idx": 1,
      "start_sec": 0,
      "end_sec": 35,
      "title": "닭가슴살 손질",
      "thumbnail_url": "https://example.com/chapter.jpg"
    }
  ]
}
```

## 10. 레시피 메타 및 영양성분 수정

두 API 모두 로그인이 필요하며 레시피를 업로드한 OWNER만 호출할 수 있다.

- 수정 가능 상태: `processing`, `review`, `live`
- `live` 레시피의 변경 내용은 전체 피드와 상세 화면에 즉시 반영
- `failed`, 비OWNER 또는 존재하지 않는 레시피: `404 RECIPE_NOT_FOUND`
- 성공 응답: `204 No Content`

### 제목 및 태그 수정

```http
PATCH /recipes/{recipeId}
Authorization: Bearer {accessToken}
Content-Type: application/json
```

```json
{
  "title": "초간단 닭가슴살 덮밥",
  "tags": ["한식", "고단백"]
}
```

| 필드 | 타입 | 필수 | 규칙 |
|---|---|---|---|
| `title` | string | 아니요 | 앞뒤 공백 제거 후 1~255자 |
| `tags` | string[] | 아니요 | 각 태그는 공백 제거 후 1~50자 |

- `title` 생략: 기존 제목 유지
- `tags` 생략: 기존 태그 유지
- `tags: []`: 기존 태그 전체 제거
- 태그 목록 전달: 기존 연결을 전달한 목록으로 전체 교체
- 중복 태그: 대소문자를 구분하지 않고 하나로 정리
- 기존 태그가 있으면 DB 표기를 사용하고, 없으면 첫 번째 입력 표기로 생성
- 존재하지 않는 태그: 자동 생성
- 두 필드 모두 생략: `400 INVALID_INPUT`

### 영양성분 수정

```http
PATCH /recipes/{recipeId}/nutrition
Authorization: Bearer {accessToken}
Content-Type: application/json
```

```json
{
  "kcal": 480,
  "carb_g": 52.0,
  "protein_g": 32.0,
  "fat_g": 14.0
}
```

모든 값은 **레시피 전체 분량의 예상 영양성분 합계**다.

| 필드 | 타입 | 필수 | 규칙 |
|---|---|---|---|
| `kcal` | integer | 아니요 | 0 이상 |
| `carb_g` | number | 아니요 | 0 이상의 유한한 값 |
| `protein_g` | number | 아니요 | 0 이상의 유한한 값 |
| `fat_g` | number | 아니요 | 0 이상의 유한한 값 |

- 일부 필드만 전달 가능하며 생략한 값은 유지
- 모든 필드 생략: `400 INVALID_INPUT`
- 음수, `NaN`, 무한대: `400 INVALID_INPUT`

## 11. 재료 및 조리 단계 일괄 수정

두 API 모두 로그인이 필요하며 레시피를 업로드한 OWNER만 호출할 수 있다.

- 수정 가능 상태: `processing`, `review`, `live`
- `live` 레시피의 변경 내용은 상세 화면에 즉시 반영
- `failed`, 비OWNER 또는 존재하지 않는 레시피: `404 RECIPE_NOT_FOUND`
- 요청 배열로 기존 데이터를 전체 교체
- `items: []`: 기존 데이터 전체 삭제
- 배열 순서대로 서버가 `order_idx`를 1부터 부여
- 성공 응답: `204 No Content`

### 재료 일괄 수정

```http
PUT /recipes/{recipeId}/ingredients
Authorization: Bearer {accessToken}
Content-Type: application/json
```

```json
{
  "items": [
    {
      "name": "닭가슴살",
      "amount": 150.0,
      "unit": "g"
    },
    {
      "name": "양파",
      "amount": 0.5,
      "unit": "개"
    }
  ]
}
```

| 필드 | 타입 | 필수 | 규칙 |
|---|---|---|---|
| `items` | array | 예 | 빈 배열 허용 |
| `items[].name` | string | 예 | 공백 제거 후 1~100자 |
| `items[].amount` | number | 아니요 | 0보다 큰 유한한 값 |
| `items[].unit` | string | 아니요 | 공백 제거 후 최대 20자, 빈 값은 `null` 저장 |

프론트는 사용자가 정렬한 재료 배열을 그대로 전송하며 `order_idx`를 보내지 않는다.

### 조리 단계 일괄 수정

```http
PUT /recipes/{recipeId}/steps
Authorization: Bearer {accessToken}
Content-Type: application/json
```

```json
{
  "items": [
    {
      "text": "닭가슴살을 한입 크기로 자른다."
    },
    {
      "text": "팬에 재료를 넣고 볶는다."
    }
  ]
}
```

| 필드 | 타입 | 필수 | 규칙 |
|---|---|---|---|
| `items` | array | 예 | 빈 배열 허용 |
| `items[].text` | string | 예 | 공백 제거 후 1~1000자 |

프론트는 사용자가 정렬한 단계 배열을 그대로 전송하며 `order_idx`를 보내지 않는다.

## 12. 레시피 삭제

```http
DELETE /recipes/{recipeId}
Authorization: Bearer {accessToken}
```

- 로그인한 OWNER만 삭제 가능
- `processing`, `review`, `live`, `failed` 모든 상태에서 삭제 가능
- 비OWNER 또는 존재하지 않는 레시피: `404 RECIPE_NOT_FOUND`
- 성공 응답: `204 No Content`
- 레시피 행을 실제로 제거하는 하드 삭제
- 삭제한 영상의 `source_url`은 유니크 제약에서 사라지므로 나중에 다시 등록 가능

레시피 삭제 시 FK의 `ON DELETE CASCADE`에 따라 다음 연결 데이터도 함께 삭제된다.

- 재료 `recipe_ingredient`
- 조리 단계 `recipe_step`
- 영상 챕터 `recipe_chapter`
- 태그 연결 `recipe_tag`
- 사용자 저장 연결 `saved_recipe`

공용 태그인 `tag` 행 자체는 삭제하지 않는다.

## 13. 레시피 저장 및 저장 취소

두 API 모두 로그인이 필요하며 `status=live`인 레시피만 대상으로 한다.

- 본인이 업로드한 레시피도 저장 가능
- 존재하지 않거나 `live`가 아닌 레시피: `404 RECIPE_NOT_FOUND`
- 성공 응답: `200 OK`
- 저장 관계와 `save_count` 변경은 하나의 트랜잭션으로 처리

### 레시피 저장

```http
POST /recipes/{recipeId}/save
Authorization: Bearer {accessToken}
```

```json
{
  "is_saved": true,
  "save_count": 143
}
```

이미 저장한 레시피를 다시 저장해도 성공으로 처리한다.

- 저장 관계를 중복 생성하지 않음
- `save_count`를 증가시키지 않음
- 현재 저장 상태와 저장 수를 동일한 응답 형식으로 반환

### 레시피 저장 취소

```http
DELETE /recipes/{recipeId}/save
Authorization: Bearer {accessToken}
```

```json
{
  "is_saved": false,
  "save_count": 142
}
```

저장하지 않은 레시피의 저장을 취소해도 성공으로 처리한다.

- 삭제할 저장 관계가 없으면 `save_count`를 감소시키지 않음
- `save_count`는 0 미만으로 감소하지 않음
- 현재 저장 상태와 저장 수를 동일한 응답 형식으로 반환

### 응답 필드

| 필드 | 타입 | nullable | 설명 |
|---|---|---|---|
| `is_saved` | boolean | 아니요 | 요청 처리 후 현재 사용자의 저장 상태 |
| `save_count` | number | 아니요 | 요청 처리 후 레시피의 전체 저장 수 |

## 14. 저장한 레시피 목록

```http
GET /me/saved?sort=recent&cursor=&limit=24
Authorization: Bearer {accessToken}
```

로그인 사용자가 저장한 `live` 레시피만 조회한다. 다른 사용자의 저장 목록은 포함하지 않는다.

### 정렬

| API 값 | 화면 문구 | 정렬 기준 |
|---|---|---|
| `recent` | 최근 저장순 | 사용자가 저장한 시각 내림차순 |
| `popular` | 저장 많은 순 | 현재 저장 수 내림차순 |
| `shortest` | 조리시간 짧은 순 | 조리시간 오름차순, 미등록 레시피는 마지막 |

기본값은 `recent`다. 정렬을 변경하면 기존 `cursor`를 버리고 첫 페이지부터 요청한다.

### 쿼리 파라미터

| 이름 | 타입 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| `sort` | enum | 아니요 | `recent` | `recent`, `popular`, `shortest` |
| `cursor` | string | 아니요 | 없음 | 이전 응답의 `next_cursor` |
| `limit` | integer | 아니요 | `24` | 1~60 |

### 성공 응답

```json
{
  "items": [
    {
      "id": 10,
      "title": "고단백 김치볶음밥",
      "thumbnail_url": "https://example.com/thumbnail.jpg",
      "source": "youtube",
      "duration_sec": 420,
      "cook_minutes": 15,
      "difficulty": "easy",
      "kcal": 520,
      "save_count": 127,
      "tags": ["한식", "고단백"],
      "created_at": "2026-06-10T10:30:00"
    }
  ],
  "next_cursor": "eyJzb3J0IjoicmVjZW50In0"
}
```

항목은 공개 레시피 목록과 같은 카드 필드를 사용한다. 저장 시각인 `saved_at`은 응답에 포함하지 않는다.

### 페이지네이션

- 응답의 `next_cursor`를 다음 요청의 `cursor`로 그대로 전달
- `next_cursor=null`이면 마지막 페이지
- 정렬값이 바뀌면 기존 커서 폐기
- 커서는 정렬 기준값과 레시피 ID를 포함하는 불투명 문자열
- 커서를 프론트에서 해석하거나 수정하지 않음

### 프론트 처리 기준

- `items=[]`: 저장한 레시피가 없는 빈 상태 표시
- `401 UNAUTHORIZED`: 로그인 화면으로 이동
- `400 INVALID_INPUT`: 정렬·커서를 초기화하고 첫 페이지 재요청
- 저장 취소 성공: 해당 카드를 즉시 제거하거나 목록을 다시 조회
