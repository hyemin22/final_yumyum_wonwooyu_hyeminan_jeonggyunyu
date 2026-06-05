<script setup lang="ts">
/**
 * 홈 · 대시보드 (F5) — 프로토타입: AppF5 / WebF5
 * 라우트: /home
 *
 * 한 페이지에서 md 분기로 모바일/웹 두 레이아웃 모두 렌더. 데이터는 mock.
 */
import { useRouter } from 'vue-router'
import { Card, Fab, TabBar } from '@/design-system'

const router = useRouter()

const todayTotal = {
  kcal: 1220,
  goalKcal: 1800,
  macros: [
    { key: 'carb', label: '탄수', value: 142, goal: 220 },
    { key: 'protein', label: '단백', value: 64, goal: 110 },
    { key: 'fat', label: '지방', value: 42, goal: 60 },
  ],
}

const meals = [
  {
    time: '08:20',
    slot: '아침',
    name: '아보카도 토스트 & 라떼',
    kcal: 320,
    macros: { carb: 38, protein: 12, fat: 14 },
  },
  {
    time: '12:45',
    slot: '점심',
    name: '연어 포케 보울',
    kcal: 720,
    macros: { carb: 74, protein: 38, fat: 22 },
  },
]
const nowLabel = '15:30'
const dinnerSuggestion = {
  name: '닭가슴살 데리야끼 덮밥',
  meta: '4:32 · 480kcal · 단백 ↑',
}
const dinnerSuggestionWeb = [
  dinnerSuggestion,
  { name: '두부 스테이크', meta: '6:12 · 310kcal · 단백 ↑' },
]
const recent = [
  { kcal: 320, name: '아보카도 토스트', date: '5/14' },
  { kcal: 540, name: '연어 포케 보울', date: '5/14' },
  { kcal: 480, name: '닭가슴살 덮밥', date: '5/13' },
  { kcal: 310, name: '두부 스테이크', date: '5/13' },
  { kcal: 420, name: '에그 인 헬', date: '5/12' },
  { kcal: 610, name: '토마토 파스타', date: '5/12' },
]

function macroPct(v: number, g: number) {
  return Math.min(100, Math.round((v / g) * 100))
}
</script>

