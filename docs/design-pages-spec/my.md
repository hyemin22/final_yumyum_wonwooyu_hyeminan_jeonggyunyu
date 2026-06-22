# 페이지 명세 · 마이

## 공통

- 기준 프로토타입: `docs/prototype/f5-standalone.html`
- 마이 그룹 핵심 라우트
  - `/me`
  - `/me/photos`
  - `/me/saved`
  - `/me/recipes`
  - `/me/stories`
  - `/me/settings`
- 모바일은 `MyProfileTabs`, 웹은 `MyHubSidebar` 기반의 마이 IA를 공통 사용한다.

---

### mypage

- 상태: ✅ 구현 완료
- prototype label: 월간 통계
- vue file: `frontend/src/features/me/pages/MyHubPage.vue`
- route: `/me`
- meta: `{ chrome: true, variant: 'home', title: '마이', tab: 'mypage' }`
- behavior:
  - 마이 허브의 본문 영역으로 렌더링된다.
  - 모바일은 프로필 헤더 + 가로 탭 + 월간 통계 본문 구조를 사용한다.
  - 웹은 좌측 프로필 사이드바 + 우측 본문 구조를 사용한다.
  - 월 이동 화살표는 현재 `disabled` 상태다.
  - 통계 카드, 6개월 추이, Top5, 식사 시간대는 하드코딩 수치 대신 `Coming Soon` 안내 UI로 표시한다.
  - AI 코치 영역도 월간 인사이트 준비 중 안내 UI로 표시한다.

---

### settings

- 상태: ✅ 구현 완료
- prototype label: 설정
- vue file: `frontend/src/features/me/pages/SettingsHubPage.vue`
- route: `/me/settings`
- behavior:
  - 계정, 알림, 화면, 앱 정보, 계정 관리 섹션으로 구성된다.
  - 알림 토글, 다크 모드 토글, 공개 범위 선택 UI가 포함된다.
  - 이용약관, 개인정보 처리방침, 연결된 계정, 데이터 내보내기 페이지로 실제 라우팅된다.
  - 설정 허브에서 약관/개인정보 항목이 노출된다.

---

### setLinked

- 상태: ✅ 구현 완료
- prototype label: 설정 · 연결된 계정
- vue file: `frontend/src/features/me/pages/LinkedAccountsPage.vue`
- route: `/me/settings/linked`
- behavior:
  - 카카오, 구글, 애플 계정을 카드형 목록으로 보여준다.
  - 연결/해제 버튼은 정적 UI로 렌더링된다.
  - 설정 허브에서 직접 진입 가능하다.

---

### setExport

- 상태: ✅ 구현 완료
- prototype label: 설정 · 데이터 내보내기
- vue file: `frontend/src/features/me/pages/ExportDataPage.vue`
- route: `/me/settings/export`
- behavior:
  - 내보낼 데이터 범위와 파일 형식 카드가 표시된다.
  - 요청 버튼을 포함한 정적 화면으로 구현되어 있다.
  - 설정 허브에서 직접 진입 가능하다.

---

### setTerms

- 상태: ✅ 구현 완료
- prototype label: 설정 · 이용약관
- vue file: `frontend/src/features/me/pages/TermsOfServicePage.vue`
- route: `/me/settings/terms`
- behavior:
  - 스크롤 가능한 정적 문서 뷰다.
  - 최종 업데이트 정보와 조항형 본문을 렌더링한다.
  - 설정 허브 앱 정보 섹션에서 진입한다.

---

### setPrivacy

- 상태: ✅ 구현 완료
- prototype label: 설정 · 개인정보 처리방침
- vue file: `frontend/src/features/me/pages/PrivacyPolicyPage.vue`
- route: `/me/settings/privacy`
- behavior:
  - 스크롤 가능한 정적 문서 뷰다.
  - 최종 업데이트 정보와 항목형 본문을 렌더링한다.
  - 설정 허브 앱 정보 섹션에서 진입한다.

---

### photos

- 상태: ✅ 구현 완료
- prototype label: 내 사진
- vue file: `frontend/src/features/me/pages/MyPhotosPage.vue`
- route: `/me/photos`
- meta: `{ chrome: true, variant: 'home', title: '마이', tab: 'mypage' }`
- behavior:
  - 모바일은 `MyProfileTabs`, 웹은 `MyHubSidebar` 기반으로 렌더링된다.
  - 전용 사진 API가 없어 최근 N일의 `GET /meals?date=YYYY-MM-DD` 응답을 순회해서 사진 목록을 구성한다.
  - 총 사진 수는 실제 데이터 개수로 표시한다.
  - 데이터가 0개면 빈 상태 UI를 표시한다.

---

### 참고

- 이 문서는 현재 구현된 마이/설정 허브 관련 화면 기준으로 최신화했다.
- 나머지 세부 화면은 각 구현 파일 기준으로 후속 정리한다.
