<script setup lang="ts">
/**
 * 칼로리·영양성분 편집 (importEditNutrition, 앱 전용 풀스크린) — /me/videos/:id/edit/nutrition
 * PATCH /recipes/{id}/nutrition. 저장=헤더 teleport(앱) / 하단 버튼(웹 폴백). ‹ 뒤로=미저장 복귀.
 */
import { ref, computed, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { Button } from '@/shared/design-system'
import { useAppHeader } from '@/shared/composables/useAppHeader'
import { isApiError } from '@/shared/services/http'
import { recipeService, type RecipeNutritionUpdate } from '@/features/recipe/api'
import NutritionEditor from '../../components/videos/NutritionEditor.vue'

const props = defineProps<{ id: string }>()
const router = useRouter()
const appHeader = useAppHeader()

const numericId = computed(() => (/^\d+$/.test(props.id) ? Number(props.id) : null))
const loadState = ref<'loading' | 'ready' | 'notfound' | 'error'>('loading')
const nutrition = ref<RecipeNutritionUpdate>({ kcal: null, carb_g: null, protein_g: null, fat_g: null })
const saving = ref(false)
const saveError = ref<string | null>(null)

const teleportReady = ref(false)

async function load() {
  if (numericId.value === null) {
    loadState.value = 'notfound'
    return
  }
  try {
    const d = await recipeService.getRecipeDetail(numericId.value)
    nutrition.value = {
      kcal: d.nutrition.kcal,
      carb_g: d.nutrition.carb_g,
      protein_g: d.nutrition.protein_g,
      fat_g: d.nutrition.fat_g,
    }
    loadState.value = 'ready'
  } catch (e: unknown) {
    loadState.value = isApiError(e) && e.status === 404 ? 'notfound' : 'error'
  }
}

onMounted(async () => {
  await nextTick()
  teleportReady.value = true
  load()
})

async function save() {
  if (numericId.value === null || saving.value) return
  saving.value = true
  saveError.value = null
  try {
    await recipeService.patchRecipeNutrition(numericId.value, nutrition.value)
    router.back()
  } catch {
    saveError.value = '저장에 실패했어요. 잠시 후 다시 시도해 주세요.'
    saving.value = false
  }
}
</script>

<template>
  <main class="w-full bg-[var(--color-bg)] px-5 py-5 md:mx-auto md:max-w-screen-sm">
    <Teleport v-if="teleportReady && loadState === 'ready'" :to="appHeader.teleportTarget" :disabled="!appHeader.teleportTarget">
      <button type="button" class="text-[length:var(--font-size-label)] font-bold text-[color:var(--color-accent)] disabled:opacity-50" :disabled="saving" @click="save">
        저장
      </button>
    </Teleport>

    <div v-if="loadState === 'loading'" class="mt-16 text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">불러오는 중…</div>
    <div v-else-if="loadState !== 'ready'" class="mt-16 flex flex-col items-center gap-3">
      <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">영양정보를 불러오지 못했어요.</p>
      <Button variant="secondary" size="sm" @click="router.back()">뒤로</Button>
    </div>

    <template v-else>
      <NutritionEditor v-model="nutrition" />
      <p v-if="saveError" aria-live="polite" class="mt-3 text-[length:var(--font-size-label)] text-red-500">{{ saveError }}</p>
      <!-- 웹 폴백 저장(모바일은 헤더 teleport) -->
      <Button variant="primary" size="lg" class="mt-5 hidden w-full md:flex" :loading="saving" @click="save">저장</Button>
    </template>
  </main>
</template>
