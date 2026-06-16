<script setup lang="ts">
/**
 * 홈 · 대시보드 (F5) — 프로토타입: AppF5 / WebF5
 * 라우트: /home
 *
 * 한 페이지에서 md 분기로 모바일/웹 두 레이아웃 모두 렌더.
 * 데이터는 useHome (실 API: GET /meals?date=오늘 + GET /me).
 * 준비중 영역(주간 추세·저녁 추천·최근 7일)은 mock 초기값 유지 + 배지 표시.
 */
import { storeToRefs } from 'pinia'
import { useRouter } from 'vue-router'
import { Card, Fab, TabBar } from '@/shared/design-system'
import { useHome } from '@/features/home/composables/useHome'
import { useMeStore } from '@/features/me/store'
import UserAvatar from '@/features/me/components/UserAvatar.vue'

const router = useRouter()

// 웹 헤더 우측 아바타 — 프로필(/me) 진입점. 가드가 수화한 store ref만 읽음(추가 fetch 없음).
const { nickname, avatarUrl } = storeToRefs(useMeStore())

const {
  headerLabel,
  nowLabel,
  todayTotal,
  meals,
  recent,
  dinnerSuggestion,
  dinnerSuggestionWeb,
  isLoading,
  error,
} = useHome()

function macroPct(v: number, g: number) {
  if (g <= 0) return 0
  return Math.min(100, Math.round((v / g) * 100))
}
</script>

