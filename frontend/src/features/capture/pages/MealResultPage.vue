<script setup lang="ts">
/**
 * 임시 placeholder — 이슈 #3(기록 ②: 사진 분석 결과)이 실제 결과 페이지로 교체한다.
 * #2에서는 전역 스낵바의 "확인" 탭이 404가 되지 않게만 한다. 끼니 존재·소유권·분석 상태
 * 확인(getMeal)·404/403 분기는 #3의 몫이라, 여기서는 완료를 단정하지 않는다.
 */
import { useRouter } from 'vue-router'
import { Button } from '@/shared/design-system'

defineProps<{ id: string }>()
const router = useRouter()
</script>

<template>
  <div
    class="flex min-h-dvh flex-col items-center justify-center gap-4 bg-[var(--color-bg)] px-6 text-center"
  >
    <h1 class="text-[length:var(--font-size-h2)] font-extrabold text-[color:var(--color-text)]">
      분석 결과 화면 준비 중
    </h1>
    <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
      끼니 #{{ id }}의 상세 결과 화면은 곧 제공돼요.
    </p>
    <Button size="lg" variant="primary" @click="router.push('/home')">홈으로</Button>
  </div>
</template>
