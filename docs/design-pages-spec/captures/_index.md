# 프로토타입 화면 캡처 (ground truth)

`docs/prototype/냠냠 프로토타입 (F5 디자인) · standalone.html` 을 **실제 렌더링**해 화면별 앱/웹 프레임을 클립 캡처한 것.
프로토타입은 런타임 SPA 라 정적 텍스트로 화면을 읽을 수 없어, 브라우저 렌더링 캡처가 유일한 ground truth 다.

- 재생성: `node docs/prototype/capture-screens.mjs` (전체 51) · `... home feed` (일부) — 상세는 스크립트 헤더 주석.
- 파일명: `<route.id>-app.png`, `<route.id>-web.png` (web 없는 앱 전용 화면은 app 만).
- 화면 id·라벨·그룹·앱/웹·전이(flow) 전체 목록은 [`../_prototype-realign.md`](../_prototype-realign.md).

## 전수 캡처 완료 (51화면 · 94 PNG)

`node docs/prototype/capture-screens.mjs` 로 전 화면(51개 route.id)을 일괄 생성했다. 앱+웹 양쪽 있는 화면 2장, 앱 전용(`web: null`) 화면 1장(app.png만). 총 94 PNG.

개별 파일은 `captures/<route.id>-{app,web}.png` 패턴. 화면 목록 전체는 [`../_prototype-realign.md`](../_prototype-realign.md) §2 인벤토리 참조.