<template>
  <!-- ─────────────────────────── 모바일 ─────────────────────────── -->
  <div class="md:hidden flex min-h-dvh flex-col bg-[var(--color-bg)]">
    <main class="flex-1 overflow-y-auto px-5 pt-6 pb-28">
      <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
        {{ headerLabel }}
      </p>
      <h1 class="mt-1 text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
        오늘의 식사 타임라인
      </h1>

      <Card variant="surface" radius="lg" class="mt-5 flex flex-col gap-4 p-5">
        <div class="flex items-center justify-between">
          <div
            aria-hidden="true"
            class="grid size-16 place-items-center rounded-full bg-[var(--color-brand-tint)] text-[length:var(--font-size-label)] font-bold text-[color:var(--color-brand-deep)]"
          >
            오늘
          </div>
          <div class="text-right">
            <div class="text-[length:var(--font-size-display)] font-extrabold leading-none text-[color:var(--color-text)]">
              {{ todayTotal.kcal.toLocaleString() }}
            </div>
            <div class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
              / {{ todayTotal.goalKcal.toLocaleString() }} kcal
            </div>
          </div>
        </div>

        <ul class="flex flex-col gap-3">
          <li v-for="m in todayTotal.macros" :key="m.key" class="flex flex-col gap-1">
            <div class="flex justify-between text-[length:var(--font-size-label)] font-semibold">
              <span class="text-[color:var(--color-text-soft)]">{{ m.label }}</span>
              <span class="text-[color:var(--color-text)]">{{ m.value }}/{{ m.goal }}</span>
            </div>
            <div class="h-1.5 overflow-hidden rounded-full bg-[var(--color-bg-muted)]">
              <div
                class="h-full rounded-full bg-[var(--color-brand)]"
                :style="{ width: macroPct(m.value, m.goal) + '%' }"
              />
            </div>
          </li>
        </ul>
      </Card>

      <!-- 끼니 타임라인: 로딩·에러·빈 상태 분기 -->
      <div v-if="isLoading" class="mt-6 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
        불러오는 중...
      </div>

      <div v-else-if="error" class="mt-6 flex flex-col gap-2">
        <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
          끼니 정보를 불러오지 못했습니다.
        </p>
      </div>

      <div v-else-if="!meals.length" class="mt-6 flex flex-col gap-2">
        <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
          오늘 기록된 끼니가 없어요.
        </p>
        <RouterLink
          to="/capture"
          class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-accent-hover)] underline"
        >
          첫 끼니 기록하기 →
        </RouterLink>
      </div>

      <ol v-else class="mt-6 flex flex-col gap-4">
        <li v-for="meal in meals" :key="meal.id" class="flex gap-3">
          <div class="w-12 shrink-0 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
            {{ meal.eatenAtHHMM }}
          </div>
          <Card
            variant="surface"
            radius="md"
            interactive
            class="flex-1 p-3"
            @click="router.push('/meals/' + meal.id)"
          >
            <div class="flex items-start gap-3">
              <img
                v-if="meal.photoUrl"
                :src="meal.photoUrl"
                :alt="meal.slotLabelKo"
                class="size-12 shrink-0 rounded-[var(--radius-sm)] object-cover"
              />
              <div class="flex-1">
                <div class="flex items-baseline justify-between">
                  <span class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">
                    {{ meal.slotLabelKo }}
                    <span class="text-[color:var(--color-text-soft)]"> · {{ meal.nutrition.kcal ?? 0 }}kcal</span>
                  </span>
                </div>
                <div class="mt-1 flex gap-3 text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
                  <span>탄 {{ meal.nutrition.carbG ?? 0 }}<span class="text-[color:var(--color-text-muted)]">g</span></span>
                  <span>단 {{ meal.nutrition.proteinG ?? 0 }}<span class="text-[color:var(--color-text-muted)]">g</span></span>
                  <span>지 {{ meal.nutrition.fatG ?? 0 }}<span class="text-[color:var(--color-text-muted)]">g</span></span>
                </div>
              </div>
            </div>
          </Card>
        </li>

        <li class="flex gap-3">
          <div class="w-12 shrink-0 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-accent-hover)]">
            {{ nowLabel }}
          </div>
          <div class="flex-1 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-accent-hover)]">
            지금
          </div>
        </li>

        <li>
          <Card variant="accent-tint" radius="lg" class="flex flex-col gap-3 p-4">
            <div class="flex items-center justify-between">
              <span class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">
                저녁 · 미기록
              </span>
              <button
                type="button"
                class="rounded-full bg-[var(--color-accent)] px-3 py-1 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-on-accent)]"
                @click="router.push('/capture')"
              >
                ＋ 기록
              </button>
            </div>
            <div class="flex items-center gap-2">
              <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
                AI 추천 저녁 메뉴
              </p>
              <span class="rounded-full bg-[var(--color-bg-muted)] px-2 py-0.5 text-xs font-semibold text-[color:var(--color-text-muted)]">
                준비중
              </span>
            </div>
            <Card variant="surface" radius="md" interactive class="flex items-center gap-3 p-3">
              <div class="flex-1">
                <p class="text-[length:var(--font-size-body)] font-semibold text-[color:var(--color-text)]">
                  {{ dinnerSuggestion.name }}
                </p>
                <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
                  {{ dinnerSuggestion.meta }}
                </p>
              </div>
              <span aria-hidden="true" class="text-[color:var(--color-brand-deep)]">▶</span>
            </Card>
          </Card>
        </li>
      </ol>
    </main>

    <TabBar active="home">
      <template #fab>
        <Fab variant="accent" size="lg" :ariaLabel="'끼니 기록'" @click="router.push('/capture')" />
      </template>
    </TabBar>
  </div>

  <!-- ─────────────────────────── 웹 ─────────────────────────── -->
  <div class="hidden md:grid min-h-dvh grid-rows-[64px_1fr] bg-[var(--color-bg)]">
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
        <RouterLink to="/home" class="text-[color:var(--color-brand-deep)]">홈</RouterLink>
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

      <!-- 우측 끝 프로필 아바타 → 마이 허브(/me) 진입점 (프로토타입 WebV4 공통 헤더) -->
      <RouterLink
        to="/me"
        aria-label="마이"
        class="shrink-0 rounded-full transition-shadow hover:ring-2 hover:ring-[var(--color-border)]"
      >
        <UserAvatar :nickname="nickname" :avatar-url="avatarUrl" size="sm" />
      </RouterLink>
    </header>

    <main class="overflow-y-auto px-8 py-8">
      <div class="mx-auto flex max-w-screen-xl flex-col gap-6">
        <section class="flex flex-col gap-1">
          <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
            {{ headerLabel }}
          </p>
          <h1 class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">
            오늘의 기록
          </h1>
        </section>

        <section class="grid grid-cols-[minmax(0,1fr)_minmax(0,1.2fr)] gap-6">
          <!-- 오늘 합계 + 추세 -->
          <div class="flex flex-col gap-5">
            <Card variant="surface" radius="lg" class="flex flex-col gap-4 p-6">
              <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
                오늘 합계
              </p>
              <div class="flex items-end gap-4">
                <div
                  aria-hidden="true"
                  class="grid size-20 place-items-center rounded-full bg-[var(--color-brand-tint)] text-[length:var(--font-size-label)] font-bold text-[color:var(--color-brand-deep)]"
                >
                  오늘
                </div>
                <div>
                  <div class="text-[length:var(--font-size-display)] font-extrabold leading-none text-[color:var(--color-text)]">
                    {{ todayTotal.kcal.toLocaleString() }}
                  </div>
                  <div class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
                    / {{ todayTotal.goalKcal.toLocaleString() }} kcal
                  </div>
                </div>
              </div>
              <ul class="flex flex-col gap-3">
                <li v-for="m in todayTotal.macros" :key="m.key" class="flex flex-col gap-1">
                  <div class="flex justify-between text-[length:var(--font-size-label)] font-semibold">
                    <span class="text-[color:var(--color-text-soft)]">{{ m.label }}</span>
                    <span class="text-[color:var(--color-text)]">{{ m.value }}/{{ m.goal }}</span>
                  </div>
                  <div class="h-1.5 overflow-hidden rounded-full bg-[var(--color-bg-muted)]">
                    <div
                      class="h-full rounded-full bg-[var(--color-brand)]"
                      :style="{ width: macroPct(m.value, m.goal) + '%' }"
                    />
                  </div>
                </li>
              </ul>
            </Card>

            <!-- 주간 추세 — 준비중 -->
            <Card variant="surface" radius="lg" class="flex flex-col gap-4 p-6">
              <header class="flex items-center justify-between">
                <div class="flex items-center gap-2">
                  <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
                    이번 주 추이
                  </p>
                  <span class="rounded-full bg-[var(--color-bg-muted)] px-2 py-0.5 text-xs font-semibold text-[color:var(--color-text-muted)]">
                    준비중
                  </span>
                </div>
              </header>
              <div
                class="grid h-24 grid-cols-7 items-end gap-2 rounded-[var(--radius-md)] bg-[var(--color-bg-muted)] px-3 py-2 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
                aria-label="이번 주 일별 추이 차트(자리표시자)"
              >
                <div v-for="d in ['월','화','수','목','금','토','일']" :key="d" class="flex flex-col items-center gap-1">
                  <div class="w-full flex-1 rounded-[var(--radius-xs)] bg-f5-brand-soft" />
                  <span>{{ d }}</span>
                </div>
              </div>
            </Card>
          </div>

          <!-- 식사 타임라인 -->
          <Card variant="surface" radius="lg" class="flex flex-col gap-4 p-6">
            <header class="flex items-baseline justify-between">
              <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
                식사 타임라인
              </p>
              <span class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)]">
                {{ meals.length }} / 3 끼
              </span>
            </header>

            <!-- 로딩 -->
            <div v-if="isLoading" class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
              불러오는 중...
            </div>

            <!-- 에러 -->
            <div v-else-if="error" class="flex flex-col gap-2">
              <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
                끼니 정보를 불러오지 못했습니다.
              </p>
            </div>

            <!-- 빈 상태 -->
            <div v-else-if="!meals.length" class="flex flex-col gap-2">
              <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
                오늘 기록된 끼니가 없어요.
              </p>
              <RouterLink
                to="/capture"
                class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-accent-hover)] underline"
              >
                첫 끼니 기록하기 →
              </RouterLink>
            </div>

            <!-- 정상 -->
            <ol v-else class="flex flex-col gap-4">
              <li v-for="meal in meals" :key="meal.id" class="flex gap-4">
                <div class="w-14 shrink-0 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
                  {{ meal.eatenAtHHMM }}
                </div>
                <Card
                  variant="muted"
                  radius="md"
                  interactive
                  class="flex-1 p-3"
                  @click="router.push('/meals/' + meal.id)"
                >
                  <div class="flex items-start gap-3">
                    <img
                      v-if="meal.photoUrl"
                      :src="meal.photoUrl"
                      :alt="meal.slotLabelKo"
                      class="size-12 shrink-0 rounded-[var(--radius-sm)] object-cover"
                    />
                    <div class="flex-1">
                      <div class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-soft)]">
                        {{ meal.slotLabelKo }}
                      </div>
                      <div class="mt-1 flex items-baseline justify-between">
                        <span class="text-[length:var(--font-size-body)] font-semibold text-[color:var(--color-text)]">
                          {{ meal.nutrition.kcal ?? 0 }} kcal
                        </span>
                      </div>
                      <div class="mt-1 flex gap-3 text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
                        <span>탄 {{ meal.nutrition.carbG ?? 0 }}<span class="text-[color:var(--color-text-muted)]">g</span></span>
                        <span>단 {{ meal.nutrition.proteinG ?? 0 }}<span class="text-[color:var(--color-text-muted)]">g</span></span>
                        <span>지 {{ meal.nutrition.fatG ?? 0 }}<span class="text-[color:var(--color-text-muted)]">g</span></span>
                      </div>
                    </div>
                  </div>
                </Card>
              </li>
              <li class="flex gap-4">
                <div class="w-14 shrink-0 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-accent-hover)]">
                  {{ nowLabel }}
                </div>
                <div class="flex-1 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-accent-hover)]">
                  지금
                </div>
              </li>

              <li>
                <Card variant="accent-tint" radius="md" class="flex flex-col gap-3 p-4">
                  <div class="flex items-center justify-between">
                    <span class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">
                      저녁 · 미기록
                    </span>
                    <button
                      type="button"
                      class="rounded-full bg-[var(--color-accent)] px-3 py-1 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-on-accent)]"
                      @click="router.push('/capture')"
                    >
                      ＋ 기록하기
                    </button>
                  </div>
                  <div class="flex flex-col gap-2">
                    <div class="flex items-center gap-2">
                      <p class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-brand-deep)]">
                        ✦ AI 추천
                      </p>
                      <span class="rounded-full bg-[var(--color-bg-muted)] px-2 py-0.5 text-xs font-semibold text-[color:var(--color-text-muted)]">
                        준비중
                      </span>
                    </div>
                    <div class="grid grid-cols-2 gap-2">
                      <Card
                        v-for="(s, i) in dinnerSuggestionWeb"
                        :key="i"
                        variant="surface"
                        radius="md"
                        interactive
                        class="p-3"
                      >
                        <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)]">
                          {{ s.name }}
                        </p>
                        <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
                          {{ s.meta }}
                        </p>
                      </Card>
                    </div>
                  </div>
                </Card>
              </li>
            </ol>
          </Card>
        </section>

        <!-- 최근 7일 기록 — 준비중 -->
        <section class="flex flex-col gap-3">
          <header class="flex items-center justify-between">
            <div class="flex items-center gap-2">
              <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
                최근 기록 <span class="text-[color:var(--color-text-muted)]">지난 7일</span>
              </p>
              <span class="rounded-full bg-[var(--color-bg-muted)] px-2 py-0.5 text-xs font-semibold text-[color:var(--color-text-muted)]">
                준비중
              </span>
            </div>
            <button
              type="button"
              class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-brand-deep)] hover:underline"
            >
              전체 기록 →
            </button>
          </header>
          <div class="grid grid-cols-6 gap-3">
            <Card v-for="r in recent" :key="r.name" variant="surface" radius="md" interactive class="flex flex-col gap-1 p-3">
              <span class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-brand-deep)]">
                {{ r.kcal }}
              </span>
              <span class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)]">
                {{ r.name }}
              </span>
              <span class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">{{ r.date }}</span>
            </Card>
          </div>
        </section>
      </div>
    </main>
  </div>
</template>
