<script setup lang="ts">
/**
 * 사진 분석 결과 편집 (PhotoAnalysisEditV1) — 이슈 #3 커밋 4·5.
 *
 * - grams 인라인 편집(blur 시 PATCH) + AI 항목 스냅샷 유지(서버 권위).
 * - 항목 삭제(DELETE) + 클라이언트 side 총량 재계산(= 항목 합산).
 * - ⊕ 음식 추가 → FoodAddSheet(커밋 5) 실연결.
 * - 부모(`MealResultPage`)는 `@update`로 items·nutrition 동기화,
 *   `@done`으로 편집 모드 종료.
 */
import { ref } from 'vue'
import { captureApi } from '../api'
import { Button } from '@/shared/design-system'
import type { Meal, MealItem, MealNutrition } from '../types'
import FoodAddSheet from './FoodAddSheet.vue'

const props = defineProps<{
  meal: Meal
  mealId: number
}>()

const emit = defineEmits<{
  update: [updated: { items: MealItem[]; nutrition: MealNutrition }]
  done: []
}>()

/** FoodAddSheet 열기/닫기 */
const showFoodAdd = ref(false)

/** 로컬 항목 사본 — 편집 중 부모 meal 변경과 분리 */
const items = ref<MealItem[]>(props.meal.items.map((it) => ({ ...it })))

/** grams 입력 문자열 — 입력 중 음수/비정수 처리를 위해 string 유지 */
const gramsInput = ref<Record<number, string>>(
  Object.fromEntries(props.meal.items.map((it) => [it.id, String(it.grams)])),
)

const savingId = ref<number | null>(null)
const errorItemId = ref<number | null>(null)

function fmt(v: number | null): string {
  return v == null ? '-' : Number.isInteger(v) ? String(v) : v.toFixed(1)
}

/** 현재 items의 영양 합산 — 서버 재계산 모사(항목이 없으면 전부 null) */
function recomputeNutrition(list: MealItem[]): MealNutrition {
  if (list.length === 0) return { kcal: null, carbG: null, proteinG: null, fatG: null }
  const sum = (key: keyof MealNutrition): number | null => {
    const vals = list.map((it) => it.nutrition[key])
    return vals.every((v) => v === null) ? null : vals.reduce<number>((acc, v) => acc + (v ?? 0), 0)
  }
  return { kcal: sum('kcal'), carbG: sum('carbG'), proteinG: sum('proteinG'), fatG: sum('fatG') }
}

async function handleGramsBlur(itemId: number) {
  const item = items.value.find((it) => it.id === itemId)
  if (!item) return
  const newGrams = parseInt(gramsInput.value[itemId] ?? '', 10)
  // 유효하지 않거나 미변경 시 무시
  if (isNaN(newGrams) || newGrams <= 0 || newGrams === item.grams) return

  savingId.value = itemId
  errorItemId.value = null
  const prevGrams = item.grams
  try {
    const updated = await captureApi.patchItem(props.mealId, itemId, { grams: newGrams })
    const idx = items.value.findIndex((it) => it.id === itemId)
    if (idx !== -1) items.value[idx] = updated
    emit('update', { items: [...items.value], nutrition: recomputeNutrition(items.value) })
  } catch {
    // 실패 시 grams 원복
    gramsInput.value[itemId] = String(prevGrams)
    errorItemId.value = itemId
  } finally {
    savingId.value = null
  }
}

async function handleDelete(itemId: number) {
  savingId.value = itemId
  errorItemId.value = null
  try {
    await captureApi.deleteItem(props.mealId, itemId)
    items.value = items.value.filter((it) => it.id !== itemId)
    delete gramsInput.value[itemId]
    emit('update', { items: [...items.value], nutrition: recomputeNutrition(items.value) })
  } catch {
    errorItemId.value = itemId
  } finally {
    savingId.value = null
  }
}

/** FoodAddSheet @added 수신 → items에 추가 + nutrition 재계산 + 부모 update */
function handleFoodAdded(item: MealItem) {
  items.value = [...items.value, item]
  gramsInput.value[item.id] = String(item.grams)
  emit('update', { items: [...items.value], nutrition: recomputeNutrition(items.value) })
}
</script>

<template>
  <section>
    <!-- 뮤테이션 오류 피드백 -->
    <div aria-live="polite">
      <p
        v-if="errorItemId !== null"
        role="alert"
        class="mb-3 rounded-[12px] bg-[var(--color-bg-surface)] px-4 py-2 text-center text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]"
      >
        수정에 실패했습니다. 다시 시도해 주세요.
      </p>
    </div>

    <!-- 항목 리스트 -->
    <ul class="flex flex-col gap-2">
      <li
        v-for="item in items"
        :key="item.id"
        class="flex items-start gap-3 rounded-[12px] bg-[var(--color-bg-surface)] p-3 shadow-sm"
      >
        <div class="flex-1">
          <div class="flex items-center gap-1.5">
            <span
              class="text-[length:var(--font-size-body)] font-medium text-[color:var(--color-text)]"
            >
              {{ item.name }}
            </span>
            <span
              v-if="item.isAiEstimated"
              class="rounded-[4px] bg-[var(--color-bg-muted)] px-1.5 py-0.5 text-[10px] text-[color:var(--color-text-soft)]"
              aria-label="AI 추정값"
            >
              AI 추정
            </span>
          </div>
          <!-- grams 인라인 편집 -->
          <div class="mt-1 flex items-center gap-1">
            <input
              type="number"
              min="1"
              :aria-label="`${item.name} grams`"
              :value="gramsInput[item.id]"
              :disabled="savingId === item.id"
              class="w-20 rounded-[4px] border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-0.5 text-[length:var(--font-size-caption)] text-[color:var(--color-text)] disabled:opacity-50"
              @input="gramsInput[item.id] = ($event.target as HTMLInputElement).value"
              @blur="handleGramsBlur(item.id)"
            />
            <span class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">g</span>
          </div>
          <!-- 항목 영양(서버 최종 값 표시) -->
          <p class="mt-0.5 text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
            {{ fmt(item.nutrition.kcal) }} kcal · 탄 {{ fmt(item.nutrition.carbG) }} · 단 {{ fmt(item.nutrition.proteinG) }} · 지 {{ fmt(item.nutrition.fatG) }}g
          </p>
        </div>
        <button
          type="button"
          :aria-label="`${item.name} 삭제`"
          :disabled="savingId === item.id"
          class="shrink-0 rounded-[8px] px-2 py-1 text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)] hover:bg-[var(--color-bg-muted)] disabled:opacity-50"
          @click="handleDelete(item.id)"
        >
          삭제
        </button>
      </li>
    </ul>

    <!-- 빈 항목 상태 -->
    <p
      v-if="items.length === 0"
      class="mt-4 text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
    >
      음식 항목이 없습니다.
    </p>

    <!-- ⊕ 음식 추가 — FoodAddSheet 진입점 -->
    <button
      type="button"
      class="mt-4 flex w-full items-center justify-center gap-1.5 rounded-[12px] border border-dashed border-[var(--color-border)] py-3 text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)] hover:bg-[var(--color-bg-muted)]"
      @click="showFoodAdd = true"
    >
      ⊕ 음식 추가
    </button>

    <!-- 편집 완료 -->
    <div class="mt-6 flex flex-col gap-3">
      <Button size="lg" variant="primary" @click="emit('done')">완료</Button>
    </div>

    <!-- 음식 추가 BottomSheet -->
    <FoodAddSheet
      :open="showFoodAdd"
      :mealId="mealId"
      @close="showFoodAdd = false"
      @added="handleFoodAdded"
    />
  </section>
</template>
