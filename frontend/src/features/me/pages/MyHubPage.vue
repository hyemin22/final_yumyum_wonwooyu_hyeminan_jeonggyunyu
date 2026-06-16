<script setup lang="ts">
/**
 * 마이 허브 (MyV1 / WebV4) — 라우트: /me
 *
 * 한 페이지에서 md 분기로 모바일/웹 두 레이아웃 모두 렌더.
 * 데이터는 useMeStore의 nickname/avatarUrl ref만 읽음(반응형).
 * 진입 전 전역 가드가 GET /me로 store를 수화하므로 여기서 추가 fetch·가드 없음.
 *
 * 서브 네비: 저장 → /me/saved(구현됨). 통계·내 사진·내 영상·스토리는 준비중(라우트 미연결).
 * 어느 레이아웃 subtree에서도 API 호출/타이머/구독을 만들지 않는다(store ref 읽기만).
 */
import { storeToRefs } from 'pinia'
import { useRouter } from 'vue-router'
import { Card, Fab, TabBar } from '@/shared/design-system'
import { useMeStore } from '@/features/me/store'
import UserAvatar from '@/features/me/components/UserAvatar.vue'

const router = useRouter()

const meStore = useMeStore()
const { nickname, avatarUrl } = storeToRefs(meStore)
</script>

