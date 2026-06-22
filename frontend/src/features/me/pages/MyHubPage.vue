<script setup lang="ts">
/**
 * 마이 허브 (MyV1 / WebV4) — 라우트: /me
 *
 * 한 페이지에서 md 분기로 모바일/웹 두 레이아웃 모두 렌더.
 * 크롬(프로필 헤더·가로 탭·⚙ teleport / 웹 사이드바)은 공유 컴포넌트
 * MyProfileTabs·MyHubSidebar 로 추출(MyVideosPage 등과 공용). 본문은 월간 통계 준비중 placeholder.
 * 진입 전 전역 가드가 GET /me로 store를 수화하므로 여기서 추가 fetch·가드 없음.
 *
 * 서브 네비: 저장 → /me/saved, 스토리 → /me/stories, ⚙ → /me/settings.
 * 어느 레이아웃 subtree에서도 API 호출/타이머/구독을 만들지 않는다(store ref 읽기만).
 */
import { Card } from '@/shared/design-system'
import MyProfileTabs from '@/features/me/components/MyProfileTabs.vue'
import MyHubSidebar from '@/features/me/components/MyHubSidebar.vue'
</script>

<template>
  <!-- ─────────────────────────── 모바일 ─────────────────────────── -->
  <div class="md:hidden bg-[var(--color-bg)]">
    <main class="px-5 pt-6">
      <MyProfileTabs active="stats" />

      <!-- 본문: 월간 통계 준비중 placeholder -->
      <!-- TODO(#summaries): GET /summaries/monthly 구현 시 월 캘린더·추세 차트로 교체 -->
      <Card variant="surface" radius="lg" class="mt-4 flex flex-col gap-3 p-5">
        <div class="flex items-center gap-2">
          <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
            월간 통계
          </p>
          <span class="rounded-full bg-[var(--color-bg-muted)] px-2 py-0.5 text-xs font-semibold text-[color:var(--color-text-muted)]">
            준비중
          </span>
        </div>
        <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
          월별 식사 기록과 추세를 곧 여기에서 확인할 수 있어요.
        </p>
      </Card>
    </main>
  </div>

  <!-- ─────────────────────────── 웹 ─────────────────────────── -->
  <div class="hidden md:block bg-[var(--color-bg)]">
    <main class="px-8 py-8">
      <div class="mx-auto grid max-w-screen-xl grid-cols-[260px_minmax(0,1fr)] gap-6">
        <MyHubSidebar active="stats" />

        <!-- 본문: 월간 통계 준비중 placeholder -->
        <!-- TODO(#summaries): GET /summaries/monthly 구현 시 월 캘린더·추세 차트로 교체 -->
        <Card variant="surface" radius="lg" class="flex flex-col gap-4 p-6">
          <header class="flex items-center gap-2">
            <p class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
              월간 통계
            </p>
            <span class="rounded-full bg-[var(--color-bg-muted)] px-2 py-0.5 text-xs font-semibold text-[color:var(--color-text-muted)]">
              준비중
            </span>
          </header>
          <div
            class="grid h-48 place-items-center rounded-[var(--radius-md)] bg-[var(--color-bg-muted)] text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
            aria-label="월간 통계 차트(자리표시자)"
          >
            월별 식사 기록과 추세를 곧 여기에서 확인할 수 있어요.
          </div>
        </Card>
      </div>
    </main>
  </div>
</template>
