# 백엔드 코드 리뷰 정리: 카카오 로그인 방어 코드, 회원 hard delete FK 정책

대상 브랜치: `feat/ujk/onboarding`

이 문서는 이미 `develop`에 머지된 코드 기준으로, 후속 수정이 필요한 부분을 팀원이 이해하기 쉽게 정리한 내용입니다.

## 1. 카카오 사용자 정보 응답이 비정상일 때 500이 날 수 있음

### 현재 코드 흐름

`AuthService.kakaoLogin()`은 `kakaoClient.getUserInfo()`가 항상 정상적인 `KakaoUserInfo` 객체를 반환한다고 가정하고 바로 `getId()`를 호출합니다.

```java
KakaoUserInfo kakaoUser = kakaoClient.getUserInfo(req.getCode(), req.getRedirectUri());
if (kakaoUser.getId() == null) {
    throw new BusinessException(ErrorCode.INVALID_TOKEN);
}
```

하지만 `KakaoClient.getUserInfo()`는 `RestClient.body(KakaoUserInfo.class)` 결과를 그대로 반환합니다.

```java
return restClient.get()
        .uri(userInfoUrl)
        .header("Authorization", "Bearer " + accessToken)
        .retrieve()
        .body(KakaoUserInfo.class);
```

정상적인 카카오 API라면 `/v2/user/me` 성공 응답에 `id`가 포함된 JSON body가 옵니다. 그래서 실제 발생 가능성은 낮습니다.

다만 외부 API 호출 경계에서는 다음과 같은 예외 상황이 생길 수 있습니다.

- 프록시/API Gateway/Mock 서버가 장애나 설정 오류로 `200 OK` + 빈 body를 반환
- 테스트 더블이나 스테이징 fake API가 body 없이 성공 응답을 반환
- 외부 응답 매핑 결과가 `null`이 되는 예외적 상황

이 경우 `kakaoUser`가 `null`인데 `kakaoUser.getId()`를 호출하게 되어 `NullPointerException`이 발생합니다. 이 예외는 `BusinessException`이 아니므로 전역 예외 처리에서 `500 INTERNAL_ERROR`로 응답됩니다.

### 영향

사용자 입장에서는 카카오 로그인 버튼을 눌렀는데 인증 실패가 아니라 서버 오류처럼 보일 수 있습니다.

```text
카카오 로그인 시도
-> 외부 응답이 비정상적으로 비어 있음
-> NullPointerException 발생
-> 500 INTERNAL_ERROR
```

서버 로그에도 인증 실패가 아니라 NPE가 남기 때문에 원인 분류가 어려워집니다.

### 수정 방향

외부 API 응답 검증 책임은 `KakaoClient` 쪽에 두는 것이 좋습니다. `getUserInfo()`가 반환했다면 최소한 `null`이 아니고 `id`가 있는 객체라는 계약을 만들어주는 방식입니다.

```java
KakaoUserInfo userInfo = restClient.get()
        .uri(userInfoUrl)
        .header("Authorization", "Bearer " + accessToken)
        .retrieve()
        .body(KakaoUserInfo.class);

if (userInfo == null || userInfo.getId() == null) {
    throw new BusinessException(ErrorCode.INVALID_TOKEN);
}

return userInfo;
```

더 엄밀하게 하려면 카카오 토큰이 잘못된 경우는 `INVALID_TOKEN`, 카카오 응답 자체가 비정상인 경우는 `EXTERNAL_AUTH_FAILED` 같은 별도 에러코드로 나눌 수도 있습니다. 현재 에러코드 체계에서는 우선 `INVALID_TOKEN`으로 정리해도 500 NPE를 피할 수 있습니다.

## 2. 30일 후 hard delete 정책과 실제 FK 옵션이 맞지 않음

### 문서상 정책

`docs/account_deletion_decisions.md`에는 회원 탈퇴 후 30일이 지난 계정을 hard delete할 때, 사용자 종속 데이터는 FK `ON DELETE CASCADE`로 정리하는 정책이 정리되어 있습니다.

문서 기준 cascade 대상:

- `auth_identity`
- `meal_entry`
- `saved_recipe`
- `story`
- `chat_session`
- `daily_summary`
- `weekly_summary`
- `monthly_summary`
- `insight`

그리고 `recipe.uploader_user_id`는 콘텐츠 보존을 위해 `ON DELETE SET NULL` 정책입니다.

### 현재 schema.sql 상태

실제 `schema.sql`에서는 일부 FK에만 cascade가 적용되어 있고, 여러 user 참조 FK에는 cascade가 없습니다.

예를 들어 `auth_identity`는 다음처럼 되어 있습니다.

```sql
CONSTRAINT fk_auth_user FOREIGN KEY (user_id) REFERENCES users(id)
```

`meal_entry`, `story`, `chat_session`, summary/insight 계열도 같은 방식이면, 나중에 30일 경과 계정을 hard delete할 때 문제가 생깁니다.

```sql
DELETE FROM users WHERE id = ?
```

위 쿼리를 실행했을 때 해당 유저를 참조하는 row가 남아 있으면 DB가 참조 무결성 위반으로 삭제를 막습니다.

### 영향

현재 soft delete만 하는 단계에서는 바로 터지지 않습니다. 문제는 추후 30일 후 hard delete 배치를 구현할 때 발생합니다.

```text
users.deleted_at 기록
-> 30일 경과
-> hard delete 배치 실행
-> auth_identity / meal_entry / story 등이 users.id를 참조 중
-> FK 제약 때문에 DELETE FROM users 실패
```

즉 문서상 삭제 정책과 실제 DB 제약이 다르면, 나중에 배치를 구현해도 운영 데이터 삭제가 실패할 수 있습니다.

### 수정 방향

정책을 유지한다면 `users(id)`를 참조하는 개인 데이터 테이블의 FK를 문서와 동일하게 맞춰야 합니다.

예시:

```sql
CONSTRAINT fk_auth_user
    FOREIGN KEY (user_id) REFERENCES users(id)
    ON DELETE CASCADE
```

`recipe.uploader_user_id`는 이미 문서 의도대로 다음 형태가 맞습니다.

```sql
FOREIGN KEY (uploader_user_id) REFERENCES users(id) ON DELETE SET NULL
```

주의할 점은 `saved_recipe`처럼 비정규화 카운터(`recipe.save_count`)와 연결된 테이블입니다. DB cascade는 row를 조용히 지우기 때문에, hard delete 배치에서 cascade 전에 저장 수 차감 같은 애플리케이션 부수효과를 먼저 처리해야 합니다.

### 확인 포인트

- 문서의 FK 정책과 `schema.sql`이 일치하는지 확인
- hard delete 배치 구현 전에 실제 DB migration에도 동일한 FK 옵션 반영
- `save_count`처럼 cascade만으로 처리되지 않는 값은 배치 로직에서 별도 보정
