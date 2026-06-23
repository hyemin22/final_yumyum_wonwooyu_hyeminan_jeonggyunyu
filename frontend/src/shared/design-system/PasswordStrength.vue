<script setup lang="ts">
/**
 * PasswordStrength — 비밀번호 강도 표시기
 * props: password (string)
 * 점수 계산:
 *   1. 길이 ≥ 8
 *   2. 영문 + 숫자 포함
 *   3. 특수문자 포함
 * 0→미표시(비어있는 경우), 1→약함(빨강), 2→보통(주황), 3→강함(초록)
 * 캡처(authForgot2-web.png): 3세그먼트 바 + "강도: {level}" 텍스트
 */
import { computed } from 'vue'

const props = defineProps<{
  password: string
}>()

const score = computed(() => {
  const pw = props.password
  if (!pw) return 0
  let s = 0
  if (pw.length >= 8) s++
  if (/[a-zA-Z]/.test(pw) && /[0-9]/.test(pw)) s++
  if (/[^a-zA-Z0-9]/.test(pw)) s++
  return s
})

const levels = [
  { label: '약함', color: 'bg-[var(--color-accent-hover)]', textColor: 'text-[color:var(--color-accent-hover)]' },
  { label: '보통', color: 'bg-[var(--color-accent)]',       textColor: 'text-[color:var(--color-accent)]' },
  { label: '강함', color: 'bg-[var(--color-brand)]',        textColor: 'text-[color:var(--color-brand)]' },
]

const currentLevel = computed(() => (score.value > 0 ? levels[score.value - 1] : null))
</script>

<template>
  <div
    v-if="password"
    class="flex flex-col gap-1"
    role="status"
    :aria-label="`비밀번호 강도: ${currentLevel?.label ?? ''}`"
  >
    <!-- 3-세그먼트 바 -->
    <div class="flex gap-1">
      <div
        v-for="i in 3"
        :key="i"
        class="h-1 flex-1 rounded-full transition-colors"
        :class="i <= score ? currentLevel?.color : 'bg-[var(--color-border)]'"
        aria-hidden="true"
      />
    </div>
    <!-- 강도 텍스트 -->
    <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
      강도: <span :class="currentLevel?.textColor">{{ currentLevel?.label }}</span>
    </p>
  </div>
</template>
