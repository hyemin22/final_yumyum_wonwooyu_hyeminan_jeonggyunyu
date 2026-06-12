<script setup lang="ts">
/**
 * 영상/레시피 상세 (DetailV1 / WebV3) — 라우트: /recipes/:id
 *
 * 명세(main.md#detail): 영상 플레이어 + 탭 3종(레시피·따라 만들기·영양) + 저장 토글.
 * 탭은 동일 화면 내 서브 탭(flowchart) — 라우트가 아닌 로컬 상태(B2-3 가이드).
 * 챕터는 탭 첫 진입 시 lazy 로드. 챗봇 진입은 chatbot 페이지 PR에서 추가.
 */
import { onMounted, ref, watch, computed } from 'vue'
import { useRouter } from 'vue-router'
import { Button } from '@/shared/design-system'
import { isApiError } from '@/shared/services/http'
import { recipeService, type RecipeChapter, type RecipeDetail } from '../api'
import { extractYoutubeId, embedUrl } from '../youtube'
import DetailRecipeTab from './detail/DetailRecipeTab.vue'
import DetailChapterTab from './detail/DetailChapterTab.vue'
import DetailNutritionTab from './detail/DetailNutritionTab.vue'

const props = defineProps<{ id: string }>()

const router = useRouter()

const numericId = computed(() => (/^\d+$/.test(props.id) ? Number(props.id) : null))

const detail = ref<RecipeDetail | null>(null)
const loadState = ref<'loading' | 'ready' | 'notfound' | 'error'>('loading')

async function load() {
  // 비숫자 id는 API 호출 없이 차단
  if (numericId.value === null) {
    loadState.value = 'notfound'
    return
  }
  loadState.value = 'loading'
  try {
    detail.value = await recipeService.getRecipeDetail(numericId.value)
    loadState.value = 'ready'
  } catch (e: unknown) {
    loadState.value = isApiError(e) && e.status === 404 ? 'notfound' : 'error'
  }
}

onMounted(load)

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
  chaptersError.value = false // 탭 재진입 재시도 — 이전 실패 상태가 성공 응답을 가리지 않게 초기화
  try {
    chapters.value = (await recipeService.getChapters(numericId.value)).items
  } catch {
    chaptersError.value = true
  }
})

// ── 저장 토글 ─────────────────────────────────────────────────────────────────
const saving = ref(false)

async function toggleSave() {
  if (!detail.value || saving.value || numericId.value === null) return
  saving.value = true
  try {
    const res = detail.value.is_saved
      ? await recipeService.deleteSave(numericId.value)
      : await recipeService.postSave(numericId.value)
    detail.value.is_saved = res.is_saved
    detail.value.save_count = res.save_count
  } catch {
    // 실패 시 기존 상태 유지 — 다음 클릭으로 재시도
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="flex min-h-dvh flex-col bg-[var(--color-bg)]">
    <header
      class="sticky top-0 z-10 flex items-center gap-2 border-b border-[var(--color-border)] bg-[var(--color-bg-surface)] px-3 py-2"
    >
      <button
        type="button"
        aria-label="뒤로 가기"
        class="grid size-9 place-items-center rounded-full text-[color:var(--color-text-soft)]"
        @click="router.back()"
      >
        <span aria-hidden="true">←</span>
      </button>
      <p class="line-clamp-1 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">
        {{ detail?.title ?? '레시피 상세' }}
      </p>
    </header>

    <main
      aria-live="polite"
      class="w-full flex-1 pb-12 md:mx-auto md:max-w-screen-md"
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
      </template>
    </main>
  </div>
</template>
