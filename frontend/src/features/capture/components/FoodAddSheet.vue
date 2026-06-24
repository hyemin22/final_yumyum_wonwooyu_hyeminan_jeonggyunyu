<script setup lang="ts">
/**
 * 음식 추가 BottomSheet (FoodAddV1) — 이슈 #3 커밋 5.
 *
 * - `/foods/search` 디바운스(300ms) 검색. 관련도(prefix→부분일치→시맨틱) 랭킹 결과라
 *   안정적인 정렬 키가 없어 커서 페이징·무한스크롤은 지원하지 않는다(항상 단일 페이지) —
 *   팀 합의로 이 화면은 추가 조회 UX가 필요 없다고 결정.
 * - 빈 검색어 억제 가드 (FeedSearchPage 패턴, 백엔드 blank-q = 400).
 * - 음식 선택 → POST /meals/:mealId/items (grams=100 기본값) → @added 이벤트 + 시트 닫기.
 *
 * 부채: focus trap·return focus·visible 닫기 버튼 미구현 (_followup.md Item 5).
 */
import { ref, watch } from 'vue'
import { useDebounceFn } from '@vueuse/core'
import { BottomSheet, Input } from '@/shared/design-system'
import { captureApi } from '../api'
import type { Food, MealItem } from '../types'

const props = defineProps<{
  open: boolean
  mealId: number
}>()

const emit = defineEmits<{
  close: []
  added: [item: MealItem]
}>()

const q = ref('')
const adding = ref(false)

const foods = ref<Food[]>([])
const loading = ref(false)
const error = ref(false)

let seq = 0

async function reload() {
  const mySeq = ++seq
  loading.value = true
  try {
    const result = await captureApi.searchFoods(q.value)
    if (mySeq !== seq) return
    foods.value = result
    error.value = false
  } catch {
    if (mySeq !== seq) return
    error.value = true
    foods.value = []
  } finally {
    if (mySeq === seq) loading.value = false
  }
}

/** API 호출 없이 목록 상태를 즉시 비운다. 진행 중인 요청은 seq 증가로 폐기된다. */
function clearList() {
  ++seq
  foods.value = []
  loading.value = false
  error.value = false
}

/** 300ms 디바운스 검색 — 빈 문자열은 호출하지 않는다(재확인 guard) */
const debouncedSearch = useDebounceFn(() => {
  if (!q.value.trim()) return
  reload()
}, 300)

watch(q, (value) => {
  if (!value.trim()) {
    // 빈 쿼리: stale 결과를 즉시 제거하고 API 호출을 막는다
    clearList()
    return
  }
  debouncedSearch()
})

// 시트가 재오픈될 때 이전 검색 상태를 초기화한다
watch(
  () => props.open,
  (val) => {
    if (val) {
      q.value = ''
      clearList()
    }
  },
)

async function handleSelect(food: Food) {
  if (adding.value) return
  adding.value = true
  try {
    const item = await captureApi.addItem(props.mealId, {
      food_id: food.id,
      name: food.name,
      grams: 100, // 음식 DB는 100g 기준 — 기본값 100g으로 추가 후 편집 가능
    })
    emit('added', item)
    emit('close')
  } catch {
    // 실패 시 재선택으로 재시도 가능 (toast 미도입 정책)
  } finally {
    adding.value = false
  }
}
</script>

<template>
  <BottomSheet :open="open" title="음식 추가" size="full" @close="emit('close')">
    <div class="flex flex-col gap-3">
      <!-- 검색 입력 -->
      <Input
        v-model="q"
        type="search"
        placeholder="음식 이름 검색"
        autocomplete="off"
        aria-label="음식 이름 검색"
      />

      <!-- 상태 피드백 -->
      <div aria-live="polite">
        <p
          v-if="!q.trim() && !foods.length"
          class="text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
        >
          음식 이름을 입력해 주세요.
        </p>
        <p
          v-else-if="loading && !foods.length"
          class="text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
        >
          검색 중…
        </p>
        <p
          v-else-if="error && !foods.length"
          class="text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
        >
          검색에 실패했어요. 다시 시도해 주세요.
        </p>
        <p
          v-else-if="!loading && q.trim() && !foods.length"
          class="text-center text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]"
        >
          검색 결과가 없습니다.
        </p>
      </div>

      <!-- 검색 결과 -->
      <ul v-if="foods.length" class="flex flex-col divide-y divide-[var(--color-border)]">
        <li v-for="food in foods" :key="food.id">
          <button
            type="button"
            :aria-label="`${food.name} 추가`"
            :disabled="adding"
            class="flex w-full items-start justify-between gap-2 py-3 text-left hover:bg-[var(--color-bg-muted)] disabled:opacity-50"
            @click="handleSelect(food)"
          >
            <div class="flex-1">
              <p class="text-[length:var(--font-size-body)] font-medium text-[color:var(--color-text)]">
                {{ food.name }}
              </p>
              <p
                v-if="food.brand"
                class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]"
              >
                {{ food.brand }}
              </p>
            </div>
            <p class="shrink-0 text-[length:var(--font-size-caption)] text-[color:var(--color-text-soft)]">
              {{ food.nutrition.kcal ?? '-' }} kcal/100g
            </p>
          </button>
        </li>
      </ul>

      <p
        v-if="loading && foods.length"
        aria-live="polite"
        class="py-2 text-center text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
      >
        불러오는 중…
      </p>
    </div>
  </BottomSheet>
</template>
