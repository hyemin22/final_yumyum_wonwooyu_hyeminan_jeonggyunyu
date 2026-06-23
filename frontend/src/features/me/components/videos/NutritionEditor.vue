<script setup lang="ts">
/**
 * 영양성분 편집기 (importEditNutrition / 웹 수정 허브 인라인 공용).
 * 1인분 기준 칼로리·탄·단·지 4필드. 값은 number|null(빈칸=미입력) — BE @PositiveOrZero.
 * v-model 은 RecipeNutritionUpdate. 마운트 후 내부 버퍼가 SoT(부모는 저장 시 값만 읽음).
 */
import { reactive } from 'vue'
import type { RecipeNutritionUpdate } from '@/features/recipe/api'

const props = defineProps<{ modelValue: RecipeNutritionUpdate }>()
const emit = defineEmits<{ 'update:modelValue': [RecipeNutritionUpdate] }>()

const numToStr = (n: number | null) => (n === null ? '' : String(n))
// number 입력의 v-model 은 number 를 줄 수 있어 String() 으로 정규화 후 파싱.
function strToNum(s: unknown): number | null {
  const t = String(s ?? '').trim()
  if (t === '') return null
  const n = Number(t)
  return Number.isFinite(n) && n >= 0 ? n : null
}

const buf = reactive({
  kcal: numToStr(props.modelValue.kcal),
  carb_g: numToStr(props.modelValue.carb_g),
  protein_g: numToStr(props.modelValue.protein_g),
  fat_g: numToStr(props.modelValue.fat_g),
})

const FIELDS = [
  { key: 'kcal', label: '칼로리', unit: 'kcal' },
  { key: 'carb_g', label: '탄수화물', unit: 'g' },
  { key: 'protein_g', label: '단백질', unit: 'g' },
  { key: 'fat_g', label: '지방', unit: 'g' },
] as const

function onInput() {
  emit('update:modelValue', {
    kcal: strToNum(buf.kcal),
    carb_g: strToNum(buf.carb_g),
    protein_g: strToNum(buf.protein_g),
    fat_g: strToNum(buf.fat_g),
  })
}
</script>

<template>
  <div class="flex flex-col gap-3">
    <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
      1인분 기준 · 필드를 탭해 직접 수정
    </p>

    <div class="overflow-hidden rounded-[var(--radius-lg)] border border-[var(--color-border)] bg-[var(--color-bg-surface)]">
      <div
        v-for="(f, i) in FIELDS"
        :key="f.key"
        class="flex items-center gap-3 px-4 py-3.5"
        :class="{ 'border-t border-[var(--color-border-soft)]': i > 0 }"
      >
        <label
          :for="`nutri-${f.key}`"
          class="flex-1 text-[length:var(--font-size-body)] font-semibold text-[color:var(--color-text)]"
        >
          {{ f.label }}
        </label>
        <input
          :id="`nutri-${f.key}`"
          v-model="buf[f.key]"
          type="number"
          inputmode="numeric"
          min="0"
          step="any"
          class="w-24 rounded-[var(--radius-sm)] border border-dashed border-[var(--color-accent)] bg-[var(--color-bg-surface)] px-3 py-1.5 text-right text-[length:var(--font-size-body)] font-extrabold text-[color:var(--color-text)] focus:border-solid focus:outline-none focus:shadow-[var(--ring-brand)]"
          @input="onInput"
        />
        <span class="w-7 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
          {{ f.unit }}
        </span>
      </div>
    </div>

    <p class="flex items-center gap-1.5 rounded-[var(--radius-md)] bg-[var(--color-brand-tint)] px-3 py-2 text-[length:var(--font-size-label)] text-[color:var(--color-brand-deep)]">
      <span aria-hidden="true">✨</span> 1일 권장량 대비 %는 자동 재계산돼요.
    </p>
  </div>
</template>
