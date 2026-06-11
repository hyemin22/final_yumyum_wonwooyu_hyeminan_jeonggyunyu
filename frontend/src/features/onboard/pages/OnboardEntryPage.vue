<script setup lang="ts">
/**
 * 온보딩 진입점.
 * 데스크탑 → OnboardWebPage 렌더
 * 모바일 → /onboard/profile로 redirect (beforeEnter에서 처리하지 않고
 *          컴포넌트에서 처리 — 반응형 변경에도 대응 가능)
 */
import { watchEffect } from 'vue'
import { useRouter } from 'vue-router'
import { useDeviceLayout } from '@/shared/composables/useDeviceLayout'
import OnboardWebPage from './OnboardWebPage.vue'

const router = useRouter()
const { isDesktop } = useDeviceLayout()

watchEffect(() => {
  if (!isDesktop.value) {
    router.replace({ name: 'onboard-profile' })
  }
})
</script>

<template>
  <OnboardWebPage v-if="isDesktop" />
</template>
