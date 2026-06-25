<script setup lang="ts">
/**
 * 영상 가져오기 — 등록 후 수정 허브 (importVideo3, UploadV3/WebImportV3) — 라우트: /me/videos/:id/edit
 *
 * 명세(my.md#importVideo3): review 상태 레시피의 메타/콘텐츠 검토·수정 허브.
 * - 앱: 제목/소스/태그 + 3 섹션 행 → 풀스크린 편집(importEdit*) 푸시. "저장"=헤더 teleport.
 * - 웹: 2단(좌 영상·소스·AI / 우 인라인 편집 — 영양·재료·단계). "저장"=우상단 인라인.
 * - "저장" = 변경분 영속 + POST /recipes/{id}/publish(review→live 공개). 되돌리기 어려워 확인 시트.
 *
 * 섹션 행↔풀스크린은 형제 라우트라 허브가 언마운트→복귀 시 재마운트·재조회(서버=SoT).
 * 그래서 앱에서 섹션 편집 전, 변경된 메타(제목/태그)는 먼저 PATCH 해 유실을 막는다.
 */
import { ref, computed, watch, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { Button, Card, Icon } from '@/shared/design-system'
import { useAppHeader } from '@/shared/composables/useAppHeader'
import { isApiError } from '@/shared/services/http'
import {
  recipeService,
  type RecipeDetail,
  type RecipeNutritionUpdate,
  type RecipeIngredientInput,
  type RecipeStepInput,
} from '@/features/recipe/api'
import { extractYoutubeId } from '@/features/recipe/youtube'
import NutritionEditor from '../../components/videos/NutritionEditor.vue'
import IngredientsEditor from '../../components/videos/IngredientsEditor.vue'
import StepsEditor from '../../components/videos/StepsEditor.vue'

const props = defineProps<{ id: string }>()
const router = useRouter()
const appHeader = useAppHeader()

const numericId = computed(() => (/^\d+$/.test(props.id) ? Number(props.id) : null))

const detail = ref<RecipeDetail | null>(null)
const loadState = ref<'loading' | 'ready' | 'notfound' | 'error'>('loading')

// 편집 가능 사본 — 앱은 title/tags 만, 웹은 영양/재료/단계까지 인라인 편집.
const title = ref('')
const tags = ref<string[]>([])
const nutrition = ref<RecipeNutritionUpdate>({ kcal: null, carb_g: null, protein_g: null, fat_g: null })
const ingredients = ref<RecipeIngredientInput[]>([])
const steps = ref<RecipeStepInput[]>([])

const metaDirty = ref(false)
const nutritionDirty = ref(false)
const ingredientsDirty = ref(false)
const stepsDirty = ref(false)

const confirmingSave = ref(false)
const publishing = ref(false)
const saveError = ref<string | null>(null)
const newTag = ref('')

// /recipes/:id 처럼 param 재사용 — seq 가드로 늦은 응답이 새 상태 덮는 것 방지.
let seq = 0

async function load() {
  const mySeq = ++seq
  if (numericId.value === null) {
    loadState.value = 'notfound'
    return
  }
  loadState.value = 'loading'
  try {
    const d = await recipeService.getRecipeDetail(numericId.value)
    if (mySeq !== seq) return
    // 편집 사본 초기화 — loadState='ready' 보다 먼저(에디터는 ready 블록에서 mount되며 이 값으로 초기화).
    title.value = d.title
    tags.value = [...d.tags]
    nutrition.value = {
      kcal: d.nutrition.kcal,
      carb_g: d.nutrition.carb_g,
      protein_g: d.nutrition.protein_g,
      fat_g: d.nutrition.fat_g,
    }
    ingredients.value = d.ingredients.map((i) => ({ name: i.name ?? '', amount: i.amount, unit: i.unit }))
    steps.value = d.steps.map((s) => ({ text: s.text ?? '' }))
    metaDirty.value = nutritionDirty.value = ingredientsDirty.value = stepsDirty.value = false
    detail.value = d
    loadState.value = 'ready'
  } catch (e: unknown) {
    if (mySeq !== seq) return
    loadState.value = isApiError(e) && e.status === 404 ? 'notfound' : 'error'
  }
}

watch(
  () => detail.value?.title,
  (t) => appHeader.setTitle(t ? '영상 수정' : null),
)

// 소유자 액션(저장)을 모바일 셸 헤더로 teleport — RecipeDetailPage 와 동일 race-guard.
const teleportReady = ref(false)
onMounted(async () => {
  await nextTick()
  teleportReady.value = true
})

watch(
  () => props.id,
  () => {
    detail.value = null
    loadState.value = 'loading'
    confirmingSave.value = false
    publishing.value = false
    saveError.value = null
    newTag.value = ''
    load()
  },
  { immediate: true },
)

// ── 영상 메타 ──
const sourceLabel = computed(() => {
  if (!detail.value) return ''
  const platform = detail.value.source === 'youtube' ? 'YouTube' : detail.value.source
  return `${platform} · ${detail.value.source_url}`
})
const thumbnailUrl = computed(() => detail.value?.thumbnail_url ?? null)

// ── 태그 편집 ──
function removeTag(index: number) {
  tags.value.splice(index, 1)
  metaDirty.value = true
}
function addTag() {
  const t = newTag.value.trim().replace(/^#/, '')
  if (t && !tags.value.includes(t)) {
    tags.value.push(t)
    metaDirty.value = true
  }
  newTag.value = ''
}

// ── 웹 인라인 에디터 변경 ──
function onNutrition(v: RecipeNutritionUpdate) {
  nutrition.value = v
  nutritionDirty.value = true
}
function onIngredients(v: RecipeIngredientInput[]) {
  ingredients.value = v
  ingredientsDirty.value = true
}
function onSteps(v: RecipeStepInput[]) {
  steps.value = v
  stepsDirty.value = true
}

// ── 앱: 섹션 행 → 풀스크린 편집(메타 dirty면 먼저 영속) ──
async function persistMetaIfDirty(): Promise<boolean> {
  if (!metaDirty.value || numericId.value === null) return true
  try {
    await recipeService.patchRecipeMeta(numericId.value, { title: title.value.trim(), tags: tags.value })
    metaDirty.value = false
    return true
  } catch {
    saveError.value = '제목·태그 저장에 실패했어요.'
    return false
  }
}
async function goEdit(section: 'nutrition' | 'ingredients' | 'steps') {
  saveError.value = null
  if (await persistMetaIfDirty()) router.push(`/me/videos/${props.id}/edit/${section}`)
}

// ── 저장 + 게시(공개) ──
// 저장 + 게시. 서버에 단일 트랜잭션 엔드포인트가 없어 편집(PATCH/PUT)을 순차 반영한 뒤 publish 한다.
// 비원자적이므로 **성공한 섹션의 dirty 를 즉시 해제**해 부분 실패 후 재시도가 남은 것만 이어 보내도록 한다
// (review 상태는 비공개라 중간 실패는 "아직 비공개"일 뿐 — 재시도로 회복).
async function doPublish() {
  if (numericId.value === null || publishing.value) return
  const recipeId = numericId.value
  publishing.value = true
  saveError.value = null
  try {
    if (metaDirty.value) {
      await recipeService.patchRecipeMeta(recipeId, { title: title.value.trim(), tags: tags.value })
      metaDirty.value = false
    }
    if (nutritionDirty.value) {
      await recipeService.patchRecipeNutrition(recipeId, nutrition.value)
      nutritionDirty.value = false
    }
    if (ingredientsDirty.value) {
      await recipeService.putRecipeIngredients(recipeId, ingredients.value)
      ingredientsDirty.value = false
    }
    if (stepsDirty.value) {
      await recipeService.putRecipeSteps(recipeId, steps.value)
      stepsDirty.value = false
    }
    await recipeService.publishRecipe(recipeId)
    router.push('/me/recipes')
  } catch (e: unknown) {
    saveError.value =
      isApiError(e) && e.status === 409
        ? '이미 공개된 영상이에요.'
        : '일부만 저장됐을 수 있어요. 다시 시도하면 남은 항목을 이어서 저장·공개해요.'
    publishing.value = false
  }
}
</script>

<template>
  <main class="w-full bg-[var(--color-bg)] pb-24">
    <div v-if="loadState === 'loading'" class="mt-16 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
      불러오는 중…
    </div>
    <div v-else-if="loadState === 'notfound'" class="mt-16 flex flex-col items-center gap-3">
      <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">영상을 찾을 수 없어요.</p>
      <Button variant="secondary" size="sm" @click="router.push('/me/recipes')">내 영상 목록으로</Button>
    </div>
    <div v-else-if="loadState === 'error'" class="mt-16 flex flex-col items-center gap-3">
      <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">영상을 불러오지 못했어요.</p>
      <Button variant="secondary" size="sm" @click="load()">다시 시도</Button>
    </div>

    <template v-else-if="detail">
      <!-- 모바일 저장 액션 → 셸 헤더 우측 슬롯 -->
      <Teleport v-if="teleportReady" :to="appHeader.teleportTarget" :disabled="!appHeader.teleportTarget">
        <button
          type="button"
          class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-accent)] disabled:opacity-50"
          :disabled="publishing"
          @click="confirmingSave = true"
        >
          저장
        </button>
      </Teleport>

      <!-- ───────────────── 모바일 ───────────────── -->
      <div class="md:hidden">
        <!-- 영상 미리보기 -->
        <div class="relative aspect-video w-full bg-[var(--color-bg-muted)]">
          <img v-if="thumbnailUrl" :src="thumbnailUrl" :alt="detail.title" class="size-full object-cover" />
          <span class="absolute left-3 top-3 inline-flex items-center gap-1 rounded-full bg-[var(--color-accent)] px-2.5 py-1 text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-text-on-accent)]">
            ✓ 등록 완료
          </span>
          <span class="absolute bottom-2 left-3 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">영상 미리보기</span>
        </div>

        <section class="flex flex-col gap-5 px-5 pt-5">
          <div class="flex flex-col gap-1.5">
            <label for="hub-title-m" class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">제목</label>
            <input
              id="hub-title-m"
              v-model="title"
              type="text"
              class="h-12 rounded-[var(--radius-md)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-3 text-[length:var(--font-size-body)] font-semibold text-[color:var(--color-text)] focus:border-[var(--color-brand)] focus:outline-none focus:shadow-[var(--ring-brand)]"
              @input="metaDirty = true"
            />
          </div>

          <div class="flex flex-col gap-1.5">
            <span class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">소스</span>
            <p class="truncate rounded-[var(--radius-md)] bg-[var(--color-bg-muted)] px-3 py-2.5 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
              {{ sourceLabel }}
            </p>
          </div>

          <div class="flex flex-col gap-2">
            <span class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">태그</span>
            <div class="flex flex-wrap gap-2">
              <span
                v-for="(tag, i) in tags"
                :key="tag"
                class="inline-flex items-center gap-1 rounded-full bg-[var(--color-brand-tint)] px-2.5 py-1 text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-brand-deep)]"
              >
                #{{ tag }}
                <button type="button" :aria-label="`${tag} 태그 삭제`" @click="removeTag(i)">✕</button>
              </span>
            </div>
            <div class="flex gap-2">
              <input
                v-model="newTag"
                type="text"
                placeholder="태그 추가"
                aria-label="태그 추가"
                maxlength="50"
                class="h-9 min-w-0 flex-1 rounded-[var(--radius-md)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-3 text-[length:var(--font-size-label)] focus:border-[var(--color-brand)] focus:outline-none"
                @keydown.enter.prevent="addTag"
              />
              <Button type="button" variant="secondary" size="sm" @click="addTag"><Icon name="plus" /> 추가</Button>
            </div>
          </div>

          <p class="flex items-center gap-1.5 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
            <span class="rounded-full bg-[var(--color-accent-tint)] px-2 py-0.5 font-bold text-[color:var(--color-accent)]">✨ AI 추출</span>
            탭하여 수정
          </p>

          <!-- 섹션 행 → 풀스크린 편집 -->
          <ul class="overflow-hidden rounded-[var(--radius-lg)] border border-[var(--color-border)] bg-[var(--color-bg-surface)]">
            <li>
              <button type="button" class="flex w-full items-center justify-between px-4 py-4 text-left" @click="goEdit('nutrition')">
                <span class="font-semibold text-[color:var(--color-text)]">칼로리 및 영양성분</span>
                <span class="flex items-center gap-2 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
                  {{ nutrition.kcal ?? '—' }} kcal · 탄단지+ <span aria-hidden="true">›</span>
                </span>
              </button>
            </li>
            <li class="border-t border-[var(--color-border-soft)]">
              <button type="button" class="flex w-full items-center justify-between px-4 py-4 text-left" @click="goEdit('ingredients')">
                <span class="font-semibold text-[color:var(--color-text)]">재료</span>
                <span class="flex items-center gap-2 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
                  {{ ingredients.length }}개 <span aria-hidden="true">›</span>
                </span>
              </button>
            </li>
            <li class="border-t border-[var(--color-border-soft)]">
              <button type="button" class="flex w-full items-center justify-between px-4 py-4 text-left" @click="goEdit('steps')">
                <span class="font-semibold text-[color:var(--color-text)]">조리 단계</span>
                <span class="flex items-center gap-2 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
                  {{ steps.length }}개 <span aria-hidden="true">›</span>
                </span>
              </button>
            </li>
          </ul>
        </section>
      </div>

      <!-- ───────────────── 웹 (2단 인라인) ───────────────── -->
      <div class="hidden md:block">
        <div class="mx-auto max-w-screen-lg px-8 py-8">
          <div class="flex items-center justify-between">
            <nav class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
              마이 › 내 영상 › <span class="text-[color:var(--color-text)]">수정</span>
            </nav>
            <div class="flex gap-2">
              <Button variant="secondary" size="sm" :disabled="publishing" @click="router.push('/me/recipes')">취소</Button>
              <Button variant="primary" size="sm" :loading="publishing" @click="confirmingSave = true">저장</Button>
            </div>
          </div>

          <h1 class="mt-4 text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]">영상 수정</h1>

          <div class="mt-6 grid grid-cols-[320px_minmax(0,1fr)] gap-8">
            <!-- 좌: 영상 + 소스 + AI -->
            <aside class="flex flex-col gap-4">
              <div class="relative aspect-video w-full overflow-hidden rounded-[var(--radius-md)] bg-[var(--color-bg-muted)]">
                <img v-if="thumbnailUrl" :src="thumbnailUrl" :alt="detail.title" class="size-full object-cover" />
                <span class="absolute left-3 top-3 inline-flex items-center gap-1 rounded-full bg-[var(--color-accent)] px-2.5 py-1 text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-text-on-accent)]">
                  ✓ 등록 완료
                </span>
              </div>
              <div>
                <span class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">소스</span>
                <p class="mt-1 break-all text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">{{ sourceLabel }}</p>
              </div>
              <Card variant="accent-tint" radius="md" class="flex flex-col gap-1 p-3">
                <span class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-accent)]">✨ AI 추출</span>
                <span class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">영상에서 자동으로 뽑아낸 정보를 직접 수정할 수 있어요.</span>
              </Card>
            </aside>

            <!-- 우: 인라인 편집 -->
            <div class="flex flex-col gap-6">
              <div class="flex flex-col gap-1.5">
                <label for="hub-title-w" class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">제목</label>
                <input
                  id="hub-title-w"
                  v-model="title"
                  type="text"
                  class="h-12 rounded-[var(--radius-md)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-3 text-[length:var(--font-size-body)] font-semibold text-[color:var(--color-text)] focus:border-[var(--color-brand)] focus:outline-none focus:shadow-[var(--ring-brand)]"
                  @input="metaDirty = true"
                />
              </div>

              <div class="flex flex-col gap-2">
                <span class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">태그</span>
                <div class="flex flex-wrap items-center gap-2">
                  <span
                    v-for="(tag, i) in tags"
                    :key="tag"
                    class="inline-flex items-center gap-1 rounded-full bg-[var(--color-brand-tint)] px-2.5 py-1 text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-brand-deep)]"
                  >
                    #{{ tag }}
                    <button type="button" :aria-label="`${tag} 태그 삭제`" @click="removeTag(i)">✕</button>
                  </span>
                  <input
                    v-model="newTag"
                    type="text"
                    placeholder="＋ 태그 추가"
                    aria-label="태그 추가"
                    maxlength="50"
                    class="h-8 w-28 rounded-full border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-3 text-[length:var(--font-size-caption)] focus:border-[var(--color-brand)] focus:outline-none"
                    @keydown.enter.prevent="addTag"
                  />
                </div>
              </div>

              <section class="flex flex-col gap-2">
                <h2 class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">칼로리 및 영양성분</h2>
                <NutritionEditor :model-value="nutrition" @update:model-value="onNutrition" />
              </section>

              <section class="flex flex-col gap-2">
                <h2 class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">재료 ({{ ingredients.length }})</h2>
                <IngredientsEditor :model-value="ingredients" @update:model-value="onIngredients" />
              </section>

              <section class="flex flex-col gap-2">
                <h2 class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text)]">조리 단계 ({{ steps.length }})</h2>
                <StepsEditor :model-value="steps" @update:model-value="onSteps" />
              </section>
            </div>
          </div>
        </div>
      </div>

      <Teleport to="#overlays">
        <Transition
          enter-active-class="transition-opacity duration-[var(--duration-base)]"
          leave-active-class="transition-opacity duration-[var(--duration-fast)]"
          enter-from-class="opacity-0"
          leave-to-class="opacity-0"
        >
          <div
            v-if="confirmingSave"
            class="fixed inset-0 z-[var(--z-modal)] flex items-center justify-center bg-[var(--color-bg-overlay)] px-5"
            @click.self="confirmingSave = false"
          >
            <div
              role="dialog"
              aria-modal="true"
              aria-labelledby="video-publish-title"
              class="w-full max-w-sm rounded-[var(--radius-lg)] border border-[var(--color-border)] bg-[var(--color-bg-surface)] px-5 py-5 shadow-[var(--shadow-brand)]"
            >
              <h2 id="video-publish-title" class="text-[length:var(--font-size-body)] font-bold text-[color:var(--color-text)]">
                영상 공개
              </h2>
              <p class="mt-2 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
                검토를 마쳤어요. 저장하면 다른 사용자에게 공개돼요.
              </p>
              <p v-if="saveError" aria-live="polite" class="mt-3 text-[length:var(--font-size-label)] text-red-500">{{ saveError }}</p>
              <div class="mt-5 flex gap-2">
                <Button variant="secondary" class="flex-1" :disabled="publishing" @click="confirmingSave = false">취소</Button>
                <Button variant="primary" class="flex-1" :loading="publishing" @click="doPublish">저장 후 공개</Button>
              </div>
            </div>
          </div>
        </Transition>
      </Teleport>
    </template>
  </main>
</template>
