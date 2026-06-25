<script setup lang="ts">
/**
 * 영상/레시피 상세 (DetailV1 / WebV3) — 라우트: /recipes/:id
 *
 * 명세(main.md#detail): 영상 플레이어 + 탭 3종(레시피·따라 만들기·영양) + 저장 토글.
 * 탭은 동일 화면 내 서브 탭(flowchart) — 라우트가 아닌 로컬 상태(B2-3 가이드).
 * 챕터는 탭 첫 진입 시 lazy 로드. 챗봇 진입은 레시피 메타 영역 인라인 카드 → /recipes/:id/chat.
 */
import { ref, watch, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { Button, Card, Icon, BottomSheet } from '@/shared/design-system'
import { useAppHeader } from '@/shared/composables/useAppHeader'
import { isApiError } from '@/shared/services/http'
import { recipeService, type RecipeChapter, type RecipeDetail } from '../api'
import { extractYoutubeId, embedUrl } from '../youtube'
import DetailRecipeTab from './detail/DetailRecipeTab.vue'
import DetailChapterTab from './detail/DetailChapterTab.vue'
import DetailNutritionTab from './detail/DetailNutritionTab.vue'
import ChatAssistantAvatar from '@/features/chatbot/components/ChatAssistantAvatar.vue'

const props = defineProps<{ id: string }>()

const router = useRouter()
const appHeader = useAppHeader()

// 소유자 액션(✎수정·🗑삭제)을 셸 헤더(모바일) 우측 슬롯으로 teleport — MyProfileTabs ⚙ 와 동일 race-guard.
// 단독 mount(테스트·AppLayout 밖)·웹(슬롯 md:hidden)에서는 teleportTarget null/숨김 → 웹은 본문 인라인 행으로 대체.
const teleportReady = ref(false)
onMounted(async () => {
  await nextTick()
  teleportReady.value = true
})

const numericId = computed(() => (/^\d+$/.test(props.id) ? Number(props.id) : null))

const detail = ref<RecipeDetail | null>(null)
const loadState = ref<'loading' | 'ready' | 'notfound' | 'error'>('loading')

// /recipes/:id 는 같은 컴포넌트를 재사용한다 — param 변경 시 재마운트되지 않으므로
// 늦게 도착한 이전 id 응답이 새 id 상태를 덮지 않도록 seq 가드(useCursorList 패턴).
let seq = 0

async function load() {
  const mySeq = ++seq
  // 비숫자 id는 API 호출 없이 차단
  if (numericId.value === null) {
    loadState.value = 'notfound'
    return
  }
  loadState.value = 'loading'
  try {
    const d = await recipeService.getRecipeDetail(numericId.value)
    if (mySeq !== seq) return
    detail.value = d
    loadState.value = 'ready'
  } catch (e: unknown) {
    if (mySeq !== seq) return
    loadState.value = isApiError(e) && e.status === 404 ? 'notfound' : 'error'
  }
}

// 셸 헤더 동적 제목 = fetch된 레시피 제목. fetch 후(async) 세팅이라
// AppLayout 의 라우트 변경 reset 이후에 적용된다(동기 set 은 reset 에 덮일 수 있음).
watch(
  () => detail.value?.title,
  (t) => appHeader.setTitle(t ?? null),
)

// ── 플레이어 ──────────────────────────────────────────────────────────────────
const videoId = computed(() =>
  detail.value ? extractYoutubeId(detail.value.source_url) : null,
)
const startSec = ref(0)
const playerSrc = computed(() =>
  videoId.value ? embedUrl(videoId.value, startSec.value || undefined) : null,
)

// ── 제목 메타·영양 스탯 ────────────────────────────────────────────────────────
// 난이도별 레벨(도트 채움 수)과 색상 코드 — 초록(쉬움)·주황(보통)·빨강(어려움).
const DIFFICULTY: Record<string, { label: string; level: number; color: string }> = {
  easy:   { label: '쉬움',   level: 1, color: 'var(--color-brand)' },
  medium: { label: '보통',   level: 2, color: 'var(--color-accent)' },
  hard:   { label: '어려움', level: 3, color: 'var(--color-error)' },
}

const durationLabel = computed(() => {
  const s = detail.value?.duration_sec
  return s ? `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}` : null
})
// "내가 올린 영상 · 4:32" (소유자) / "{업로더} · 4:32" — 조회수는 BE 미보유라 생략(my.md#myVideoDetail).
const metaLine = computed(() => {
  if (!detail.value) return ''
  const who = detail.value.is_owner ? '내가 올린 영상' : (detail.value.uploader?.nickname ?? '')
  return [who, durationLabel.value].filter(Boolean).join(' · ')
})
// 난이도 — 앱은 숨김·웹 전용(app 캡처 3칩, web 캡처 +난이도). 스탯 스트립 안에 배치.
const difficulty = computed(() =>
  detail.value?.difficulty ? (DIFFICULTY[detail.value.difficulty] ?? null) : null,
)

// ── 탭 ───────────────────────────────────────────────────────────────────────
type DetailTab = 'recipe' | 'chapter' | 'nutrition'
const tab = ref<DetailTab>('recipe')

const TABS: { key: DetailTab; label: string }[] = [
  { key: 'recipe', label: '레시피' },
  { key: 'chapter', label: '따라 만들기' },
  { key: 'nutrition', label: '영양' },
]

const chapters = ref<RecipeChapter[] | null>(null)
const chaptersError = ref(false)

watch(tab, async (value) => {
  if (value !== 'chapter' || chapters.value !== null || numericId.value === null) return
  const reqId = numericId.value // fetch 중 param 변경 시 이전 id 챕터가 새 화면에 남지 않게 캡처
  chaptersError.value = false // 탭 재진입 재시도 — 이전 실패 상태가 성공 응답을 가리지 않게 초기화
  try {
    const items = (await recipeService.getChapters(reqId)).items
    if (reqId !== numericId.value) return
    chapters.value = items
  } catch {
    if (reqId !== numericId.value) return
    chaptersError.value = true
  }
})

// ── 저장 토글 ─────────────────────────────────────────────────────────────────
const saving = ref(false)

async function toggleSave() {
  if (!detail.value || saving.value || numericId.value === null) return
  const targetId = numericId.value // 응답 적용 전 같은 레시피인지 검증 — param 변경 race 차단
  saving.value = true
  try {
    const res = detail.value.is_saved
      ? await recipeService.deleteSave(targetId)
      : await recipeService.postSave(targetId)
    if (detail.value?.id !== targetId) return // 이동 후 늦게 도착한 응답이 새 레시피를 덮지 않게
    detail.value.is_saved = res.is_saved
    detail.value.save_count = res.save_count
  } catch {
    // 실패 시 기존 상태 유지 — 다음 클릭으로 재시도
  } finally {
    if (numericId.value === targetId) saving.value = false // 이동했으면 새 레시피 saving 을 건드리지 않음
  }
}

// ── 공유 ──────────────────────────────────────────────────────────────────────
// 네이티브 공유(Web Share API) → 미지원 시 URL 클립보드 복사 폴백.
const shareMessage = ref<string | null>(null)
let shareTimer: ReturnType<typeof setTimeout> | undefined

function flashShare(message: string) {
  shareMessage.value = message
  clearTimeout(shareTimer)
  shareTimer = setTimeout(() => (shareMessage.value = null), 2000)
}

async function shareRecipe() {
  if (!detail.value) return
  const url = window.location.href
  if (navigator.share) {
    try {
      await navigator.share({ title: detail.value.title, url })
      return
    } catch (e) {
      // 사용자 취소(AbortError)는 조용히 종료. 그 외 실패는 클립보드 폴백으로 내려감.
      if (e instanceof DOMException && e.name === 'AbortError') return
    }
  }
  try {
    await navigator.clipboard.writeText(url)
    flashShare('링크를 복사했어요')
  } catch {
    flashShare('링크를 복사하지 못했어요')
  }
}

onUnmounted(() => clearTimeout(shareTimer))

// ── 소유자 액션(내 영상 상세, my.md#myVideoDetail) ───────────────────────────────
// is_owner 인 레시피에서만 노출. 수정(✎)은 영상 수정 허브(#23)로 이동(/me/videos/:id/edit).
// 삭제(🗑)는 DELETE /recipes/{id}(BE 실재) → 확인 시트 → 성공 시 router.back()(목록 복귀 시 재마운트 재조회).
const confirmingDelete = ref(false)
const deleting = ref(false)
const deleteError = ref<string | null>(null)

async function confirmDelete() {
  if (numericId.value === null || deleting.value) return
  const targetId = numericId.value // 삭제 중 param 전환 시 늦은 완료가 새 레시피를 오염시키지 않게 캡처(load·toggleSave 가드와 동일)
  deleting.value = true
  deleteError.value = null
  try {
    await recipeService.deleteRecipe(targetId)
    if (numericId.value !== targetId) return // 이동한 뒤면 새 화면에서 내비/상태 변경 금지
    // 딥링크 직접 진입처럼 앱 내부 back 히스토리가 없으면 router.back() 이 no-op 이 되어
    // 삭제된 상세가 화면에 남는다 → back 엔트리가 있을 때만 back, 없으면 내 영상 목록으로 안전 이동.
    if (window.history.state?.back != null) router.back()
    else router.replace('/me/recipes')
  } catch {
    if (numericId.value !== targetId) return
    deleteError.value = '삭제에 실패했어요. 잠시 후 다시 시도해주세요.'
  } finally {
    if (numericId.value === targetId) deleting.value = false // 이동했으면 새 레시피 deleting 을 건드리지 않음
  }
}

// raw param(props.id) 변경마다 per-recipe 상태를 초기화 후 재로드. immediate 로 초기 진입(onMounted 대체)도 커버.
// numericId 가 아닌 raw param 을 감시 — '9'→'09' 처럼 숫자는 같아도 라우트가 바뀌면
// AppLayout 이 헤더를 reset 하므로(fullPath 감시), 재로드로 title 을 다시 세팅해야 한다.
// 모든 reset 대상 ref·함수가 선언된 이후에 등록해야 immediate 콜백이 TDZ 에 걸리지 않는다.
watch(
  () => props.id,
  () => {
    detail.value = null
    loadState.value = 'loading'
    chapters.value = null
    chaptersError.value = false
    tab.value = 'recipe'
    startSec.value = 0
    saving.value = false // 이전 레시피 저장 요청이 새 레시피 버튼을 막지 않게 초기화
    confirmingDelete.value = false // 레시피 전환 시 이전 삭제 확인 시트가 남지 않게 초기화
    deleting.value = false
    deleteError.value = null
    shareMessage.value = null
    load()
  },
  { immediate: true },
)
</script>

<template>
  <main
    aria-live="polite"
    class="w-full bg-[var(--color-bg)] pb-[calc(7rem+env(safe-area-inset-bottom))] md:mx-auto md:max-w-screen-md md:pb-24 lg:max-w-screen-xl"
  >
      <div v-if="loadState === 'loading'" class="mt-16 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
        불러오는 중…
      </div>

      <div v-else-if="loadState === 'notfound'" class="mt-16 flex flex-col items-center gap-3">
        <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
          레시피를 찾을 수 없어요.
        </p>
        <Button variant="secondary" size="sm" @click="router.push('/feed')">피드로 돌아가기</Button>
      </div>

      <div v-else-if="loadState === 'error'" class="mt-16 flex flex-col items-center gap-3">
        <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
          레시피를 불러오지 못했습니다.
        </p>
        <Button variant="secondary" size="sm" @click="load()">다시 시도</Button>
      </div>

      <template v-else-if="detail">
        <!-- 소유자 액션을 셸 헤더(모바일) 우측 슬롯으로 teleport. 웹은 본문 우상단 인라인 행(아래). -->
        <Teleport
          v-if="teleportReady && detail.is_owner"
          :to="appHeader.teleportTarget"
          :disabled="!appHeader.teleportTarget"
        >
          <div class="flex items-center gap-3 text-[length:var(--font-size-label)] font-semibold">
            <button
              type="button"
              class="text-[color:var(--color-text)]"
              @click="router.push(`/me/videos/${id}/edit`)"
            >
              ✎ 수정
            </button>
            <button
              type="button"
              :disabled="deleting"
              class="text-red-500 disabled:opacity-50"
              @click="confirmingDelete = true"
            >
              🗑 삭제
            </button>
          </div>
        </Teleport>

        <!-- 웹 2-col: lg+ 에서 좌(영상·메타) / 우(탭·내용) 분리. 모바일은 단일 컬럼 스택 유지. -->
        <div class="lg:grid lg:grid-cols-[minmax(0,1.5fr)_minmax(0,1fr)] lg:gap-6 lg:px-8 lg:pt-4">
          <!-- 좌 컬럼: 영상 플레이어 + 메타/액션 -->
          <div>
        <!-- 플레이어: 챕터 클릭 시 start 파라미터로 src 교체(해당 시점부터 재생) -->
        <div class="aspect-video w-full bg-black">
          <iframe
            v-if="playerSrc"
            :src="playerSrc"
            :title="detail.title"
            class="size-full"
            allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
            allowfullscreen
          />
          <!-- 임베드 불가(비-YouTube·ID 추출 실패) 시 원본으로 나가는 escape hatch. -->
          <a
            v-else-if="detail.source_url"
            :href="detail.source_url"
            target="_blank"
            rel="noopener noreferrer"
            class="relative grid size-full place-items-center"
          >
            <img
              v-if="detail.thumbnail_url"
              :src="detail.thumbnail_url"
              :alt="detail.title"
              class="absolute inset-0 size-full object-cover"
            />
            <span
              class="relative rounded-full bg-[var(--color-bg-overlay)] px-4 py-2 text-[length:var(--font-size-label)] font-bold text-white"
            >
              ▶ 원본 영상 보기
            </span>
          </a>
        </div>

        <section class="flex flex-col gap-3 px-5 pt-4 lg:px-0">
          <!-- 소유자 액션(웹 전용 본문 인라인). 모바일은 위 Teleport 로 헤더에 노출. -->
          <div v-if="detail.is_owner" class="hidden justify-end gap-2 md:flex">
            <button
              type="button"
              class="rounded-full border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-3 py-1 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text)] hover:bg-[var(--color-bg-muted)]"
              @click="router.push(`/me/videos/${id}/edit`)"
            >
              ✎ 수정
            </button>
            <button
              type="button"
              :disabled="deleting"
              class="rounded-full border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-3 py-1 text-[length:var(--font-size-label)] font-semibold text-red-500 disabled:opacity-50"
              @click="confirmingDelete = true"
            >
              🗑 삭제
            </button>
          </div>

          <!-- 제목 -->
          <h1 class="text-[length:var(--font-size-h2)] font-extrabold text-[color:var(--color-text)]">
            {{ detail.title }}
          </h1>

          <p
            v-if="metaLine"
            class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]"
          >
            {{ metaLine }}
          </p>

          <!-- 영양·시간 스탯 스트립: 아이콘+색상 코드로 칼로리(주황)·단백질(중립)·시간(중립)·난이도(색 도트) 구분 -->
          <div
            v-if="detail.nutrition.kcal != null || detail.nutrition.protein_g != null || detail.cook_minutes != null || difficulty"
            class="flex flex-wrap items-center gap-x-4 gap-y-1"
          >
            <!-- 칼로리: 주황 fire 아이콘 -->
            <span
              v-if="detail.nutrition.kcal != null"
              class="inline-flex items-center gap-1 text-[length:var(--font-size-caption)]"
            >
              <Icon name="fire-fill" class="shrink-0 text-[color:var(--color-accent)]" aria-hidden="true" />
              <strong class="font-bold text-[color:var(--color-accent)]">{{ detail.nutrition.kcal }}</strong>
              <span class="text-[color:var(--color-text-muted)]">kcal</span>
            </span>
            <!-- 단백질: 라벨형 중립 -->
            <span
              v-if="detail.nutrition.protein_g != null"
              class="inline-flex items-center gap-0.5 text-[length:var(--font-size-caption)]"
            >
              <span class="text-[color:var(--color-text-muted)]">단백질</span>
              <strong class="font-bold text-[color:var(--color-text)]">{{ detail.nutrition.protein_g }}g</strong>
            </span>
            <!-- 조리시간: 시계 아이콘 중립 -->
            <span
              v-if="detail.cook_minutes != null"
              class="inline-flex items-center gap-1 text-[length:var(--font-size-caption)]"
            >
              <Icon name="clock" class="shrink-0 text-[color:var(--color-text-muted)]" aria-hidden="true" />
              <strong class="font-bold text-[color:var(--color-text-soft)]">{{ detail.cook_minutes }}</strong>
              <span class="text-[color:var(--color-text-muted)]">분</span>
            </span>
            <!-- 난이도: 3-도트 레벨 인디케이터, 웹 전용(app 캡처 parity 유지). 도트 수+색+텍스트 3중 인코딩. -->
            <span
              v-if="difficulty"
              class="hidden items-center gap-1.5 text-[length:var(--font-size-caption)] md:inline-flex"
            >
              <span aria-hidden="true" class="flex items-center gap-0.5">
                <span
                  v-for="i in 3"
                  :key="i"
                  class="size-1.5 rounded-full"
                  :style="{ backgroundColor: i <= difficulty.level ? difficulty.color : 'var(--color-bg-muted)' }"
                />
              </span>
              <span class="font-semibold" :style="{ color: difficulty.color }">{{ difficulty.label }}</span>
            </span>
          </div>

          <!-- 해시태그: 주관 라벨, # pill 초록으로 스탯 스트립과 시각 언어 구분 -->
          <div v-if="detail.tags.length" class="flex flex-wrap gap-1.5">
            <span
              v-for="tag in detail.tags"
              :key="tag"
              class="inline-flex items-center rounded-full bg-[var(--color-brand-tint)] px-2 py-0.5 text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-brand-deep)]"
            >
              <span class="mr-0.5 font-bold text-[color:var(--color-brand)]">#</span>{{ tag }}
            </span>
          </div>

          <!-- 저장·공유 — 저장 수를 버튼 행에 인접 표시(C2). 저장 상태별 색 구분. -->
          <div class="flex items-center gap-2">
            <Button
              :variant="detail.is_saved ? 'secondary' : 'accent'"
              size="lg"
              class="flex-1"
              :class="detail.is_saved ? 'border-[var(--color-brand-deep)] text-[color:var(--color-brand-deep)]' : ''"
              :aria-pressed="detail.is_saved"
              :loading="saving"
              @click="toggleSave"
            >
              <template #icon-leading>
                <span aria-hidden="true">{{ detail.is_saved ? '🔖' : '🍴' }}</span>
              </template>
              {{ detail.is_saved ? '저장됨' : '레시피 저장' }}
            </Button>
            <!-- 저장 수: 버튼 바로 옆 pill -->
            <span
              class="inline-flex shrink-0 items-center gap-1 rounded-full bg-[var(--color-bg-muted)] px-2.5 py-1 text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-text-soft)]"
            >
              🔖 {{ detail.save_count }}
            </span>
            <Button variant="secondary" size="lg" @click="shareRecipe">
              <template #icon-leading><span aria-hidden="true">↗</span></template>
              공유
            </Button>
          </div>
          <p
            v-if="shareMessage"
            aria-live="polite"
            class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
          >
            {{ shareMessage }}
          </p>

          <!-- 츄츄츄 진입 카드 — 레시피 맥락 안 인라인 배치, 이 레시피와 연결된 질문 유도 -->
          <Card
            as="button"
            variant="brand-tint"
            :interactive="true"
            class="flex w-full items-center gap-3 px-4 py-3 text-left"
            aria-label="츄츄츄에게 이 레시피 질문하기"
            @click="router.push({ name: 'recipe-chat', params: { id } })"
          >
            <ChatAssistantAvatar size="sm" />
            <div class="min-w-0 flex-1">
              <p class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-brand-deep)]">
                츄츄츄 요리 선생님
              </p>
              <p class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
                이 레시피, 뭐든 물어보세요
              </p>
            </div>
            <span aria-hidden="true" class="shrink-0 text-[length:var(--font-size-h2)] text-[color:var(--color-brand)]">›</span>
          </Card>
        </section>
          </div><!-- /좌 컬럼 -->

          <!-- 우 컬럼: 탭 + 내용 -->
          <div class="mt-4 lg:mt-0">
        <div
          role="tablist"
          aria-label="상세 탭"
          class="flex border-b border-[var(--color-border)] px-5 lg:px-0"
        >
          <button
            v-for="t in TABS"
            :key="t.key"
            type="button"
            role="tab"
            :aria-selected="tab === t.key"
            :class="[
              'flex-1 border-b-2 px-2 py-2.5 text-[length:var(--font-size-label)] font-bold transition-colors',
              tab === t.key
                ? 'border-[var(--color-brand)] text-[color:var(--color-brand-deep)]'
                : 'border-transparent text-[color:var(--color-text-muted)]',
            ]"
            @click="tab = t.key"
          >
            {{ t.label }}
          </button>
        </div>

        <div class="px-5 pt-4 lg:px-0">
          <Transition
            mode="out-in"
            enter-active-class="transition duration-[var(--duration-fast)] ease-[var(--ease-standard)] motion-reduce:transition-none"
            enter-from-class="opacity-0 translate-y-1 motion-reduce:opacity-100 motion-reduce:translate-y-0"
            leave-active-class="transition duration-[var(--duration-fast)] ease-[var(--ease-standard)] motion-reduce:transition-none"
            leave-to-class="opacity-0 motion-reduce:opacity-100"
          >
            <DetailRecipeTab v-if="tab === 'recipe'" :key="tab" :detail="detail" />
            <DetailChapterTab
              v-else-if="tab === 'chapter'"
              :key="tab"
              :chapters="chapters"
              :error="chaptersError"
              :current-start-sec="startSec"
              @seek="(sec) => (startSec = sec)"
            />
            <DetailNutritionTab v-else :key="tab" :nutrition="detail.nutrition" />
          </Transition>
        </div>
          </div><!-- /우 컬럼 -->
        </div><!-- /2-col grid -->

        <!-- 삭제 확인 시트(소유자 액션). 되돌릴 수 없는 작업이라 한 번 더 확인. -->
        <BottomSheet
          :open="confirmingDelete"
          title="영상 삭제"
          size="sm"
          @close="confirmingDelete = false"
        >
          <div class="flex flex-col gap-4">
            <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
              이 영상을 삭제하면 되돌릴 수 없어요. 정말 삭제할까요?
            </p>
            <p
              v-if="deleteError"
              aria-live="polite"
              class="text-[length:var(--font-size-label)] text-red-500"
            >
              {{ deleteError }}
            </p>
            <div class="flex gap-2">
              <Button
                variant="secondary"
                class="flex-1"
                :disabled="deleting"
                @click="confirmingDelete = false"
              >
                취소
              </Button>
              <Button variant="primary" class="flex-1" :loading="deleting" @click="confirmDelete">
                삭제
              </Button>
            </div>
          </div>
        </BottomSheet>
      </template>
  </main>
</template>
