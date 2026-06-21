<script setup lang="ts">
/**
 * 영상/레시피 상세 (DetailV1 / WebV3) — 라우트: /recipes/:id
 *
 * 명세(main.md#detail): 영상 플레이어 + 탭 3종(레시피·따라 만들기·영양) + 저장 토글.
 * 탭은 동일 화면 내 서브 탭(flowchart) — 라우트가 아닌 로컬 상태(B2-3 가이드).
 * 챕터는 탭 첫 진입 시 lazy 로드. 챗봇 진입은 우하단 FAB → /recipes/:id/chat.
 */
import { ref, watch, computed } from 'vue'
import { useRouter } from 'vue-router'
import { Button, Fab, BottomSheet } from '@/shared/design-system'
import { useAppHeader } from '@/shared/composables/useAppHeader'
import { isApiError } from '@/shared/services/http'
import { recipeService, type RecipeChapter, type RecipeDetail } from '../api'
import { extractYoutubeId, embedUrl } from '../youtube'
import DetailRecipeTab from './detail/DetailRecipeTab.vue'
import DetailChapterTab from './detail/DetailChapterTab.vue'
import DetailNutritionTab from './detail/DetailNutritionTab.vue'

const props = defineProps<{ id: string }>()

const router = useRouter()
const appHeader = useAppHeader()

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

// ── 소유자 액션(내 영상 상세, my.md#myVideoDetail) ───────────────────────────────
// is_owner 인 레시피에서만 노출. 수정(✎)은 importVideo3 편집 허브(#23) 미구현이라 준비중 placeholder.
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
    load()
  },
  { immediate: true },
)
</script>

<template>
  <main
    aria-live="polite"
    class="w-full bg-[var(--color-bg)] pb-[calc(7rem+env(safe-area-inset-bottom))] md:mx-auto md:max-w-screen-md md:pb-24"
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
          <img
            v-else-if="detail.thumbnail_url"
            :src="detail.thumbnail_url"
            :alt="detail.title"
            class="size-full object-cover"
          />
        </div>

        <section class="flex flex-col gap-3 px-5 pt-4">
          <h1 class="text-[length:var(--font-size-h2)] font-extrabold text-[color:var(--color-text)]">
            {{ detail.title }}
          </h1>

          <div class="flex flex-wrap items-center gap-2">
            <button
              type="button"
              :aria-pressed="detail.is_saved"
              :disabled="saving"
              :class="[
                'flex items-center gap-1 rounded-full border px-3 py-1 text-[length:var(--font-size-label)] font-bold transition-colors disabled:opacity-50',
                detail.is_saved
                  ? 'border-[var(--color-accent)] bg-[var(--color-accent-tint)] text-[color:var(--color-accent-hover)]'
                  : 'border-[var(--color-border)] bg-[var(--color-bg-surface)] text-[color:var(--color-text-soft)]',
              ]"
              @click="toggleSave"
            >
              <span aria-hidden="true">{{ detail.is_saved ? '♥' : '♡' }}</span>
              저장 {{ detail.save_count }}
            </button>

            <a
              :href="detail.source_url"
              target="_blank"
              rel="noopener noreferrer"
              class="rounded-full border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-3 py-1 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]"
            >
              YouTube에서 보기 ↗
            </a>
          </div>

          <div v-if="detail.tags.length" class="flex flex-wrap gap-1">
            <span
              v-for="tag in detail.tags"
              :key="tag"
              class="rounded-full bg-[var(--color-brand-tint)] px-2 py-0.5 text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-brand-deep)]"
            >
              #{{ tag }}
            </span>
          </div>

          <!-- 소유자 전용 액션(내 영상 상세) — 수정(준비중, #23)·삭제. is_owner 일 때만 노출. -->
          <div v-if="detail.is_owner" class="flex flex-wrap items-center gap-2">
            <button
              type="button"
              disabled
              aria-disabled="true"
              title="준비중"
              class="flex items-center gap-1 rounded-full border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-3 py-1 text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-muted)] opacity-60"
            >
              ✎ 수정 (준비중)
            </button>
            <button
              type="button"
              :disabled="deleting"
              class="flex items-center gap-1 rounded-full border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-3 py-1 text-[length:var(--font-size-label)] font-semibold text-red-500 disabled:opacity-50"
              @click="confirmingDelete = true"
            >
              🗑 삭제
            </button>
          </div>
        </section>

        <div
          role="tablist"
          aria-label="상세 탭"
          class="mt-4 flex border-b border-[var(--color-border)] px-5"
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

        <div class="px-5 pt-4">
          <DetailRecipeTab v-if="tab === 'recipe'" :detail="detail" />
          <DetailChapterTab
            v-else-if="tab === 'chapter'"
            :chapters="chapters"
            :error="chaptersError"
            @seek="(sec) => (startSec = sec)"
          />
          <DetailNutritionTab v-else :nutrition="detail.nutrition" />
        </div>

        <!-- 챗봇 진입: 콘텐츠 위에 떠 있는 우하단 FAB → /recipes/:id/chat.
             GlobalAnalysisSnackbar 와 동일하게 full-width fixed + max-w-screen-md 정렬로
             데스크톱(중앙 정렬 본문)에서도 본문 우측 가장자리에 맞춘다. -->
        <div class="fixed inset-x-0 bottom-0 z-50 px-4 pb-[max(1rem,env(safe-area-inset-bottom))]">
          <div class="mx-auto flex max-w-screen-md justify-end">
            <Fab
              variant="brand"
              size="lg"
              :ariaLabel="'레시피 챗봇 열기'"
              @click="router.push({ name: 'recipe-chat', params: { id } })"
            >
              💬
            </Fab>
          </div>
        </div>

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
