# 프론트엔드 코드 리뷰 정리: 만료된 access token이 공개 auth API를 막는 문제

대상 브랜치: `feat/ujk/onboarding`

이 문서는 프론트엔드 팀원에게 공유하기 위한 내용입니다. 핵심은 `axios` 인터셉터가 모든 요청에 access token을 붙이고, 백엔드 JWT 필터가 공개 API에서도 만료 토큰을 먼저 검증하면서 refresh 요청이 막힐 수 있다는 점입니다.

## 현재 프론트 코드

`frontend/src/services/http.ts`에서 요청 인터셉터가 모든 요청에 `Authorization` 헤더를 붙입니다.

```ts
http.interceptors.request.use((config) => {
  const token = localStorage.getItem('access_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})
```

이 방식은 `/me`, `/me/body`, `/me/goal`처럼 인증이 필요한 API에는 편리합니다.

하지만 다음처럼 인증 없이 호출되어야 하는 auth API에도 access token이 붙습니다.

- `POST /auth/email/login`
- `POST /auth/email/signup`
- `POST /auth/kakao`
- `POST /auth/token/refresh`

## 백엔드 동작

백엔드 `SecurityConfig`에서는 위 auth API를 `permitAll()`로 열어두고 있습니다.

```java
.requestMatchers(
        "/auth/email/signup",
        "/auth/email/login",
        "/auth/token/refresh",
        "/auth/kakao"
).permitAll()
```

하지만 `JwtAuthFilter`는 경로가 `permitAll`인지와 상관없이, `Authorization` 헤더가 있으면 먼저 토큰을 검증합니다.

```java
String token = resolveToken(request);

if (token != null) {
    Claims claims = jwtProvider.getClaims(token);
    ...
}
```

만료된 access token이면 여기서 `ExpiredJwtException`이 발생하고, 필터가 바로 `401 INVALID_TOKEN`을 응답한 뒤 요청을 중단합니다.

즉 `permitAll`이라고 해도, 만료된 bearer token이 헤더에 있으면 컨트롤러까지 도달하지 못합니다.

## 문제가 되는 시나리오

사용자의 access token이 만료되어 있고, localStorage에는 아직 남아 있는 상황을 가정합니다.

```text
1. localStorage에 만료된 access_token이 있음
2. 프론트가 /auth/token/refresh 요청을 보냄
3. axios 인터셉터가 만료된 access token을 Authorization 헤더에 붙임
4. 백엔드 JwtAuthFilter가 refresh 컨트롤러보다 먼저 access token을 검증
5. 만료 토큰이라 401 응답
6. /auth/token/refresh 컨트롤러가 실행되지 않음
7. refresh token으로 access token을 재발급받을 수 없음
```

결과적으로 사용자는 refresh token이 아직 유효해도 자동 로그인 연장에 실패하고, 다시 로그인해야 할 수 있습니다.

같은 이유로 로그인/회원가입 요청도 localStorage에 잘못된 access token이 남아 있으면 불필요하게 401로 막힐 수 있습니다.

## 사용자 경험

사용자 입장에서는 다음처럼 보일 수 있습니다.

```text
앱 접속
-> 세션 연장을 시도함
-> refresh 요청 실패
-> 갑자기 로그아웃되거나 로그인 화면으로 이동
```

또는 로그인 화면에서 다시 로그인하려고 해도, 기존 만료 access token이 계속 붙어서 로그인 API가 401로 막히는 이상한 경험이 생길 수 있습니다.

## 프론트 수정 방향

가장 단순한 해결은 auth 공개 API에는 access token을 붙이지 않는 것입니다.

예시:

```ts
const publicAuthPaths = [
  '/auth/email/login',
  '/auth/email/signup',
  '/auth/kakao',
  '/auth/token/refresh',
]

http.interceptors.request.use((config) => {
  const url = config.url ?? ''
  const isPublicAuth = publicAuthPaths.some((path) => url.startsWith(path))

  if (!isPublicAuth) {
    const token = localStorage.getItem('access_token')
    if (token) config.headers.Authorization = `Bearer ${token}`
  }

  return config
})
```

추가로 refresh 전용 요청은 별도 axios instance를 쓰는 방식도 좋습니다.

```ts
export const publicHttp = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 10_000,
})
```

그리고 로그인, 회원가입, 카카오 로그인, 토큰 재발급은 `publicHttp`로 호출하고, 인증이 필요한 API만 기존 `http`를 사용합니다.

## 백엔드 쪽 대안

프론트 수정과 별개로, 백엔드에서도 `JwtAuthFilter`가 공개 auth 경로에서는 토큰 검증을 skip하도록 만들 수 있습니다.

다만 프론트 관점에서는 공개 API에 굳이 access token을 붙이지 않는 것이 더 명확합니다. 특히 `/auth/token/refresh`는 refresh token body만으로 처리되는 API이므로 access token 헤더가 필요하지 않습니다.

## 권장 결론

- 프론트에서 공개 auth API에는 `Authorization` 헤더를 붙이지 않도록 분기
- 가능하면 public API용 axios instance와 인증 API용 axios instance를 분리
- refresh 실패 시에는 access/refresh token 정리 후 로그인 화면으로 이동
- 백엔드도 방어적으로 permitAll 경로 skip 여부를 검토
