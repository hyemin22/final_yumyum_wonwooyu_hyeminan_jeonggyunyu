# 프로토타입 화면 캡처 (ground truth)

`docs/prototype/냠냠 프로토타입 (F5 디자인) · standalone.html` 을 **실제 렌더링**해 화면별 앱/웹 프레임을 클립 캡처한 것.
프로토타입은 런타임 SPA 라 정적 텍스트로 화면을 읽을 수 없어, 브라우저 렌더링 캡처가 유일한 ground truth 다.

- 재생성: `node docs/prototype/capture-screens.mjs` (전체 51) · `... home feed` (일부) — 상세는 스크립트 헤더 주석.
- 파일명: `<route.id>-app.png`, `<route.id>-web.png` (web 없는 앱 전용 화면은 app 만).
- 화면 id·라벨·그룹·앱/웹·전이(flow) 전체 목록은 [`../_prototype-realign.md`](../_prototype-realign.md).

## 현재 커밋된 캡처 (구현 완료 페이지 + 마이 허브 = 10 화면)

수작업 검증용으로 **구현된 페이지 중심**으로 먼저 캡처했다. 나머지 미구현 화면은 위 스크립트로 일괄 생성한다.

| route.id | 라벨 | app | web |
|---|---|---|---|
| `auth` | 진입 (시작 화면) | ✅ | ✅ |
| `authLogin` | 이메일 로그인 | ✅ | ✅ |
| `onboard` | 개인정보 STEP1 (닉네임) | ✅ | ✅ |
| `home` | 홈 · 대시보드 (F5) | ✅ | ✅ |
| `feed` | 레시피 | ✅ | ✅ |
| `feedSearch` | 검색 | ✅ | ✅ |
| `detail` | 영상/레시피 상세 | ✅ | ✅ |
| `capture1` | STEP 1 식사+사진 | ✅ | ✅ |
| `saved` | 저장한 레시피 | ✅ | ✅ |
| `mypage` | 월간 통계(마이 허브) | ✅ | ✅ |