<template>
  <!-- ─────────────────────────── 모바일 ─────────────────────────── -->
  <div class="md:hidden flex min-h-dvh flex-col bg-[var(--color-bg)]">
    <main class="flex-1 overflow-y-auto px-5 pt-6 pb-28">
      <div class="flex items-center justify-between">
        <h1 class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
          마이
        </h1>
        <!-- ⚙ 설정은 planned — 라우트 미연결, 시각적 자리만 -->
        <span
          aria-hidden="true"
          class="text-[length:var(--font-size-h1)] text-[color:var(--color-text-muted)]"
        >
          ⚙
        </span>
      </div>

      <!-- 프로필 헤더 -->
      <div class="mt-5 flex items-center gap-4">
        <UserAvatar :nickname="nickname" :avatar-url="avatarUrl" size="lg" />
        <p class="text-[length:var(--font-size-display)] font-extrabold text-[color:var(--color-text)]">
          {{ nickname ?? '냠냠 회원' }}
        </p>
      </div>

      <!-- 가로 탭 스트립: 통계(활성)·내 사진·저장·내 영상·스토리 -->
      <nav
        aria-label="마이 메뉴"
        class="mt-6 flex gap-2 overflow-x-auto pb-1 text-[length:var(--font-size-label)] font-semibold"
      >
        <span
          aria-current="page"
          class="shrink-0 rounded-full bg-[var(--color-brand-tint)] px-3 py-1.5 text-[color:var(--color-brand-deep)]"
        >
          통계
        </span>
        <span
          aria-disabled="true"
          class="shrink-0 rounded-full bg-[var(--color-bg-muted)] px-3 py-1.5 text-[color:var(--color-text-muted)]"
        >
          내 사진
        </span>
        <RouterLink
          to="/me/saved"
          class="shrink-0 rounded-full bg-[var(--color-bg-muted)] px-3 py-1.5 text-[color:var(--color-text-soft)]"
        >
          저장
        </RouterLink>
        <span
          aria-disabled="true"
          class="shrink-0 rounded-full bg-[var(--color-bg-muted)] px-3 py-1.5 text-[color:var(--color-text-muted)]"
        >
          내 영상
        </span>
        <span
          aria-disabled="true"
          class="shrink-0 rounded-full bg-[var(--color-bg-muted)] px-3 py-1.5 text-[color:var(--color-text-muted)]"
        >
          스토리
        </span>
      </nav>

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

    <TabBar active="mypage">
      <template #fab>
        <Fab variant="accent" size="lg" :ariaLabel="'끼니 기록'" @click="router.push('/capture')" />
      </template>
    </TabBar>
  </div>

  <!-- ─────────────────────────── 웹 ─────────────────────────── -->
  <div class="hidden md:grid min-h-dvh grid-rows-[64px_1fr] bg-[var(--color-bg)]">
    <!-- 상단 인라인 헤더 — HomePage 웹 헤더 미러(공용 추출 금지). 우측 끝 아바타는 /me 자기 자신이라 비링크. -->
    <header
      class="z-10 flex items-center gap-6 border-b border-[var(--color-border)] bg-[var(--color-bg-surface)] px-8"
    >
      <div class="flex items-center gap-2">
        <span
          aria-hidden="true"
          class="grid size-8 place-items-center rounded-[var(--radius-sm)] bg-[var(--color-brand)] font-extrabold text-[color:var(--color-text-on-brand)]"
        >
          n
        </span>
        <span class="text-[length:var(--font-size-body)] font-extrabold text-[color:var(--color-text)]">nyamnyam</span>
      </div>
      <nav class="flex gap-5 text-[length:var(--font-size-label)] font-semibold">
        <RouterLink to="/home" class="text-[color:var(--color-text-soft)] hover:text-[color:var(--color-text)]">홈</RouterLink>
        <RouterLink to="/feed" class="text-[color:var(--color-text-soft)] hover:text-[color:var(--color-text)]">레시피</RouterLink>
        <a class="text-[color:var(--color-text-soft)] hover:text-[color:var(--color-text)]">추천</a>
      </nav>
      <div
        class="ml-4 flex flex-1 items-center gap-2 rounded-[var(--radius-pill)] bg-[var(--color-bg-muted)] px-4 py-2 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
      >
        <span aria-hidden="true">🔍</span>
        <span>레시피 검색</span>
      </div>
      <div class="flex items-center gap-2">
        <button
          type="button"
          class="rounded-[var(--radius-pill)] bg-[var(--color-accent)] px-3 py-2 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-on-accent)] shadow-[var(--shadow-accent)]"
          @click="router.push('/capture')"
        >
          ＋ 끼니 기록
        </button>
        <button
          type="button"
          class="rounded-[var(--radius-pill)] border border-[var(--color-border)] px-3 py-2 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)]"
        >
          ＋ 레시피 영상
        </button>
        <button
          type="button"
          class="rounded-[var(--radius-pill)] border border-[var(--color-border)] px-3 py-2 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)]"
        >
          ✨ 스토리 만들기
        </button>
      </div>
      <UserAvatar :nickname="nickname" :avatar-url="avatarUrl" size="sm" />
    </header>

    <main class="overflow-y-auto px-8 py-8">
      <div class="mx-auto grid max-w-screen-xl grid-cols-[260px_minmax(0,1fr)] gap-6">
        <!-- 좌측 사이드바: 프로필 + 세로 메뉴 -->
        <aside class="flex flex-col gap-4">
          <Card variant="surface" radius="lg" class="flex flex-col items-center gap-3 p-6 text-center">
            <UserAvatar :nickname="nickname" :avatar-url="avatarUrl" size="lg" />
            <p class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
              {{ nickname ?? '냠냠 회원' }}
            </p>
          </Card>

          <nav
            aria-label="마이 메뉴"
            class="flex flex-col gap-1 text-[length:var(--font-size-label)] font-semibold"
          >
            <span
              aria-current="page"
              class="rounded-[var(--radius-sm)] bg-[var(--color-brand-tint)] px-3 py-2 text-[color:var(--color-brand-deep)]"
            >
              통계
            </span>
            <span
              aria-disabled="true"
              class="rounded-[var(--radius-sm)] px-3 py-2 text-[color:var(--color-text-muted)]"
            >
              내 사진
            </span>
            <RouterLink
              to="/me/saved"
              class="rounded-[var(--radius-sm)] px-3 py-2 text-[color:var(--color-text-soft)] hover:bg-[var(--color-bg-muted)]"
            >
              저장
            </RouterLink>
            <span
              aria-disabled="true"
              class="rounded-[var(--radius-sm)] px-3 py-2 text-[color:var(--color-text-muted)]"
            >
              내 영상
            </span>
            <span
              aria-disabled="true"
              class="rounded-[var(--radius-sm)] px-3 py-2 text-[color:var(--color-text-muted)]"
            >
              스토리
            </span>
          </nav>
        </aside>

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