<template>
  <!-- ─────────────────────────── 모바일 ─────────────────────────── -->
  <div class="md:hidden flex min-h-dvh flex-col bg-[var(--color-bg)]">
    <main class="flex-1 overflow-y-auto px-5 pt-6 pb-28">
      <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
        5월 15일 목요일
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

      <ol class="mt-6 flex flex-col gap-4">
        <li v-for="meal in meals" :key="meal.time" class="flex gap-3">
          <div class="w-12 shrink-0 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
            {{ meal.time }}
          </div>
          <Card variant="surface" radius="md" interactive class="flex-1 p-3">
            <div class="flex items-baseline justify-between">
              <span class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">
                {{ meal.slot }}
                <span class="text-[color:var(--color-text-soft)]"> · {{ meal.kcal }}kcal</span>
              </span>
            </div>
            <p class="mt-1 text-[length:var(--font-size-body)] font-semibold text-[color:var(--color-text)]">
              {{ meal.name }}
            </p>
            <div class="mt-2 flex gap-3 text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
              <span>탄 {{ meal.macros.carb }}<span class="text-[color:var(--color-text-muted)]">g</span></span>
              <span>단 {{ meal.macros.protein }}<span class="text-[color:var(--color-text-muted)]">g</span></span>
              <span>지 {{ meal.macros.fat }}<span class="text-[color:var(--color-text-muted)]">g</span></span>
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
            <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
              단백질 18% 부족 — 저녁으로 채워볼까요?
            </p>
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
        <a class="text-[color:var(--color-text-soft)] hover:text-[color:var(--color-text)]">레시피</a>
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
    </header>

    <main class="overflow-y-auto px-8 py-8">
      <div class="mx-auto flex max-w-screen-xl flex-col gap-6">
        <section class="flex flex-col gap-1">
          <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
            5월 15일 목요일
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

            <Card variant="surface" radius="lg" class="flex flex-col gap-4 p-6">
              <header class="flex items-center justify-between">
                <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
                  이번 주 추이
                </p>
                <div class="flex gap-2 text-[length:var(--font-size-caption)] font-semibold">
                  <span class="rounded-full bg-[var(--color-brand-tint)] px-2 py-0.5 text-[color:var(--color-brand-deep)]">
                    칼로리 달성률
                  </span>
                  <span class="text-[color:var(--color-text-muted)]">영양 균형 점수</span>
                </div>
              </header>
              <div class="grid grid-cols-2 gap-3">
                <Card variant="muted" radius="md" class="flex flex-col gap-1 p-4">
                  <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
                    칼로리 달성률
                  </p>
                  <div class="flex items-baseline gap-2">
                    <span class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">79%</span>
                    <span class="text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-brand-deep)]">▲ 9%p</span>
                  </div>
                </Card>
                <Card variant="muted" radius="md" class="flex flex-col gap-1 p-4">
                  <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
                    영양 균형 점수
                  </p>
                  <div class="flex items-baseline gap-2">
                    <span class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">76점</span>
                    <span class="text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-brand-deep)]">▲ 6%p</span>
                  </div>
                </Card>
              </div>
              <div
                class="grid h-24 grid-cols-7 items-end gap-2 rounded-[var(--radius-md)] bg-[var(--color-bg-muted)] px-3 py-2 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
                aria-label="이번 주 일별 추이 차트(자리표시자)"
              >
                <div v-for="d in ['월','화','수','목','금','토','일']" :key="d" class="flex flex-col items-center gap-1">
                  <div class="w-full flex-1 rounded-[var(--radius-xs)] bg-[var(--color-brand-300)]" />
                  <span>{{ d }}</span>
                </div>
              </div>
              <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-brand-deep)]">
                지난주보다 꾸준히 좋아지고 있어요 👍
              </p>
            </Card>
          </div>

          <!-- 식사 타임라인 -->
          <Card variant="surface" radius="lg" class="flex flex-col gap-4 p-6">
            <header class="flex items-baseline justify-between">
              <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
                식사 타임라인
              </p>
              <span class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)]">
                2 / 3 끼
              </span>
            </header>

            <ol class="flex flex-col gap-4">
              <li v-for="meal in meals" :key="meal.time" class="flex gap-4">
                <div class="w-14 shrink-0 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
                  {{ meal.time }}
                </div>
                <Card variant="muted" radius="md" interactive class="flex-1 p-3">
                  <div class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-soft)]">
                    {{ meal.slot }}
                  </div>
                  <div class="mt-1 flex items-baseline justify-between">
                    <span class="text-[length:var(--font-size-body)] font-semibold text-[color:var(--color-text)]">
                      {{ meal.name }}
                    </span>
                    <span class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">
                      {{ meal.kcal }} kcal
                    </span>
                  </div>
                  <div class="mt-2 flex gap-3 text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
                    <span>탄 {{ meal.macros.carb }}<span class="text-[color:var(--color-text-muted)]">g</span></span>
                    <span>단 {{ meal.macros.protein }}<span class="text-[color:var(--color-text-muted)]">g</span></span>
                    <span>지 {{ meal.macros.fat }}<span class="text-[color:var(--color-text-muted)]">g</span></span>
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
                    <p class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-brand-deep)]">
                      ✦ AI 추천
                    </p>
                    <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
                      오늘 단백질이 18% 부족해요. 저녁엔 이런 메뉴가 채워줘요 👇
                    </p>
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

        <section class="flex flex-col gap-3">
          <header class="flex items-center justify-between">
            <p class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
              최근 기록 <span class="text-[color:var(--color-text-muted)]">지난 7일</span>
            </p>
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
